"""
Reference implementation of the Feed My Fly brain engine. The Kotlin engine in
the app must reproduce these numbers (see the selfTest block that
build_connectome.py writes into connectome.json and the golden unit tests).
"""
import numpy as np

ENGINE = {
    "leak": 0.6,
    "gain": 0.95,
    "tickMs": 100,
    "rule": "x_j(t+1) = clamp(LEAK*x_j + (1-LEAK)*clamp(GAIN*sum_i(w_ij*p_ij*x_i) + I_j, 0, 1), 0, 1); "
            "w_ij = sign*count / (sum of EXCITATORY synapse counts entering j inside this subgraph); "
            "p_ij = 1 except on KC->MBON edges (plasticity); double-buffered synchronous update",
    "activeThreshold": 0.5,
    "plasticity": {
        "edges": "pre role KC, post role MBON",
        "rule": "p(t+1) = clamp(p - ETA*DA_m*x_kc*p + RECOVER*(1-p), P_MIN, 1), computed from x(t); "
                "DA_m = sum_d count(d->m)*x_d / sum_d count(d->m) over dopamine neurons d "
                "(REWARD_PAM or PUNISH_PPL1) with synapses onto MBON m, 0 if none",
        "eta": 0.05,
        "recover": 0.00001,
        "pMin": 0.1,
    },
    "valence": "mean(x of MBONs with valence approach) - mean(x of MBONs with valence avoid)",
}


class ReferenceEngine:
    def __init__(self, neurons, synapses):
        self.neurons = neurons
        n = len(neurons)
        self.n = n
        exc = np.zeros(n)
        for pre, post, count, sign in synapses:
            if sign > 0:
                exc[post] += count
        self.pre = np.array([s[0] for s in synapses], dtype=np.int64)
        self.post = np.array([s[1] for s in synapses], dtype=np.int64)
        cnt = np.array([s[2] for s in synapses], dtype=np.float64)
        sgn = np.array([s[3] for s in synapses], dtype=np.float64)
        denom = np.where(exc[self.post] > 0, exc[self.post], 1.0)
        self.w = sgn * cnt / denom
        roles = [nn["role"] for nn in neurons]
        is_kc = np.array([r == "KC" for r in roles])
        is_mbon = np.array([r == "MBON" for r in roles])
        is_da = np.array([r in ("REWARD_PAM", "PUNISH_PPL1") for r in roles])
        self.plastic = np.nonzero(is_kc[self.pre] & is_mbon[self.post])[0]
        # dopamine -> MBON pairing from real synapse counts
        self.da_w = np.zeros((n, n))  # [mbon, dan]
        for e in range(len(synapses)):
            if is_da[self.pre[e]] and is_mbon[self.post[e]]:
                self.da_w[self.post[e], self.pre[e]] += cnt[e]
        rows = self.da_w.sum(axis=1, keepdims=True)
        self.da_w = np.divide(self.da_w, rows, out=np.zeros_like(self.da_w), where=rows > 0)
        self.p = np.ones(len(synapses))
        self.approach = [i for i, nn in enumerate(neurons) if nn.get("valence") == "approach"]
        self.avoid = [i for i, nn in enumerate(neurons) if nn.get("valence") == "avoid"]

    def by_role(self, role):
        return [i for i, nn in enumerate(self.neurons) if nn["role"] == role]

    def step(self, x, inputs, learn):
        leak, gain = ENGINE["leak"], ENGINE["gain"]
        drive = np.zeros(self.n)
        np.add.at(drive, self.post, self.w * self.p * x[self.pre])
        I = np.zeros(self.n)
        for i, v in inputs.items():
            I[i] += v
        nx = np.clip(leak * x + (1 - leak) * np.clip(gain * drive + I, 0, 1), 0, 1)
        if learn:
            pl = ENGINE["plasticity"]
            da = self.da_w @ x
            e = self.plastic
            p = self.p[e]
            p = p - pl["eta"] * da[self.post[e]] * x[self.pre[e]] * p + pl["recover"] * (1 - p)
            self.p[e] = np.clip(p, pl["pMin"], 1.0)
        return nx

    def run(self, inputs, ticks, learn=False, x=None):
        x = np.zeros(self.n) if x is None else x
        for _ in range(ticks):
            x = self.step(x, inputs, learn)
        return x

    def valence(self, x):
        a = np.mean(x[self.approach]) if self.approach else 0.0
        v = np.mean(x[self.avoid]) if self.avoid else 0.0
        return a - v

    def odor(self, glom):
        return [i for i, nn in enumerate(self.neurons) if nn.get("glomerulus") == glom]

    def learning_protocol(self, cs_plus, cs_minus):
        """Odor CS+ paired with reward (PAM driven), CS- unpaired. Deterministic."""
        self.p[:] = 1.0
        test = lambda g: float(self.valence(self.run({i: 1.0 for i in self.odor(g)}, 50)))
        before = {cs_plus: test(cs_plus), cs_minus: test(cs_minus)}
        x = np.zeros(self.n)
        for _ in range(5):
            stim = {i: 1.0 for i in self.odor(cs_plus)}
            stim.update({i: 1.0 for i in self.by_role("REWARD_PAM")})
            x = self.run(stim, 30, learn=True, x=x)
            x = self.run({}, 30, learn=True, x=x)
            x = self.run({i: 1.0 for i in self.odor(cs_minus)}, 30, learn=True, x=x)
            x = self.run({}, 30, learn=True, x=x)
        after = {cs_plus: test(cs_plus), cs_minus: test(cs_minus)}
        pmin = float(self.p[self.plastic].min()) if len(self.plastic) else 1.0
        self.p[:] = 1.0
        return {"protocol": "5 trials: 30 ticks CS+ odor with all REWARD_PAM at 1.0, 30 ticks rest, "
                            "30 ticks CS- odor alone, 30 ticks rest; learning on. Valence tested "
                            "after 50 ticks of odor alone from rest, learning off.",
                "csPlus": cs_plus, "csMinus": cs_minus,
                "before": {k: round(v, 4) for k, v in before.items()},
                "after": {k: round(v, 4) for k, v in after.items()},
                "minPlasticity": round(pmin, 4)}
