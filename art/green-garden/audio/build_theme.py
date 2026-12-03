"""Render the original eight-bar Green Garden loop using only Python's standard library."""
from array import array
from math import exp, sin, tau
from pathlib import Path
from sys import byteorder
import wave

RATE = 24000
BEAT = 0.54
TARGET = Path(__file__).resolve().parents[3] / "src/main/resources/assets/green-garden/audio/garden-loop.wav"

# (beat in bar, MIDI note, duration in beats). Empty spaces let the chords ring.
MELODY = (
    ((0, 74, .8), (1, 78, .65), (2, 81, .85), (3.25, 78, .62)),
    ((0, 76, .8), (1.5, 73, .6), (2.5, 76, 1.15)),
    ((0, 71, .75), (1, 74, .65), (2, 78, .8), (3, 76, .7)),
    ((0, 74, 1.2), (1.75, 71, .6), (3, 69, .7)),
    ((0, 74, .75), (1, 78, .7), (2, 81, .8), (3, 83, .65)),
    ((0, 81, 1.2), (1.5, 76, .6), (2.5, 73, 1.15)),
    ((0, 71, .65), (1, 74, .65), (2, 79, .8), (3, 78, .7)),
    ((0, 76, .85), (1, 73, .7), (2, 69, .8), (3, 73, .8)),
)
CHORDS = (
    (50, 62, 66, 69), (45, 61, 64, 69), (47, 59, 62, 66), (43, 59, 62, 67),
    (50, 62, 66, 69), (45, 61, 64, 69), (43, 59, 62, 67), (45, 61, 64, 67),
)


def add_note(mix, beat, midi, length, volume, overtone, decay):
    start = round(beat * BEAT * RATE)
    count = round(length * BEAT * RATE)
    frequency = 440 * 2 ** ((midi - 69) / 12)
    for sample in range(count):
        time = sample / RATE
        angle = tau * frequency * time
        envelope = min(1, time / 0.009, (count - sample) / (RATE * 0.065)) * exp(-time * decay)
        mix[(start + sample) % len(mix)] += (
            volume * envelope * (sin(angle) + overtone * sin(angle * 2))
        )


def main():
    mix = [0.0] * round(len(MELODY) * 4 * BEAT * RATE)
    for bar, (notes, chord) in enumerate(zip(MELODY, CHORDS)):
        start = bar * 4
        for beat, midi, length in notes:
            add_note(mix, start + beat, midi, length, .105, .39, 4.3)
            add_note(mix, start + beat + .4, midi, length, .011, .39, 5.1)
        root, third, middle, top = chord
        for beat, midi in enumerate((root, third, middle - 12, top)):
            add_note(mix, start + beat, midi, .92, .061 if beat % 2 == 0 else .045, .17, 3.4)
        add_note(mix, start + 2.5, third, .62, .025, .19, 5)

    samples = array("h", (round(sample * 32767) for sample in mix))
    if byteorder != "little":
        samples.byteswap()
    TARGET.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(TARGET), "wb") as output:
        output.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        output.writeframes(samples.tobytes())


if __name__ == "__main__":
    main()
