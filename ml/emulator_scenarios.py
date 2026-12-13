"""Drive the emulator accelerometer for lab 6/7 demos and screenshots.

Sends `adb emu sensor set acceleration x:y:z` at ~20 Hz, so the on-device model
sees calm driving, aggressive driving (slalom / hard braking) or an anomaly (pothole spike).

Usage:
    python ml/emulator_scenarios.py calm|slalom|braking|pothole|jitter [seconds] [--shot out.png]

The emulator must be running and the app opened on the "Моніторинг" tab.
"""

import math
import os
import subprocess
import sys
import threading
import time
from pathlib import Path

SDK = Path(os.environ.get("ANDROID_HOME", Path.home() / "AppData/Local/Android/Sdk"))
ADB = str(SDK / "platform-tools" / ("adb.exe" if os.name == "nt" else "adb"))
GRAVITY = (0.0, 9.77, 0.81)  # portrait, upright: emulator default


def set_acceleration(x, y, z):
    subprocess.run([ADB, "emu", "sensor", "set", "acceleration", f"{x:.2f}:{y:.2f}:{z:.2f}"],
                   stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, check=False)


def calm(t):
    return 0.15 * math.sin(t * 2.1), 0.1 * math.sin(t * 1.3), 0.1 * math.cos(t * 1.7)


def slalom(t):
    return 5.0 * math.sin(2 * math.pi * t / 0.8), 0.0, 0.0


def braking(t):
    phase = t % 1.5
    return 0.0, -6.0 * math.sin(math.pi * phase / 0.8) if phase < 0.8 else 0.0, 0.0


def pothole(t):
    phase = t % 2.0
    return 0.0, 0.0, 18.0 if 1.0 <= phase < 1.1 else 0.0


def jitter(t):
    """Road vibration: single-sample X spikes of 4 m/s² every 0.5 s. The EMA filter must swallow them."""
    return (4.0 if int(t * 25) % 12 == 0 else 0.0), 0.0, 0.0


def screenshot(path):
    with open(path, "wb") as out:
        subprocess.run([ADB, "exec-out", "screencap", "-p"], stdout=out, check=True)


def run(scenario, seconds, shot=None):
    shape = {"calm": calm, "slalom": slalom, "braking": braking, "pothole": pothole, "jitter": jitter}[scenario]
    if shot:
        delay = seconds - 1.2 if scenario != "pothole" else 1.6
        threading.Timer(delay, screenshot, args=[shot]).start()
    start = time.monotonic()
    while (t := time.monotonic() - start) < seconds:
        dx, dy, dz = shape(t)
        set_acceleration(GRAVITY[0] + dx, GRAVITY[1] + dy, GRAVITY[2] + dz)
        time.sleep(0.04)
    set_acceleration(*GRAVITY)


if __name__ == "__main__":
    args = sys.argv[1:]
    shot = None
    if "--shot" in args:
        i = args.index("--shot")
        shot = args[i + 1]
        del args[i:i + 2]
    run(args[0], float(args[1]) if len(args) > 1 else 6.0, shot)
