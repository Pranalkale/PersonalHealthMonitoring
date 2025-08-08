# plot_vital_device.py
import pandas as pd
import matplotlib.pyplot as plt

CSV_PATH  = "vital_telemetry.csv"
DEVICE_ID = "sensor-0-0"   # pick any deviceId
VITAL     = "HEART_RATE"

df = pd.read_csv(CSV_PATH, parse_dates=["timestamp"])
mask = (df["deviceId"] == DEVICE_ID) & (df["vitalType"] == VITAL)
data = df[mask].sort_values("timestamp")

plt.figure(figsize=(10, 6))
plt.plot(data["timestamp"], data["value"], marker="o", linestyle="-")
plt.title(f"{VITAL} over time · {DEVICE_ID}")
plt.xlabel("Timestamp")
plt.ylabel(VITAL.replace('_', ' ').title())
plt.xticks(rotation=45)
plt.grid(True)
plt.tight_layout()
fname = f"{DEVICE_ID}_{VITAL.lower()}.png"
plt.savefig(fname)
print(f"Saved {fname}")
plt.show()
