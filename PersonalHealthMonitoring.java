package org.fog.test.perfeval;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.LinkedList;
import java.util.List;

import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Log;
import org.cloudbus.cloudsim.Pe;
import org.cloudbus.cloudsim.Storage;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.power.PowerHost;
import org.cloudbus.cloudsim.provisioners.RamProvisionerSimple;
import org.cloudbus.cloudsim.sdn.overbooking.BwProvisionerOverbooking;
import org.cloudbus.cloudsim.sdn.overbooking.PeProvisionerOverbooking;
import org.fog.application.AppEdge;
import org.fog.application.AppLoop;
import org.fog.application.Application;
import org.fog.application.selectivity.FractionalSelectivity;
import org.fog.entities.Actuator;
import org.fog.entities.FogBroker;
import org.fog.entities.FogDevice;
import org.fog.entities.FogDeviceCharacteristics;
import org.fog.entities.Sensor;
import org.fog.entities.Tuple;
import org.fog.placement.Controller;
import org.fog.placement.ModuleMapping;
import org.fog.placement.ModulePlacementEdgewards;
import org.fog.placement.ModulePlacementMapping;
import org.fog.policy.AppModuleAllocationPolicy;
import org.fog.scheduler.StreamOperatorScheduler;
import org.fog.utils.FogLinearPowerModel;
import org.fog.utils.FogUtils;
import org.fog.utils.TimeKeeper;
import org.fog.utils.distribution.DeterministicDistribution;

public class PersonalHealthMonitoring {
    static List<FogDevice> fogDevices = new ArrayList<>();
    static List<Sensor> sensors = new ArrayList<>();
    static List<Actuator> actuators = new ArrayList<>();
    static int numSensors = 5;
    static String[] sensorTypes = {"HEART_RATE", "BLOOD_PRESSURE", "BODY_TEMPERATURE", "OXYGEN_SATURATION", "RESPIRATORY_RATE"};
    private static boolean CLOUD = false; // Set true for cloud-only deployment

    public static void main(String[] args) {
        Log.printLine("Starting Health Monitoring Simulation...");
        try {
            Log.disable();
            CloudSim.init(1, Calendar.getInstance(), false);
            FogBroker broker = new FogBroker("broker");
            String appId = "health_monitor";
            Application application = createApplication(appId, broker.getId());
            application.setUserId(broker.getId());
            createFogDevices(broker.getId(), appId);

            ModuleMapping moduleMapping = ModuleMapping.createModuleMapping();
            for (FogDevice device : fogDevices) {
                if (device.getName().startsWith("m-")) {
                    moduleMapping.addModuleToDevice("sensor_data_processor", device.getName());
                }
                if (!CLOUD && device.getName().startsWith("d-")) {
                    moduleMapping.addModuleToDevice("anomaly_detector", device.getName());
                }
            }
            moduleMapping.addModuleToDevice("user_interface", "cloud");
            if (CLOUD) {
                moduleMapping.addModuleToDevice("sensor_data_processor", "cloud");
                moduleMapping.addModuleToDevice("anomaly_detector", "cloud");
            }

            Controller controller = new Controller("master-controller", fogDevices, sensors, actuators);
            if (CLOUD) {
                controller.submitApplication(application, new ModulePlacementMapping(fogDevices, application, moduleMapping));
            } else {
                controller.submitApplication(application, new ModulePlacementEdgewards(fogDevices, sensors, actuators, application, moduleMapping));
            }

            TimeKeeper.getInstance().setSimulationStartTime(Calendar.getInstance().getTimeInMillis());
            CloudSim.startSimulation();
            CloudSim.stopSimulation();
            Log.printLine("Health Monitoring Simulation finished!");
        } catch (Exception e) {
            e.printStackTrace();
            Log.printLine("Error in HealthFog simulation");
        }
    }

    private static void createFogDevices(int userId, String appId) {
        FogDevice cloud = createFogDevice("cloud", 44800, 40000, 10000, 10000, 0, 0.01, 1648, 1332);
        cloud.setParentId(-1);
        fogDevices.add(cloud);

        FogDevice proxy = createFogDevice("proxy-server", 2800, 4000, 10000, 10000, 1, 0, 107.339, 83.4333);
        proxy.setParentId(cloud.getId());
        proxy.setUplinkLatency(100);
        fogDevices.add(proxy);

        FogDevice router = createFogDevice("d-0", 2800, 4000, 10000, 10000, 2, 0, 107.339, 83.4333);
        router.setParentId(proxy.getId());
        router.setUplinkLatency(2);
        fogDevices.add(router);

        for (int i = 0; i < numSensors; i++) {
            String id = "0-" + i;
            FogDevice wearable = createFogDevice("m-" + id, 500, 1000, 10000, 10000, 3, 0, 87.53, 82.44);
            wearable.setParentId(router.getId());
            wearable.setUplinkLatency(2);
            fogDevices.add(wearable);

            Sensor sensor = new Sensor("s-" + id, sensorTypes[i], userId, appId, new DeterministicDistribution(5));
            sensor.setGatewayDeviceId(wearable.getId());
            sensor.setLatency(1.0);
            sensors.add(sensor);

            Actuator actuator = new Actuator("alert-" + id, userId, appId, "ALERT_CONTROL");
            actuator.setGatewayDeviceId(wearable.getId());
            actuator.setLatency(1);
            actuators.add(actuator);
        }
    }

    private static Application createApplication(String appId, int userId) {
        Application application = Application.createApplication(appId, userId);
        application.addAppModule("sensor_data_processor", 10);
        application.addAppModule("anomaly_detector", 10);
        application.addAppModule("user_interface", 10);

        for (String sensorType : sensorTypes) {
            application.addAppEdge(sensorType, "sensor_data_processor", 100, 200, sensorType, Tuple.UP, AppEdge.SENSOR);
            application.addTupleMapping("sensor_data_processor", sensorType, "PROCESSED_DATA", new FractionalSelectivity(1.0));
        }
        application.addAppEdge("sensor_data_processor", "anomaly_detector", 50, 100, "PROCESSED_DATA", Tuple.UP, AppEdge.MODULE);
        application.addTupleMapping("anomaly_detector", "PROCESSED_DATA", "ANALYSIS_REPORT", new FractionalSelectivity(1.0));
        application.addTupleMapping("anomaly_detector", "PROCESSED_DATA", "ANOMALY_ALERT", new FractionalSelectivity(0.1));
        application.addAppEdge("anomaly_detector", "user_interface", 10, 50, "ANALYSIS_REPORT", Tuple.UP, AppEdge.MODULE);
        application.addAppEdge("anomaly_detector", "ALERT_CONTROL", 10, 50, "ANOMALY_ALERT", Tuple.DOWN, AppEdge.ACTUATOR);

        List<AppLoop> loops = new ArrayList<>();
        loops.add(new AppLoop(Arrays.asList("sensor_data_processor", "anomaly_detector", "user_interface")));
        loops.add(new AppLoop(Arrays.asList("anomaly_detector", "ALERT_CONTROL")));
        application.setLoops(loops);
        return application;
    }

    private static FogDevice createFogDevice(String nodeName, long mips, int ram, long upBw, long downBw, int level, double ratePerMips, double busyPower, double idlePower) {
        List<Pe> peList = new ArrayList<>();
        peList.add(new Pe(0, new PeProvisionerOverbooking(mips)));
        int hostId = FogUtils.generateEntityId();
        PowerHost host = new PowerHost(hostId, new RamProvisionerSimple(ram), new BwProvisionerOverbooking(10000), 1000000, peList, new StreamOperatorScheduler(peList), new FogLinearPowerModel(busyPower, idlePower));
        List<Host> hostList = new ArrayList<>(); hostList.add(host);
        FogDeviceCharacteristics characteristics = new FogDeviceCharacteristics("x86", "Linux", "Xen", host, 10.0, 3.0, 0.05, 0.001, 0);
        try { return new FogDevice(nodeName, characteristics, new AppModuleAllocationPolicy(hostList), new LinkedList<Storage>(), 10, upBw, downBw, 0, ratePerMips); }
        catch(Exception e) { e.printStackTrace(); return null; }
    }
}
