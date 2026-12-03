"""Compose both Green Garden themes and synthesize original game cues at 24 kHz."""
from pathlib import Path
import wave

import numpy as np

RATE = 24_000
OUT = Path(__file__).resolve().parents[3] / "src/main/resources/assets/green-garden/audio"
RNG = np.random.default_rng(2010)
TAU = 2 * np.pi


def time(seconds):
    return np.arange(round(seconds * RATE)) / RATE


def noise(t, smooth=1):
    dry = RNG.uniform(-1, 1, len(t))
    return np.convolve(dry, np.ones(smooth) / smooth, "same") if smooth > 1 else dry


def shape(t, attack, release):
    return np.clip(np.minimum(t / attack, (t[-1] - t) / release), 0, 1)


def mallet(midi, length=.58):
    t = time(length)
    hz = 440 * 2 ** ((midi - 69) / 12)
    x = TAU * hz * t
    return shape(t, .003, .05) * (
        np.sin(x) * np.exp(-6.0 * t) + .31 * np.sin(3.99 * x) * np.exp(-18 * t)
        + .083 * np.sin(9.08 * x) * np.exp(-46 * t)
    )


def flute(midi, length):
    t = time(length)
    hz = 440 * 2 ** ((midi - 69) / 12)
    x = TAU * hz * t + 0.63 * np.sin(TAU * 4.7 * t)
    return shape(t, .1, .18) * (np.sin(x) + .17 * np.sin(2 * x) + .17 * noise(t, 13))


def drum(hz, length=.25):
    t = time(length)
    x = TAU * (hz * t + .36 * (1 - np.exp(-42 * t)))
    return shape(t, .004, .035) * (np.sin(x) * np.exp(-18 * t) + .40 * noise(t, 5) * np.exp(-82 * t))


def leaves(length, damping=24):
    t = time(length)
    return noise(t, 4) * shape(t, .005, .022) * np.exp(-damping * t)


def chirp(low, high, length, roughness=.12):
    t = time(length)
    x = TAU * (low * t + (high - low) * t * t / (2 * length))
    return shape(t, .021, .06) * (np.sin(x) + roughness * np.sin(2.7 * x) + .25 * noise(t, 9))


def write(name, signal):
    assert np.max(np.abs(signal)) < 1, name
    channels = 1 if signal.ndim == 1 else signal.shape[1]
    with wave.open(str(OUT / f"{name}.wav"), "wb") as output:
        output.setparams((channels, 2, RATE, 0, "NONE", "not compressed"))
        output.writeframes((signal * 32767).astype("<i2").tobytes())


def music(name, bpm, arena):
    beat = 60 / bpm
    bars = 8
    mix = np.zeros((round(bars * 4 * beat * RATE), 2))

    def add(at, sample, volume, pan=0):
        indices = (round(at * beat * RATE) + np.arange(len(sample))) % len(mix)
        mix[indices] += sample[:, None] * volume * np.sqrt(np.array([1 - pan, 1 + pan]) / 2)

    roots = (48, 48, 53, 55, 48, 51, 53, 55)
    motifs = (
        (72, 75, 79, 77), (72, 70, 67, 70), (77, 79, 82, 79), (70, 72, 75, 74),
        (72, 75, 79, 82), (75, 77, 79, 75), (77, 79, 82, 84), (79, 77, 74, 70),
    )
    for bar, (root, motif) in enumerate(zip(roots, motifs)):
        start = bar * 4
        for off, note in zip((0, .75, 1.5, 2.5) if arena else (0, 1.5, 2.75, 3.5), motif):
            add(start + off, mallet(note), .125, -.32)
            add(start + off + .37, mallet(note, .35), .026, .55)
        for off, note in ((0, root), (1.5, root + 7), (2.5, root + 12)):
            add(start + off, mallet(note, .66), .17, .15)
        rhythms = ((0, 89), (.75, 192), (1.5, 123), (2, 85), (2.75, 174), (3.5, 117)) if arena else (
            (0, 91), (1.5, 166), (3, 117),
        )
        for off, hz in rhythms:
            add(start + off, drum(hz), .23 if arena else .105, .15 if hz < 100 else -.3)
        for off in ((.5, 1, 1.75, 2.5, 3, 3.75) if arena else (.5, 2, 3.5)):
            add(start + off, leaves(.16), .23 if arena else .105, .63)
        if not arena and bar % 2 == 0:
            add(start + 2.25, flute(motif[1], 1.1), .073, .33)
            add(start + 3.7, flute(motif[2], 1.2), .057, .05)
        if bar % 3 == 1:
            add(start + 3.1, chirp(1450, 2450, .19), .025, .8)
            add(start + 3.42, chirp(2250, 1780, .14), .018, .55)
    # A quiet, cyclic canopy bed avoids a discontinuity at the loop boundary.
    t = np.arange(len(mix)) / len(mix)
    for harmonic in (193, 271, 383, 487, 617, 823):
        bed = np.sin(TAU * (t * harmonic + .35 * np.sin(TAU * t * 7)))
        mix[:, 0] += .002 * bed
        mix[:, 1] += .002 * np.roll(bed, harmonic)
    write(name, mix)


def layered(length, *layers):
    result = np.zeros(round(length * RATE))
    for start, sample, volume in layers:
        i = round(start * RATE)
        count = min(len(sample), len(result) - i)
        result[i:i + count] += sample[:count] * volume
    return result


def roar(length, lift):
    t = time(length)
    pitch = 61 * t + lift * (1 - np.exp(-7 * t))
    grain = 1 + .34 * np.sin(TAU * 35 * t)
    return shape(t, .072, .16) * (
        .22 * np.sin(TAU * pitch) * grain
        + .13 * np.sin(TAU * 2.6 * pitch) + .34 * noise(t, 11)
    )


def effects():
    t = time(.62)
    rumble = shape(t, .005, .105) * (
        .56 * drum(49, .62) + .71 * noise(t, 8) * np.exp(-6 * t)
        + .29 * noise(t, 2) * np.exp(-13 * t)
    )
    write("blast", layered(.73, (0, rumble, .92), (.12, leaves(.58, 6), .26)))
    write("step", layered(.17, (0, drum(111, .14), .22), (.019, leaves(.14, 19), .26)))
    write("step-alt", layered(.16, (0, drum(131, .13), .19), (.016, leaves(.13, 23), .29)))
    write("place", layered(.22, (0, drum(84, .17), .42), (.031, mallet(54, .18), .14)))
    write("kick", layered(.23, (0, drum(131, .19), .27), (.022, chirp(310, 81, .18), .19)))
    write("pickup", layered(.45, (0, mallet(76, .26), .25), (.08, mallet(83, .34), .29)))
    write("damage", layered(.40, (0, chirp(490, 99, .38), .30), (0, drum(117, .25), .28)))
    write("warning", layered(.65, (0, roar(.58, 7), .63), (0, drum(77, .35), .18)))
    write("bite", layered(.45, (0, roar(.30, 3), .62), (.048, drum(126, .31), .55)))
    write("breath", layered(.91, (0, roar(.90, 13), .64), (.04, leaves(.86, 2.6), .60)))
    write("gust", layered(.75, (0, chirp(122, 380, .62), .24), (.055, leaves(.68, 3.7), .70)))
    write("swoop", layered(.81, (0, roar(.75, 23), .55), (.205, chirp(693, 76, .57), .24),
                           (.34, drum(71, .39), .32)))
    for name, notes in (("exit", (67, 72, 79)), ("victory", (67, 72, 75, 79)), ("defeat", (67, 63, 55))):
        write(name, layered(1.27, *((i * .17, mallet(note, .73), .29) for i, note in enumerate(notes))))


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    music("jungle-lobby", 94, False)
    music("jungle-arena", 134, True)
    effects()
