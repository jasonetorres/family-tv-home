"""Original, deterministic UI earcons. No samples or external dependencies."""
from pathlib import Path
import math
import random
import struct
import wave

RATE = 48000
OUT = Path(__file__).resolve().parent / 'res' / 'raw'
OUT.mkdir(parents=True, exist_ok=True)


def write(name, duration, confirm=False):
    rng = random.Random(48 if confirm else 24)
    samples = []
    filtered = 0.0
    for i in range(round(RATE * duration)):
        t = i / RATE
        # Rounded onset, warm body and quiet, short glass resonance; no sharp click.
        attack = 1 - math.exp(-t / .0018)
        f = 660 if confirm else 740
        body = .58 * math.sin(2 * math.pi * f * t - .38 * math.exp(-t / .012)) * math.exp(-t / .021)
        body += .17 * math.sin(2 * math.pi * f * 2.01 * t) * math.exp(-t / .012)
        body += .10 * math.sin(2 * math.pi * f * .5 * t) * math.exp(-t / .026)
        glass = .095 * math.sin(2 * math.pi * (1320 if confirm else 1760) * t) * math.exp(-t / .037)
        filtered += .13 * (rng.uniform(-1, 1) - filtered)
        felt = filtered * .22 * math.exp(-t / .009)
        value = attack * (body + glass + felt)
        if confirm:
            u = max(0, t - .036)
            value += (1 - math.exp(-u / .003)) * .17 * math.sin(2 * math.pi * 990 * u) * math.exp(-u / .026)
        # Smoothly close the file, with headroom for overlapping fast navigation.
        value *= min(1, max(0, (duration-t)/.018)) * .42
        samples.append(value)
    path = OUT / f'{name}.wav'
    with wave.open(str(path), 'wb') as wav:
        wav.setparams((1, 2, RATE, 0, 'NONE', 'not compressed'))
        wav.writeframes(b''.join(struct.pack('<h', round(max(-1, min(1, s)) * 32767)) for s in samples))
    rms = math.sqrt(sum(s*s for s in samples)/len(samples))
    print(f'{path.name}: {duration*1000:.0f} ms, peak {20*math.log10(max(map(abs,samples))):.1f} dBFS, RMS {20*math.log10(rms):.1f} dBFS')


write('soft_step', .145)
write('soft_open', .195, confirm=True)


def write_pcm(name, samples):
    path = OUT / f'{name}.wav'
    with wave.open(str(path), 'wb') as wav:
        wav.setparams((1, 2, RATE, 0, 'NONE', 'not compressed'))
        wav.writeframes(b''.join(struct.pack('<h', round(max(-1, min(1, s)) * 32767)) for s in samples))
    peak = max(abs(s) for s in samples) or 1e-9
    rms = math.sqrt(sum(s * s for s in samples) / len(samples))
    print(f'{path.name}: {len(samples) / RATE * 1000:.0f} ms, peak {20 * math.log10(peak):.1f} dBFS, RMS {20 * math.log10(rms):.1f} dBFS')


def gift_sounds():
    """A short wheel tick and a small major chord. Original tones, same idea as the UI earcons."""
    rng = random.Random(7)
    tick = []
    for i in range(round(RATE * 0.045)):
        t = i / RATE
        noise = rng.uniform(-1, 1) * math.exp(-t / 0.004)
        body = math.sin(2 * math.pi * 980 * t) * math.exp(-t / 0.008)
        click = math.sin(2 * math.pi * 2400 * t) * math.exp(-t / 0.003)
        tick.append((0.22 * noise + 0.5 * body + 0.35 * click) * 0.5)
    write_pcm('gift_tick', tick)
    seconds = 0.85
    parts = ((523.25, 0.2, 0.28, 0.0), (659.25, 0.16, 0.32, 0.045), (783.99, 0.14, 0.36, 0.09), (1046.5, 0.07, 0.22, 0.13))
    chime = []
    for i in range(round(RATE * seconds)):
        t = i / RATE
        v = 0.0
        for freq, amp, decay, delay in parts:
            u = t - delay
            if u >= 0:
                v += amp * math.sin(2 * math.pi * freq * u) * math.exp(-u / decay)
        v *= min(1.0, t / 0.006) * min(1.0, max(0.0, (seconds - t) / 0.04))
        chime.append(v * 0.85)
    write_pcm('gift_chime', chime)
    seconds = 1.15
    notes = ((523.25, 0, 0.22), (659.25, 0.08, 0.2), (783.99, 0.16, 0.2), (1046.5, 0.26, 0.28), (1318.5, 0.40, 0.22), (1568, 0.52, 0.16))
    fan = []
    for i in range(round(RATE * seconds)):
        t = i / RATE
        v = 0.0
        for freq, delay, amp in notes:
            u = t - delay
            if u >= 0:
                v += amp * math.sin(2 * math.pi * freq * u) * math.exp(-u / 0.28)
        v *= min(1.0, t / 0.01) * min(1.0, max(0.0, (seconds - t) / 0.05))
        fan.append(v * 0.55)
    write_pcm('gift_fanfare', fan)
    soft = []
    sec = 0.55
    for i in range(round(RATE * sec)):
        t = i / RATE
        v = 0.22 * math.sin(2 * math.pi * 392 * t) * math.exp(-t / 0.22)
        v += 0.16 * math.sin(2 * math.pi * 311 * max(0, t - 0.12)) * math.exp(-max(0, t - 0.12) / 0.25)
        v *= min(1.0, t / 0.01)
        soft.append(v)
    write_pcm('gift_soft', soft)


gift_sounds()
