# plot_distribution_vitals.py
import pandas as pd
import matplotlib.pyplot as plt

CSV_PATH   = "vital_telemetry.csv"
VITAL_TYPE = "SKIN_TEMP"        # change to HEART_RATE, SPO2, ECG …

df = pd.read_csv(CSV_PATH, parse_dates=["timestamp"])
subset = df[df["vitalType"] == VITAL_TYPE]

plt.figure(figsize=(10, 6))
plt.hist(subset["value"], bins=15, edgecolor="black")
plt.title(f"Distribution of {VITAL_TYPE} readings")
plt.xlabel("Value")
plt.ylabel("Frequency")
plt.tight_layout()
plt.savefig(f"{VITAL_TYPE.lower()}_distribution.png")
print(f"Saved {VITAL_TYPE.lower()}_distribution.png")
plt.show()
