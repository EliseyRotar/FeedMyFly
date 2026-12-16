#!/usr/bin/env python3
"""Synthesizes all Feed My Fly sound effects (44.1 kHz, 16-bit mono WAV) into app/src/main/res/raw/.
Everything is soft-edged (fades, low-passed noise, peak-normalized well below 0 dBFS) for young ears.
Run: python3 art/sfx.py"""
import os, wave
import numpy as np

SR = 44100
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'app/src/main/res/raw')
os.makedirs(OUT, exist_ok=True)
rs = np.random.RandomState(42)


def t_(d): return np.arange(int(SR * d)) / SR


def lowpass(x, cutoff):
    # one-pole low-pass, applied twice for a gentler 12 dB/oct slope
    a = np.exp(-2 * np.pi * cutoff / SR)
    for _ in range(2):
        y = np.empty_like(x); s = 0.0
        for i in range(len(x)):
            s = (1 - a) * x[i] + a * s; y[i] = s
        x = y
    return x


def lowpass_fast(x, cutoff):
    # FFT brick-ish low-pass with a smooth roll-off (fast for long buffers)
    X = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR)
    X *= 1 / (1 + (f / cutoff) ** 4)
    return np.fft.irfft(X, len(x))


def bandpass_fast(x, lo, hi):
    X = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR)
    X *= (1 / (1 + (f / hi) ** 4)) * (1 - 1 / (1 + (f / lo) ** 4))
    return np.fft.irfft(X, len(x))


def env_adsr(n, a, d, s, r):
    e = np.ones(n) * s
    A, D, R = int(a * SR), int(d * SR), int(r * SR)
    e[:A] = np.linspace(0, 1, A, endpoint=False) if A else e[:A]
    e[A:A + D] = np.linspace(1, s, D, endpoint=False) if D else e[A:A + D]
    if R: e[-R:] *= np.linspace(1, 0, R) ** 2
    return e


def fade(x, fi=0.005, fo=0.02):
    x = x.copy(); a, b = int(fi * SR), int(fo * SR)
    if a: x[:a] *= np.linspace(0, 1, a)
    if b: x[-b:] *= np.linspace(1, 0, b)
    return x


def save(name, x, peak=0.7):
    x = np.asarray(x, dtype=np.float64)
    x = x - np.mean(x)
    m = np.max(np.abs(x)) or 1
    x = x / m * peak
    data = (np.clip(x, -1, 1) * 32767).astype('<i2')
    with wave.open(os.path.join(OUT, name + '.wav'), 'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(data.tobytes())
    print('%-24s %.2fs %6.1f KB' % (name, len(x) / SR, len(data) * 2 / 1024))


def chirp(f0, f1, d, shape='exp'):
    t = t_(d)
    f = f0 * (f1 / f0) ** (t / d) if shape == 'exp' else f0 + (f1 - f0) * t / d
    return np.sin(2 * np.pi * np.cumsum(f) / SR), f


# ---- buzz loop: exactly 1.0 s, every component completes whole cycles -> seamless ----
def buzz_loop():
    n = SR; t = np.arange(n) / SR
    f0 = 215.0  # integer cycles in 1 s
    x = np.zeros(n)
    for h, a in [(1, 1.0), (2, 0.55), (3, 0.32), (4, 0.2), (5, 0.12), (6, 0.07), (7, 0.05), (9, 0.03)]:
        x += a * np.sin(2 * np.pi * f0 * h * t + h * 0.7)
    # slight vibrato with whole cycles (6 Hz) -> phase via integer-cycle modulation
    vib = 0.004 * np.sin(2 * np.pi * 6 * t)
    x2 = np.zeros(n)
    phase = 2 * np.pi * f0 * (t + np.cumsum(vib) / SR * 0)  # keep periodic
    for h, a in [(1, 0.25), (2, 0.1)]:
        x2 += a * np.sin(2 * np.pi * (f0 + 2) * h * t)  # 2 Hz beating, periodic in 1 s
    x = x + x2
    am = 1 + 0.18 * np.sin(2 * np.pi * 4 * t) + 0.08 * np.sin(2 * np.pi * 11 * t + 1)
    x *= am
    # soften: gentle low-pass via FFT on a periodic signal stays periodic
    X = np.fft.rfft(x); f = np.fft.rfftfreq(n, 1 / SR); X *= 1 / (1 + (f / 1800) ** 2); x = np.fft.irfft(X, n)
    save('sfx_buzz_loop', x, 0.55)


def munch():
    out = np.zeros(int(SR * 0.62))
    for k, st in enumerate([0.0, 0.2, 0.4]):
        d = 0.15; n = int(SR * d)
        noise = bandpass_fast(rs.randn(n), 500, 3500)
        crunch = noise * (rs.rand(n) > 0.6) * 0.6 + noise * 0.4
        body = np.sin(2 * np.pi * np.cumsum(np.linspace(180, 110, n)) / SR) * 0.8
        e = np.exp(-t_(d) * 28)
        seg = (crunch * 0.7 + body) * e
        i = int(st * SR); out[i:i + n] += seg * (1 - k * 0.15)
    save('sfx_munch', fade(out, 0.002, 0.05), 0.6)


def slurp():
    d = 0.7; t = t_(d)
    s, f = chirp(260, 900, d)
    wob = 1 + 0.35 * np.sin(2 * np.pi * 18 * t)
    noise = bandpass_fast(rs.randn(len(t)), 600, 2600) * 0.35
    x = (s * 0.6 + noise) * wob * env_adsr(len(t), 0.05, 0.1, 0.8, 0.2)
    # little bubbly gulps
    for st in [0.18, 0.36, 0.52]:
        n = int(0.05 * SR); i = int(st * SR)
        x[i:i + n] += np.sin(2 * np.pi * np.cumsum(np.linspace(400, 900, n)) / SR) * np.hanning(n) * 0.6
    save('sfx_slurp', lowpass_fast(x, 3500), 0.6)


def yuck():
    # comedic "bleh": voiced vowel with falling pitch, formants ~ 'eh' then 'uh'
    d = 0.65; t = t_(d)
    f0 = 260 * (0.62 ** (t / d)) * (1 + 0.04 * np.sin(2 * np.pi * 22 * t))
    ph = 2 * np.pi * np.cumsum(f0) / SR
    src = sum(np.sin(k * ph) / k for k in range(1, 30))
    # formant shaping via two resonant bandpasses (FFT)
    X = np.fft.rfft(src); fr = np.fft.rfftfreq(len(src), 1 / SR)
    form = np.exp(-((fr - 550) / 180) ** 2) + 0.7 * np.exp(-((fr - 1750) / 260) ** 2) + 0.2 * np.exp(-((fr - 2600) / 300) ** 2)
    x = np.fft.irfft(X * form, len(src))
    tongue = bandpass_fast(rs.randn(len(t)), 300, 1200) * 0.08 * np.exp(-t * 10)  # little "bl" flutter
    x = (x + tongue) * env_adsr(len(t), 0.02, 0.1, 0.85, 0.22) * (1 + 0.3 * np.sin(2 * np.pi * 30 * t) * np.exp(-t * 8))
    save('sfx_yuck', x, 0.6)


def splash():
    d = 0.8; t = t_(d)
    n = rs.randn(len(t))
    x = bandpass_fast(n, 400, 5000) * np.exp(-t * 6) * env_adsr(len(t), 0.008, 0, 1, 0.1)
    for st, fr in [(0.05, 700), (0.12, 950), (0.2, 600), (0.3, 1200), (0.42, 850)]:
        m = int(0.07 * SR); i = int(st * SR)
        x[i:i + m] += np.sin(2 * np.pi * np.cumsum(np.linspace(fr, fr * 1.8, m)) / SR) * np.hanning(m) * 0.5
    save('sfx_splash', lowpass_fast(x, 6000), 0.6)


def bubble_pop():
    d = 0.16; t = t_(d)
    s, _ = chirp(600, 1500, 0.06)
    x = np.zeros(len(t)); x[:len(s)] = s * np.hanning(len(s) * 2)[:len(s)][::-1] * 0 + s * np.exp(-t_(0.06) * 30)
    click = rs.randn(len(t)) * np.exp(-t * 400) * 0.3
    ring = np.sin(2 * np.pi * 1400 * t) * np.exp(-t * 35) * 0.5
    save('sfx_bubble_pop', fade(lowpass_fast(x + click + ring, 7000), 0.001, 0.03), 0.6)


def swipe():
    d = 0.28; t = t_(d)
    n = rs.randn(len(t))
    X = np.fft.rfft(n); f = np.fft.rfftfreq(len(n), 1 / SR)
    x = np.fft.irfft(X * np.exp(-((f - 2500) / 1800) ** 2), len(n))
    e = np.sin(np.pi * t / d) ** 2
    save('sfx_swipe', x * e, 0.45)


def whoosh():
    d = 0.75; t = t_(d)
    n = rs.randn(len(t))
    # sweeping band by crossfading three bands
    lo = bandpass_fast(n, 150, 700); mid = bandpass_fast(n, 600, 2000); hi = bandpass_fast(n, 1800, 5000)
    p = t / d
    x = lo * (1 - p) + mid * np.sin(np.pi * p) + hi * p * 0.6
    e = env_adsr(len(t), 0.25, 0.0, 1, 0.4)
    buzz = sum(np.sin(2 * np.pi * 220 * h * t * (1 + 0.15 * p)) / h for h in range(1, 5)) * 0.25 * p
    save('sfx_whoosh', (x + buzz) * e, 0.55)


def chime():
    d = 1.6; t = t_(d)
    x = np.zeros(len(t))
    notes = [(0.0, 784.0), (0.09, 987.8), (0.18, 1174.7), (0.27, 1568.0)]  # G5 B5 D6 G6
    for st, f in notes:
        i = int(st * SR); tt = t[: len(t) - i]
        tone = (np.sin(2 * np.pi * f * tt) + 0.3 * np.sin(2 * np.pi * f * 2.01 * tt) + 0.12 * np.sin(2 * np.pi * f * 3.98 * tt))
        x[i:] += tone * np.exp(-tt * 3.2) * (1 - np.exp(-tt * 300))
    save('sfx_chime', fade(x, 0.001, 0.2), 0.6)


def tap():
    d = 0.07; t = t_(d)
    x = np.sin(2 * np.pi * 1100 * t) * np.exp(-t * 90) + 0.4 * np.sin(2 * np.pi * 2300 * t) * np.exp(-t * 140)
    save('sfx_tap', fade(x, 0.0008, 0.01), 0.5)


def snore():
    d = 2.0; t = t_(d)
    x = np.zeros(len(t))
    # inhale: soft rumbly snore (low buzz with flutter)
    a = int(1.0 * SR); ta = t[:a]
    f0 = 95 + 10 * np.sin(np.pi * ta / 1.0)
    ph = 2 * np.pi * np.cumsum(f0) / SR
    src = sum(np.sin(k * ph) / k ** 1.3 for k in range(1, 12)) * (1 + 0.5 * np.sin(2 * np.pi * 28 * ta))
    src += bandpass_fast(rs.randn(a), 200, 900) * 0.4
    x[:a] = lowpass_fast(src, 900) * np.sin(np.pi * ta / 1.0) ** 2
    # exhale: cute little whistle "pfyuu"
    b0 = int(1.15 * SR); b = int(0.7 * SR); tb = t_(0.7)
    wh, _ = chirp(1300, 900, 0.7)
    breath = bandpass_fast(rs.randn(b), 800, 3000) * 0.25
    x[b0:b0 + b] = (wh * 0.35 + breath) * np.sin(np.pi * tb / 0.7) ** 2
    save('sfx_snore', fade(x, 0.01, 0.1), 0.5)


def ambient_garden():
    d = 8.0; n = int(SR * d); t = np.arange(n) / SR
    # periodic soft wind (FFT-filtered noise is circular -> loops seamlessly)
    wind = rs.randn(n)
    X = np.fft.rfft(wind); f = np.fft.rfftfreq(n, 1 / SR)
    X *= 1 / (1 + (f / 500) ** 2) * (1 - 1 / (1 + (f / 60) ** 2))
    wind = np.fft.irfft(X, n)
    wind *= 1 + 0.4 * np.sin(2 * np.pi * t / d) + 0.2 * np.sin(2 * np.pi * 3 * t / d + 1)
    wind /= np.max(np.abs(wind))
    leaves = rs.randn(n); X = np.fft.rfft(leaves); X *= np.exp(-((f - 4000) / 2500) ** 2); leaves = np.fft.irfft(X, n)
    leaves *= (1 + np.sin(2 * np.pi * 2 * t / d)) * 0.5
    leaves /= np.max(np.abs(leaves))
    x = wind * 0.5 + leaves * 0.08
    # a few gentle birds (placed away from the loop seam)
    def bird(st, base, notes, gap=0.11, dur=0.08):
        for k in range(notes):
            i = int((st + k * gap) * SR); m = int(dur * SR); tt = np.arange(m) / SR
            fr = base * (1 + 0.25 * np.sin(np.pi * tt / dur)) * (1.06 if k % 2 else 1)
            s = np.sin(2 * np.pi * np.cumsum(fr) / SR) * np.sin(np.pi * tt / dur) ** 2
            x[i:i + m] += s * 0.16
    bird(1.2, 3200, 4); bird(3.9, 2600, 3, 0.14, 0.1); bird(5.6, 3600, 5, 0.09, 0.06); bird(6.7, 2900, 2, 0.18, 0.12)
    save('ambient_garden_loop', x, 0.35)


if __name__ == '__main__':
    for fn in [buzz_loop, munch, slurp, yuck, splash, bubble_pop, swipe, whoosh, chime, tap, snore, ambient_garden]:
        fn()
    total = sum(os.path.getsize(os.path.join(OUT, f)) for f in os.listdir(OUT) if f.endswith('.wav'))
    print('total raw: %.2f MB' % (total / 1048576))
