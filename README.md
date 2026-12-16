# Feed My Fly

A virtual pet whose brain is real.

The fly in this app is driven by 422 actual neurons from the
[FlyWire](https://flywire.ai) map of an adult *Drosophila melanogaster* brain,
wired together by their 6,924 real synapses. When you offer it sugar, the signal
travels through the same gustatory neurons a real fly has, down the same relay
cells, into MN9 — the motor neuron that extends the proboscis — and the fly eats
because MN9 fired, not because a line of code said so.

You can open the brain at any time and watch it happen.

![the fly](art/fly/preview.png)

## What makes it different from other pet games

**Nothing about the fly's behaviour is scripted.** Feeding, escaping, grooming
and the dopamine stare all come out of the connectome. The game layer only
injects current into sensory neurons and reads motor neurons back.

**It learns, the way a fly learns.** Dopamine neurons firing while a scent is
present weaken the synapses from the active Kenyon cells onto the mushroom body
output neurons. Pair a smell with reward often enough and your fly starts to
like it. Your fly ends up different from everyone else's, because you raised it
differently.

**Bitter really does block feeding.** The inhibitory path from the bitter taste
neurons is in the data. Offer a coffee bean with the sugar and the fly stops
eating — because the inhibition reaches MN9, not because of a rule.

**Escape is lateralized.** A shadow on the left drives the left LPLC2 and LC4
cells hardest, so the left Giant Fiber (DNp01) reaches 0.77 while the right one
reaches 0.60. The asymmetry is in the wiring.

## The model

Each neuron carries an activity between 0 and 1. Every 100 ms the whole network
updates at once, double buffered, so the result never depends on iteration
order:

```
x_j(t+1) = clamp(LEAK·x_j + (1−LEAK)·clamp(GAIN·Σ_i w_ij·p_ij·x_i + I_j, 0, 1), 0, 1)
w_ij     = sign · count / (sum of excitatory synapse counts entering j)
LEAK = 0.6   GAIN = 0.95   tick = 100 ms
```

`sign` is +1 for an excitatory transmitter and −1 for GABA or glutamate, as in
Shiu et al. 2024. `p_ij` is 1 everywhere except on Kenyon cell → MBON synapses,
where dopamine depresses it over time; that is the learning. A behaviour starts
when any neuron of its motor role passes 0.5. **There are no random numbers
anywhere in the brain or the behaviour.**

## Verifying it

A Python reference implementation (`tools/connectome/reference_engine.py`)
computes golden values that are stored inside `connectome.json`, and the Kotlin
engine is tested against them:

```bash
./gradlew testDebugUnitTest
```

| Stimulus | Result |
|---|---|
| sugar neurons | MN9 reaches 0.67 / 0.63 |
| looming cells | DNp01 reaches 0.89 / 0.88 |
| Johnston's organ | DNg11 reaches 0.85 / 0.87 |
| reel cells | PAM dopamine mean 0.36 |
| sugar + bitter | MN9 held at 0.38 / 0.27, below threshold |
| reward pairing | CS+ valence 0.024 → 0.051 |

The tests also assert that the same stimulus sequence always produces identical
states, down to the bit.

## Rebuilding the brain

`connectome.json` is not hand-written. It is produced from the public FlyWire
data by a script with documented, deterministic selection rules — it chooses
*which* neurons to keep and never invents or edits a weight:

```bash
pip install numpy pandas pyarrow scipy
python3 tools/connectome/build_connectome.py \
    --cache tools/connectome/.cache \
    --out app/src/main/assets/connectome.json
```

It downloads about 130 MB on the first run (the connectivity table from
[Shiu et al.'s repository](https://github.com/philshiu/Drosophila_brain_model)
and the [FlyWire annotations](https://github.com/flyconnectome/flywire_annotations)).

## What is in the subgraph

| Circuit | Neurons |
|---|---|
| Feeding | 20 sugar and 42 bitter gustatory neurons → relays → MN9 pair |
| Escape | 24 LPLC2 and LC4 looming detectors → relays → DNp01 pair (Giant Fibers) |
| Grooming | 24 Johnston's organ neurons → relays → DNg11 pair |
| Reward | 10 visual relay cells → 14 PAM dopamine neurons |
| Learning | 32 olfactory receptor neurons, 12 projection neurons, 148 Kenyon cells, 14 MBONs, 4 PPL1 |

## Building the app

```bash
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`. Every push also builds it on
GitHub Actions, so you can download the APK from the Actions tab without
installing anything locally. Pushing a tag like `v2.0.0` publishes it as a
release.

Requirements: Android 8.0 (API 26) or newer, JDK 17.

## Licensing, and what it means for publishing

The app code is MIT. **The connectome data is CC BY-NC 4.0 — non-commercial.**
A free release on the Play Store is fine. Ads, paid downloads or in-app
purchases are not, unless you get permission from the FlyWire data owners or
swap in differently licensed data. See [LICENSE](LICENSE).

## Credits

- Dorkenwald S. et al. (2024). Neuronal wiring diagram of an adult brain. *Nature* **634**, 124–138.
- Schlegel P. et al. (2024). Whole-brain annotation and multi-connectome cell typing of *Drosophila*. *Nature* **634**, 139–152.
- Shiu P. K. et al. (2024). A leaky integrate-and-fire computational model based on the connectome of the entire adult *Drosophila* brain reveals insights into sensorimotor processing. *Nature* **634**, 210–219.
