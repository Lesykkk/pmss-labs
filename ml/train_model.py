"""Train the on-device driving style classifier for lab 6.

The script generates synthetic accelerometer windows for three classes,
trains a small 1D-CNN and exports it as a TensorFlow Lite model:

    input  float32 [1, 20, 3]  raw accelerometer x, y, z in m/s2, 20 Hz, 1 s window
    output float32 [1, 3]      softmax probabilities for CALM, AGGRESSIVE, ANOMALY

Usage:
    python ml/train_model.py

Requires: tensorflow, numpy.
"""

import json
from pathlib import Path

import numpy as np
import tensorflow as tf

WINDOW = 20
SAMPLE_RATE_HZ = 20
G = 9.81
CLASSES = ["CALM", "AGGRESSIVE", "ANOMALY"]
SAMPLES_PER_CLASS = 6000
SEED = 7

ROOT = Path(__file__).resolve().parents[1]
MODEL_PATH = ROOT / "app" / "src" / "main" / "assets" / "driving_style.tflite"
INFO_PATH = ROOT / "ml" / "model_info.json"

rng = np.random.default_rng(SEED)


def random_unit():
    v = rng.normal(size=3)
    return v / np.linalg.norm(v)


def gravity():
    """Gravity vector for a random but plausible phone orientation."""
    roll = rng.random()
    if roll < 0.4:
        base = np.array([0.0, 1.0, 0.0])  # portrait, upright (emulator default)
    elif roll < 0.8:
        base = np.array([0.0, 0.0, 1.0])  # lying flat on the dashboard
    else:
        base = random_unit()
    tilt = rng.normal(scale=0.2, size=3)
    g = base + tilt
    return G * g / np.linalg.norm(g)


def base_window():
    """Gravity plus sensor noise and gentle low-frequency movement."""
    t = np.arange(WINDOW)
    window = np.tile(gravity(), (WINDOW, 1))
    window += rng.normal(scale=rng.uniform(0.03, 0.35), size=(WINDOW, 3))
    if rng.random() < 0.7:
        amplitude = rng.uniform(0.0, 1.0)
        period = rng.uniform(25, 120)
        window += np.outer(np.sin(2 * np.pi * t / period + rng.uniform(0, 6.3)), random_unit()) * amplitude
    return window


def calm():
    window = base_window()
    if rng.random() < 0.3:
        # Slow change of phone orientation within one second.
        drift = np.linspace(0, 1, WINDOW)[:, None] * random_unit() * rng.uniform(0.3, 1.2)
        window += drift
    return window


def driving_direction():
    """Mostly along device x / y, sometimes an arbitrary direction."""
    if rng.random() < 0.75:
        direction = np.zeros(3)
        direction[rng.integers(0, 2)] = rng.choice([-1.0, 1.0])
        direction += rng.normal(scale=0.15, size=3)
        return direction / np.linalg.norm(direction)
    return random_unit()


def smooth_pulse(duration, shape):
    x = np.linspace(0, 1, duration)
    if shape == "sine":
        return np.sin(np.pi * x)
    rise = max(3, duration // 4)
    pulse = np.ones(duration)
    pulse[:rise] = np.linspace(0, 1, rise)
    pulse[-rise:] = np.linspace(1, 0, rise)
    return pulse


def aggressive():
    window = base_window()
    kind = rng.random()
    if kind < 0.6:
        for _ in range(rng.integers(1, 3)):
            duration = int(rng.integers(6, 24))
            amplitude = rng.uniform(2.5, 7.0)
            pulse = smooth_pulse(duration, rng.choice(["sine", "trapezoid"])) * amplitude
            start = int(rng.integers(-duration // 3, WINDOW - 4))
            signal = np.zeros(WINDOW)
            for i, value in enumerate(pulse):
                if 0 <= start + i < WINDOW:
                    signal[start + i] = value
            window += np.outer(signal, driving_direction())
    elif kind < 0.85:
        # Slalom: quick left-right changes of lateral acceleration.
        t = np.arange(WINDOW)
        period = rng.uniform(8, 22)
        amplitude = rng.uniform(2.5, 5.5)
        window += np.outer(np.sin(2 * np.pi * t / period + rng.uniform(0, 6.3)), driving_direction()) * amplitude
    else:
        # Fast change of orientation / sustained hard manoeuvre starting inside the window.
        start = int(rng.integers(2, 12))
        ramp = int(rng.integers(3, 7))
        amplitude = rng.uniform(3.0, 7.0)
        signal = np.zeros(WINDOW)
        signal[start:start + ramp] = np.linspace(0, 1, ramp)[: WINDOW - start]
        signal[start + ramp:] = 1.0
        window += np.outer(signal, driving_direction()) * amplitude
    return window


def anomaly():
    window = calm() if rng.random() < 0.7 else aggressive()
    if rng.random() < 0.7:
        # Pothole / impact: a very short, very strong spike.
        for _ in range(rng.integers(1, 3)):
            length = int(rng.integers(1, 4))
            start = int(rng.integers(0, WINDOW - length + 1))
            direction = np.array([0.0, 0.0, 1.0]) if rng.random() < 0.5 else random_unit()
            amplitude = rng.uniform(9.0, 25.0) * rng.choice([-1.0, 1.0])
            window[start:start + length] += direction * amplitude
    else:
        # Violent vibration burst (rough road, collision, phone fell).
        length = int(rng.integers(4, 9))
        start = int(rng.integers(0, WINDOW - length + 1))
        window[start:start + length] += rng.normal(scale=rng.uniform(5.0, 10.0), size=(length, 3))
    return window


def dataset(count):
    generators = [calm, aggressive, anomaly]
    x = np.zeros((count * len(generators), WINDOW, 3), dtype=np.float32)
    y = np.zeros(count * len(generators), dtype=np.int32)
    i = 0
    for label, generator in enumerate(generators):
        for _ in range(count):
            x[i] = generator()
            y[i] = label
            i += 1
    order = rng.permutation(len(y))
    return x[order], y[order]


class Preprocess(tf.keras.layers.Layer):
    """Inside the model: g units, remove the mean (gravity/orientation), add |a| - 1g."""

    def call(self, inputs):
        scaled = inputs / G
        centered = scaled - tf.reduce_mean(scaled, axis=1, keepdims=True)
        magnitude = tf.sqrt(tf.reduce_sum(tf.square(scaled), axis=-1, keepdims=True)) - 1.0
        return tf.concat([centered, magnitude], axis=-1)


def build_model():
    inputs = tf.keras.Input(shape=(WINDOW, 3), name="acceleration")
    x = Preprocess()(inputs)
    x = tf.keras.layers.Conv1D(16, 3, padding="same", activation="relu")(x)
    x = tf.keras.layers.Conv1D(32, 3, padding="same", activation="relu")(x)
    x = tf.keras.layers.Concatenate()([
        tf.keras.layers.GlobalMaxPooling1D()(x),
        tf.keras.layers.GlobalAveragePooling1D()(x),
    ])
    x = tf.keras.layers.Dense(32, activation="relu")(x)
    x = tf.keras.layers.Dropout(0.2)(x)
    outputs = tf.keras.layers.Dense(len(CLASSES), activation="softmax", name="style")(x)
    model = tf.keras.Model(inputs, outputs)
    model.compile(optimizer="adam", loss="sparse_categorical_crossentropy", metrics=["accuracy"])
    return model


def confusion(y_true, y_pred):
    matrix = np.zeros((len(CLASSES), len(CLASSES)), dtype=int)
    for t, p in zip(y_true, y_pred):
        matrix[t, p] += 1
    return matrix


def main():
    tf.random.set_seed(SEED)
    x_train, y_train = dataset(SAMPLES_PER_CLASS)
    x_test, y_test = dataset(SAMPLES_PER_CLASS // 5)

    model = build_model()
    model.summary()
    model.fit(x_train, y_train, validation_split=0.15, epochs=25, batch_size=64, verbose=2)
    _, keras_accuracy = model.evaluate(x_test, y_test, verbose=0)

    # from_keras_model keeps the trained weights (from_concrete_functions lost them with Keras 3).
    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    tflite_model = converter.convert()
    MODEL_PATH.parent.mkdir(parents=True, exist_ok=True)
    MODEL_PATH.write_bytes(tflite_model)

    interpreter = tf.lite.Interpreter(model_content=tflite_model)
    interpreter.allocate_tensors()
    input_detail = interpreter.get_input_details()[0]
    output_detail = interpreter.get_output_details()[0]
    predictions = []
    for window in x_test:
        interpreter.set_tensor(input_detail["index"], window[None, ...])
        interpreter.invoke()
        predictions.append(int(np.argmax(interpreter.get_tensor(output_detail["index"])[0])))
    predictions = np.array(predictions)
    tflite_accuracy = float(np.mean(predictions == y_test))
    matrix = confusion(y_test, predictions)

    info = {
        "classes": CLASSES,
        "sample_rate_hz": SAMPLE_RATE_HZ,
        "window": WINDOW,
        "input": {"name": input_detail["name"], "shape": input_detail["shape"].tolist(), "dtype": "float32",
                  "units": "m/s2, raw accelerometer x, y, z (with gravity)"},
        "output": {"name": output_detail["name"], "shape": output_detail["shape"].tolist(), "dtype": "float32",
                   "meaning": "softmax probabilities in CLASSES order"},
        "parameters": int(model.count_params()),
        "model_bytes": len(tflite_model),
        "train_windows": int(len(y_train)),
        "test_windows": int(len(y_test)),
        "keras_test_accuracy": round(float(keras_accuracy), 4),
        "tflite_test_accuracy": round(tflite_accuracy, 4),
        "confusion_matrix": {"rows_true_cols_predicted": CLASSES, "values": matrix.tolist()},
    }
    INFO_PATH.write_text(json.dumps(info, indent=2), encoding="utf-8")
    print(json.dumps(info, indent=2))
    print(f"Saved {MODEL_PATH} ({len(tflite_model)} bytes)")


if __name__ == "__main__":
    main()
