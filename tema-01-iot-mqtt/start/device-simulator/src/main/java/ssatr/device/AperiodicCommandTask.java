package ssatr.device;

import java.util.Locale;
import java.util.concurrent.BlockingQueue;

public class AperiodicCommandTask implements Runnable {
    private final String deviceId;
    private final TemperatureSensor sensor;
    private final MqttConnection mqtt;
    private final BlockingQueue<String> commands;
    private final PeriodicTelemetryTask periodic;

    public AperiodicCommandTask(String deviceId, TemperatureSensor sensor, MqttConnection mqtt,
            BlockingQueue<String> commands, PeriodicTelemetryTask periodic) {
        this.deviceId = deviceId;
        this.sensor = sensor;
        this.mqtt = mqtt;
        this.commands = commands;
        this.periodic = periodic;
    }

    // TODO 3: fiecare comandă este un job; erorile nu termină firul.
    @Override public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                String command = commands.take();
                String answer;
                try {
                    answer = execute(command);
                } catch (NumberFormatException ex) {
                    answer = "ERROR parametru numeric invalid";
                } catch (IllegalArgumentException ex) {
                    answer = "ERROR " + ex.getMessage();
                }
                mqtt.publish(Config.statusTopic(deviceId), deviceId + ";" + System.currentTimeMillis() + ";" + answer);
                System.out.println("[aperiodic] " + answer);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private String execute(String command) {
        String[] parts = command.strip().split("\\s+");
        return switch (parts[0].toUpperCase(Locale.ROOT)) {
            case "SET_INTERVAL" -> {
                requireCount(parts, 2);
                long value = Long.parseLong(parts[1]);
                periodic.setPeriodMs(value);
                yield "OK SET_INTERVAL " + value;
            }
            case "SET_THRESHOLD" -> {
                requireCount(parts, 2);
                double value = Double.parseDouble(parts[1]);
                periodic.setThreshold(value);
                yield "OK SET_THRESHOLD " + Double.toString(value);
            }
            case "RESET" -> {
                requireCount(parts, 1);
                sensor.reset();
                yield "OK RESET";
            }
            case "STATUS" -> {
                requireCount(parts, 1);
                yield "OK STATUS interval=" + periodic.getPeriodMs() + " threshold=" + periodic.getThreshold();
            }
            default -> throw new IllegalArgumentException("comanda necunoscuta");
        };
    }
    private static void requireCount(String[] parts, int expected) {
        if (parts.length != expected) throw new IllegalArgumentException("numar incorect de argumente");
    }
}
