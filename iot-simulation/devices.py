# devices.py ---------------------------------------------------------
# Creates one simulation module, 2 IoT Edge gateways (g-0, g-1)
# and 10 wearable-sensor devices (w-<gw>-<idx>) in Azure IoT Hub.

import sys, os
from azure.iot.hub import IoTHubRegistryManager

SERVICE_CONNECTION_STRING = "HostName=x23312599.azure-devices.net;SharedAccessKeyName=iothubowner;SharedAccessKey=DgnPZVHwAyIhpSrNGYBmpGvZMN7SfFVGlAIoTGpSiso="

NUM_GATEWAYS      = 2          # g-0 .. g-1
WEARABLES_PER_GW  = 5          # w-0-0 .. w-1-4

registry = IoTHubRegistryManager(SERVICE_CONNECTION_STRING)

def create_device(device_id, edge=False):
    try:
        device = registry.get_device(device_id)
        print(f"{device_id} exists.")
    except Exception:
        device = registry.create_device_with_sas(device_id, None, None, "enabled")
        print(f"{device_id} created.")

    if edge:
        twin = { "properties": { "desired": { "capabilities": { "iotEdge": True }}}}
        registry.update_twin(device_id, twin, "*")
    return device

def tag_parent(child_id, parent_id):
    twin_patch = { "tags": { "parent": parent_id }}
    registry.update_twin(child_id, twin_patch, "*")

# 1) simulation module
create_device("simulateModule")
tag_parent("simulateModule", "none")

# 2) gateways
for g in range(NUM_GATEWAYS):
    gw_id = f"g-{g}"
    create_device(gw_id, edge=True)

# 3) sensor devices per wearable
for g in range(NUM_GATEWAYS):
    parent = f"g-{g}"
    for w in range(WEARABLES_PER_GW):
        dev_id = f"sensor-{g}-{w}"
        create_device(dev_id)
        tag_parent(dev_id, parent)
