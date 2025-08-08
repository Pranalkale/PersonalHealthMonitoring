# sensors.py ---------------------------------------------------------
import random, uuid
from datetime import datetime

VITAL_TYPES = ["HEART_RATE", "SPO2", "ECG", "SKIN_TEMP"]

def simulate_vital_reading(gateway, wearable, vital):
    """Return a dict with a single vital-sign measurement."""
    if vital == "HEART_RATE":          # bpm
        value = random.gauss(75, 8)
    elif vital == "SPO2":              # %
        value = random.uniform(92, 100)
    elif vital == "ECG":               # simplified mV peak
        value = random.uniform(-1.0, 1.0)
    elif vital == "SKIN_TEMP":         # °C
        value = random.uniform(32.0, 37.5)
    else:
        value = None

    return {
        "id":       str(uuid.uuid4()),
        "timestamp": datetime.utcnow().isoformat(timespec="milliseconds") + "Z",
        "deviceId": f"sensor-{gateway}-{wearable}",
        "gatewayId": f"g-{gateway}",
        "vitalType": vital,
        "value": round(value, 2)
    }
