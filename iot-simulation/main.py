# main.py ------------------------------------------------------------
import time, json, csv, os
from azure.iot.device import IoTHubDeviceClient, Message
from sensors import simulate_vital_reading, VITAL_TYPES

CONNECTION_STRING = "HostName=x23312599.azure-devices.net;DeviceId=simulateModule;SharedAccessKey=zFeQjO01j2N1MwhSI9OtDyj9/otdxnHVk9SZ+YKTUdA="

NUM_GATEWAYS      = 2
WEARABLES_PER_GW  = 5
CSV_FILE          = "vital_telemetry.csv"

def init_csv():
    if not os.path.exists(CSV_FILE):
        with open(CSV_FILE, "w", newline="") as f:
            csv.writer(f).writerow(
                ["timestamp","deviceId","vitalType","gatewayId","value"])

def append_csv(rec):
    with open(CSV_FILE, "a", newline="") as f:
        csv.writer(f).writerow(
            [rec["timestamp"], rec["deviceId"], rec["vitalType"],
             rec["gatewayId"], rec["value"]])

def main():
    client = IoTHubDeviceClient.create_from_connection_string(CONNECTION_STRING)
    init_csv()
    print("Simulation started…  Ctrl-C to stop.")

    try:
        while True:
            for g in range(NUM_GATEWAYS):
                for w in range(WEARABLES_PER_GW):
                    for vital in VITAL_TYPES:
                        reading = simulate_vital_reading(g, w, vital)
                        append_csv(reading)

                        msg = Message(json.dumps(reading))
                        # example custom property
                        if vital == "HEART_RATE" and reading["value"] > 110:
                            msg.custom_properties["tachycardia"] = "true"
                        client.send_message(msg)
            time.sleep(0.5)   # 0.5-s sensor period
    except KeyboardInterrupt:
        print("Cancelled by user.")
    finally:
        client.shutdown()

if __name__ == "__main__":
    main()
