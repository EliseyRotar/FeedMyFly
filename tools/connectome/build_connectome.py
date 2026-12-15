#!/usr/bin/env python3
"""
Build connectome.json for Feed My Fly from public FlyWire (FAFB v783) data.

Everything in the output is real data: neuron root IDs, cell types, sides and
transmitters come from the FlyWire annotations (Schlegel et al.), synapse
counts and signs come from the connectivity table used by Shiu et al. 2024.
This script only *selects* which neurons to keep. It never invents neurons or
edits weights. Every selection rule is written below and is deterministic.

Usage:
    python3 tools/connectome/build_connectome.py --cache /path/to/cache \
        --out app/src/main/assets/connectome.json

The cache directory is filled on first run with:
    Connectivity_783.parquet  (github.com/philshiu/Drosophila_brain_model)
    annotations.tsv           (github.com/flyconnectome/flywire_annotations)

Requires: numpy, pandas, pyarrow, scipy.
"""
import argparse
import json
import os
import re
import sys
import urllib.request

import numpy as np
import pandas as pd
import scipy.sparse as sp

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from reference_engine import ReferenceEngine, ENGINE  # noqa: E402

URLS = {
    "Connectivity_783.parquet":
        "https://raw.githubusercontent.com/philshiu/Drosophila_brain_model/main/Connectivity_783.parquet",
    "annotations.tsv":
        "https://raw.githubusercontent.com/flyconnectome/flywire_annotations/main/"
        "supplemental_files/Supplemental_file1_neuron_annotations.tsv",
}

# The sugar-sensing gustatory receptor neurons used as the "sugar" input in
# Shiu et al. 2024 (carried over from connectome.json v1, which was built from
# that paper's list). One of them has no annotation row and no edges in v783,
# so it drops out automatically.
SHIU_SUGAR_IDS = [
    720575940624963786, 720575940630233916, 720575940637568838, 720575940638202345,
    720575940617000768, 720575940630797113, 720575940632889389, 720575940621754367,
    720575940621502051, 720575940640649691, 720575940639332736, 720575940616885538,
    720575940639198653, 720575940617937543, 720575940632425919, 720575940633143833,
    720575940612670570, 720575940628853239, 720575940629176663, 720575940611875570,
    720575940620900446,
]

# Selection sizes (how many neurons each rule keeps).
K_LOOM_PER_TYPE_SIDE = 6      # LPLC2 / LC4 per side, ranked by synapses onto DNp01
K_JON = 24                    # Johnston's organ C/E neurons, ranked by flow to DNg11
K_ORN_PER_GLOM = 8            # olfactory receptor neurons per glomerulus
K_KC_PER_SIDE = 60            # Kenyon cells per side, ranked by input from kept PNs
K_MBON = 14                   # mushroom body output neurons
K_PAM = 8                     # reward dopamine neurons
K_PAM_VISUAL = 6              # extra reward dopamine neurons with most visual input
K_PPL1 = 4                    # punishment dopamine neurons
K_REEL = 10                   # visual relay cells used as the "reel" input
K_RELAY = 14                  # interneurons per sensory->motor circuit
GLOMERULI = ["DM1", "DM2", "VA2", "DM4"]


def fetch(cache):
    os.makedirs(cache, exist_ok=True)
    for name, url in URLS.items():
        path = os.path.join(cache, name)
        if not os.path.exists(path):
            print("downloading", url)
            urllib.request.urlretrieve(url, path)


class Brain:
    """Whole-brain graph, used only for ranking candidates."""

    def __init__(self, cache):
        ann = pd.read_csv(os.path.join(cache, "annotations.tsv"), sep="\t", low_memory=False)
        self.ann = ann.drop_duplicates("root_id").set_index("root_id")
        con = pd.read_parquet(os.path.join(cache, "Connectivity_783.parquet"))
        self.con = con
        ids = np.unique(np.concatenate([con.Presynaptic_ID.values, con.Postsynaptic_ID.values]))
        self.ids = ids
        self.n = len(ids)
        self.pre = np.searchsorted(ids, con.Presynaptic_ID.values)
        self.post = np.searchsorted(ids, con.Postsynaptic_ID.values)
        self.count = con.Connectivity.values.astype(np.int64)
        self.sign = np.where(con.Excitatory.values > 0, 1, -1)

        def col(name):
            return np.array([str(v) for v in self.ann[name].reindex(ids).values])

        self.cell_type = col("cell_type")
        self.side = col("side")
        self.super_class = col("super_class")
        self.top_nt = col("top_nt")
        self.sub_class = col("cell_sub_class")
        exc_in = np.bincount(self.post, weights=self.count * (self.sign > 0), minlength=self.n)
        exc_in[exc_in == 0] = 1
        frac = self.count * self.sign / exc_in[self.post]
        self.W = sp.csr_matrix((frac, (self.post, self.pre)), shape=(self.n, self.n))
        self.WT = self.W.T.tocsr()
        self.C = sp.csr_matrix((self.count, (self.post, self.pre)), shape=(self.n, self.n))

    def index_of(self, root_ids):
        pos = np.searchsorted(self.ids, root_ids)
        ok = (pos < self.n) & (self.ids[np.minimum(pos, self.n - 1)] == root_ids)
        return pos[ok]

    def of_type(self, pred):
        return np.array([i for i, t in enumerate(self.cell_type) if pred(t)], dtype=np.int64)

    def forward_flow(self, src, hops):
        x = np.zeros(self.n); x[src] = 1.0; total = np.zeros(self.n)
        for _ in range(hops):
            x = np.clip(self.W @ x, 0, None); total += x
        return total

    def backward_flow(self, dst, hops):
        x = np.zeros(self.n); x[dst] = 1.0; total = np.zeros(self.n)
        for _ in range(hops):
            x = np.clip(self.WT @ x, 0, None); total += x
        return total

    def syn_from(self, src, dst):
        """Synapse count from each neuron in src onto the dst set (vector over src)."""
        sub = self.C[dst][:, src]
        return np.asarray(sub.sum(axis=0)).ravel()

    def syn_onto(self, src, dst):
        """Synapse count each neuron in dst receives from the src set."""
        sub = self.C[dst][:, src]
        return np.asarray(sub.sum(axis=1)).ravel()


def top(cands, scores, k):
    """Deterministic top-k: by score desc, then root id asc."""
    order = sorted(range(len(cands)), key=lambda i: (-scores[i], int(cands[i])))
    return [int(cands[i]) for i in order[:k] if scores[i] > 0]


def build(cache):
    b = Brain(cache)
    role = {}      # brain index -> role
    extra = {}     # brain index -> dict of extra fields
    circuits = {}  # brain index -> list of circuits

    def add(idxs, r, circuit, **fields):
        for i in idxs:
            i = int(i)
            if i not in role:
                role[i] = r
                extra[i] = dict(fields)
            circuits.setdefault(i, [])
            if circuit not in circuits[i]:
                circuits[i].append(circuit)

    # ---- motor outputs -------------------------------------------------
    mn9 = b.of_type(lambda t: t == "CB0701")            # MN9 proboscis motor neuron pair
    gf = b.of_type(lambda t: t == "DNp01")              # Giant Fiber pair
    # ---- sensory sets --------------------------------------------------
    sugar = b.index_of(np.array(SHIU_SUGAR_IDS, dtype=np.int64))
    bitter = b.of_type(lambda t: t in ("LB1a", "LB1b", "LB1c", "LB1d"))
    jo_all = b.of_type(lambda t: t.startswith("JO-C") or t.startswith("JO-E"))

    # Grooming output: DNg11 (front-leg rubbing command DN, Guo et al. 2022).
    # Keep the DNg11 neuron with the strongest Johnston's-organ flow on each side.
    dng11 = b.of_type(lambda t: t == "DNg11")
    jo_flow = b.forward_flow(jo_all, 3)
    groom = []
    for s in ("left", "right"):
        c = [i for i in dng11 if b.side[i] == s]
        groom += [int(np.searchsorted(b.ids, r)) for r in top(b.ids[c], jo_flow[c], 1)]
    groom = np.array(groom)

    jon = b.index_of(np.array(top(b.ids[jo_all], b.backward_flow(groom, 3)[jo_all], K_JON)))

    loom = []
    for t in ("LPLC2", "LC4"):
        for s in ("left", "right"):
            c = np.array([i for i in b.of_type(lambda x, t=t: x == t) if b.side[i] == s])
            loom += list(b.index_of(np.array(top(b.ids[c], b.syn_from(c, gf), K_LOOM_PER_TYPE_SIDE))))
    loom = np.array(loom)

    # ---- olfaction + mushroom body ------------------------------------
    pns = b.of_type(lambda t: re.match(r"^(" + "|".join(GLOMERULI) + r")_[a-z]*PN$", t) is not None)
    orns = []
    for g in GLOMERULI:
        c = b.of_type(lambda t, g=g: t == "ORN_" + g)
        orns.append((g, b.index_of(np.array(top(b.ids[c], b.syn_from(c, pns), K_ORN_PER_GLOM)))))
    kcs = []
    kc_all = b.of_type(lambda t: t.startswith("KC"))
    for s in ("left", "right"):
        c = np.array([i for i in kc_all if b.side[i] == s])
        kcs += list(b.index_of(np.array(top(b.ids[c], b.syn_onto(pns, c), K_KC_PER_SIDE))))
    kcs = np.array(kcs)
    mbon_all = b.of_type(lambda t: t.startswith("MBON"))
    mbons = b.index_of(np.array(top(b.ids[mbon_all], b.syn_onto(kcs, mbon_all), K_MBON)))
    pam_all = b.of_type(lambda t: t.startswith("PAM"))
    ppl_all = b.of_type(lambda t: t.startswith("PPL1"))
    mb_targets = np.concatenate([mbons, kcs])
    pam = b.index_of(np.array(top(b.ids[pam_all], b.syn_from(pam_all, mbons), K_PAM)))
    # plus the PAMs that receive the most 2-hop flow from the visual system as a whole
    vis = np.array([i for i in range(b.n) if b.super_class[i] in ("visual_projection", "optic")])
    vis_flow = b.forward_flow(vis, 2)
    rest = np.array([i for i in pam_all if i not in set(pam.tolist())])
    pam = np.concatenate([pam, b.index_of(np.array(top(b.ids[rest], vis_flow[rest], K_PAM_VISUAL)))])
    ppl = b.index_of(np.array(top(b.ids[ppl_all], b.syn_from(ppl_all, mbons), K_PPL1)))
    apl = b.of_type(lambda t: t == "APL")

    # "Reel" input: the visual cells with the strongest 2-hop flow into kept PAMs.
    pam_back = b.backward_flow(pam, 2)
    reel = b.index_of(np.array(top(b.ids[vis], pam_back[vis], K_REEL)))

    add(mn9, "MOTOR_FEED", "FEED")
    add(gf, "MOTOR_ESCAPE", "ESCAPE")
    add(groom, "MOTOR_GROOM", "GROOM")
    add(sugar, "SENSORY_SUGAR", "FEED")
    add(bitter, "SENSORY_BITTER", "FEED")
    add(loom, "SENSORY_LOOM", "ESCAPE")
    add(jon, "SENSORY_JON", "GROOM")
    add(reel, "SENSORY_REEL", "REWARD")
    for g, ids in orns:
        add(ids, "SENSORY_ODOR", "LEARN", glomerulus=g)
    add(pns, "PN", "LEARN")
    add(kcs, "KC", "LEARN")
    for i in mbons:
        valence = "avoid" if b.top_nt[i] == "glutamate" else "approach"
        add([i], "MBON", "LEARN", valence=valence)
    add(pam, "REWARD_PAM", "REWARD")
    add(ppl, "PUNISH_PPL1", "LEARN")
    add(apl, "INTER", "LEARN")

    # ---- relays: interneurons on the strongest sensory->target paths ----
    fixed = set(role)
    def relays(src, dst, circuit, k=K_RELAY, inhibitory=False):
        fin = b.forward_flow(src, 2)
        if inhibitory:
            # signed influence of each neuron on dst within 2 hops; keep the most negative
            e = np.zeros(b.n); e[dst] = 1.0
            e1 = b.WT @ e
            influence = e1 + b.WT @ np.clip(e1, 0, None)
            fout = np.clip(-influence, 0, None)
        else:
            fout = b.backward_flow(dst, 2)
        score = fin * fout
        cand = np.array([i for i in np.nonzero(score > 0)[0] if i not in fixed])
        if len(cand) == 0:
            return
        for i in b.index_of(np.array(top(b.ids[cand], score[cand], k))):
            # Kenyon cells picked as relays keep their KC role (their MBON synapses are plastic)
            add([i], "KC" if b.cell_type[i].startswith("KC") else "INTER", circuit)

    relays(sugar, mn9, "FEED", k=2 * K_RELAY)
    relays(bitter, mn9, "FEED", inhibitory=True)
    relays(loom, gf, "ESCAPE")
    relays(jon, groom, "GROOM")
    relays(reel, pam, "REWARD", k=2 * K_RELAY)

    # ---- assemble ------------------------------------------------------
    role_order = ["SENSORY_SUGAR", "SENSORY_BITTER", "SENSORY_LOOM",
                  "SENSORY_JON", "SENSORY_REEL", "SENSORY_ODOR", "PN", "KC", "MBON",
                  "REWARD_PAM", "PUNISH_PPL1", "INTER", "MOTOR_FEED", "MOTOR_ESCAPE", "MOTOR_GROOM"]
    kept = sorted(role, key=lambda i: (role_order.index(role[i]), b.cell_type[i], b.side[i], int(b.ids[i])))
    pos = {i: k for k, i in enumerate(kept)}
    neurons = []
    for i in kept:
        n = {"id": str(int(b.ids[i])), "cellType": b.cell_type[i], "side": b.side[i],
             "role": role[i], "circuits": circuits[i], "nt": b.top_nt[i]}
        n.update(extra[i])
        neurons.append(n)
    keep = np.zeros(b.n, bool); keep[kept] = True
    m = keep[b.pre] & keep[b.post] & (b.pre != b.post)
    syn = sorted((pos[p], pos[q], int(c), int(s)) for p, q, c, s in
                 zip(b.pre[m], b.post[m], b.count[m], b.sign[m]))
    synapses = [list(t) for t in syn]
    return neurons, synapses


def self_test(neurons, synapses):
    eng = ReferenceEngine(neurons, synapses)
    out = {}
    roles = ["SENSORY_SUGAR", "SENSORY_BITTER", "SENSORY_LOOM",
             "SENSORY_JON", "SENSORY_REEL"]

    def readout(x):
        r = {k: [round(float(x[i]), 4) for i in eng.by_role(k)]
             for k in ("MOTOR_FEED", "MOTOR_ESCAPE", "MOTOR_GROOM")}
        r["REWARD_PAM_mean"] = round(float(np.mean(x[eng.by_role("REWARD_PAM")])), 4)
        return r

    for r in roles:
        x = eng.run({i: 1.0 for i in eng.by_role(r)}, 150)
        out[r] = readout(x)
    # sugar + bitter together: bitter should suppress feeding
    x = eng.run({i: 1.0 for i in eng.by_role("SENSORY_SUGAR") + eng.by_role("SENSORY_BITTER")}, 150)
    out["SUGAR_PLUS_BITTER"] = readout(x)
    for s in ("left", "right"):
        idx = [i for i in eng.by_role("SENSORY_LOOM") if neurons[i]["side"] == s]
        x = eng.run({i: 1.0 for i in idx}, 150)
        out["LOOM_" + s] = {"MOTOR_ESCAPE_by_side": {neurons[i]["side"]: round(float(x[i]), 4)
                                                     for i in eng.by_role("MOTOR_ESCAPE")}}
    for g in GLOMERULI:
        idx = [i for i, n in enumerate(neurons) if n.get("glomerulus") == g]
        x = eng.run({i: 1.0 for i in idx}, 150)
        out["ODOR_" + g] = {"valence": round(float(eng.valence(x)), 4),
                            "KC_active": int(sum(1 for i in eng.by_role("KC") if x[i] >= 0.1))}
    out["LEARNING"] = eng.learning_protocol("DM2", "VA2")
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--cache", required=True)
    ap.add_argument("--out", required=True)
    args = ap.parse_args()
    fetch(args.cache)
    neurons, synapses = build(args.cache)
    doc = {
        "meta": {
            "version": 2,
            "dataset": "FlyWire adult female whole-brain connectome (FAFB), materialization v783",
            "edges_source": "Connectivity_783.parquet from Shiu et al. 2024 Nature 634:210 "
                            "(github.com/philshiu/Drosophila_brain_model)",
            "annotations_source": "FlyWire neuron annotations, Schlegel et al. 2024 Nature 634:139 "
                                  "(github.com/flyconnectome/flywire_annotations)",
            "builder": "tools/connectome/build_connectome.py (deterministic, reproducible)",
            "count_meaning": "number of synapses from pre to post neuron, as in the Shiu et al. 2024 "
                             "connectivity table (all edges among kept neurons, no extra threshold)",
            "sign_meaning": "+1 excitatory, -1 inhibitory, from the predicted presynaptic transmitter "
                            "(GABA and glutamate inhibitory), as in Shiu et al. 2024",
            "synapse_row_format": "[preIndex, postIndex, count, sign] indices into neurons[]",
            "license": "FlyWire connectome data: CC BY-NC 4.0 (non-commercial). Cite Dorkenwald et al. "
                       "2024, Schlegel et al. 2024 and Shiu et al. 2024.",
            "simplifications": [
                "Only a subgraph is kept; the rest of the brain is not simulated.",
                "Activations are firing rates between 0 and 1 (leaky rate model), not spikes.",
                "Looming detectors (LPLC2, LC4) and reel cells receive input directly; the optic-lobe "
                "stages before them are skipped.",
                "Relays are the interneurons with the strongest two-hop path flow between each "
                "sensory set and its target; every real edge among kept neurons is retained, "
                "inhibitory ones included.",
                "MBON valence follows Aso et al. 2014: glutamatergic MBONs promote avoidance, "
                "cholinergic and GABAergic MBONs promote approach.",
                "Dopamine-dependent plasticity of Kenyon cell to MBON synapses (Hige et al. 2015) is "
                "modelled as a runtime multiplier on those edges; the stored counts never change.",
                "Hunger, energy, cleanliness and the reel meter are game variables, not neurons.",
            ],
        },
        "engine": ENGINE,
        "neurons": neurons,
        "synapses": synapses,
    }
    doc["selfTest"] = self_test(neurons, synapses)
    with open(args.out, "w") as f:
        json.dump(doc, f, separators=(",", ":"))
    from collections import Counter
    print(len(neurons), "neurons", len(synapses), "synapses")
    print(Counter(n["role"] for n in neurons))
    print(json.dumps(doc["selfTest"], indent=1))


if __name__ == "__main__":
    main()
