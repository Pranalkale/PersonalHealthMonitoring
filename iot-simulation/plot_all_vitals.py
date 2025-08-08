# plot_all_vitals.py
import pandas as pd
import matplotlib.pyplot as plt

CSV_PATH  = "vital_telemetry.csv"
GATEWAY_ID = "g-0"   # "g-1" for second gateway

df = pd.read_csv(CSV_PATH, parse_dates=["timestamp"])
gw_data = df[df["gatewayId"] == GATEWAY_ID]

plt.figure(figsize=(12, 8))
for vt in gw_data["vitalType"].unique():
    subset = gw_data[gw_data["vitalType"] == vt].sort_values("timestamp")
    plt.plot(subset["timestamp"], subset["value"], marker='.', linestyle='-', label=vt)

plt.title(f"All vital readings · {GATEWAY_ID}")
plt.xlabel("Timestamp")
plt.ylabel("Value")
plt.xticks(rotation=45)
plt.legend()
plt.grid(True)
plt.tight_layout()
plt.savefig(f"all_vitals_{GATEWAY_ID}.png")
print(f"Saved all_vitals_{GATEWAY_ID}.png")
plt.show()
