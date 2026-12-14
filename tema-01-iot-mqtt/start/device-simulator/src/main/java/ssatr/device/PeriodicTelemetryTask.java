package ssatr.device;

import java.util.Locale;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class PeriodicTelemetryTask implements Runnable {
    private final String deviceId;
    private final TemperatureSensor sensor;
    private final MqttConnection mqtt;
    private final BlockingQueue<AlarmEvent> alarmEvents;
    private volatile long periodMs = 2000;
    private volatile double threshold = 28.0;

    public PeriodicTelemetryTask(String deviceId, TemperatureSensor sensor,
            MqttConnection mqtt, BlockingQueue<AlarmEvent> alarmEvents) {
        this.deviceId = deviceId;
        this.sensor = sensor;
        this.mqtt = mqtt;
        this.alarmEvents = alarmEvents;
    }

    // TODO 1: grilă de eliberări pe ceasul monoton, fără derivă.
    @Override public void run() {
        long release = System.nanoTime();
        long job = 0;
        try {
            while (!Thread.currentThread().isInterrupted()) {
                long remaining;
                while ((remaining = release - System.nanoTime()) > 0) {
                    TimeUnit.NANOSECONDS.sleep(remaining);
                }
                long start = System.nanoTime();
                double temperature = sensor.read();
                double limit = threshold;
                long timestamp = System.currentTimeMillis();
                String payload = String.format(Locale.ROOT, "%s;%d;%.2f", deviceId, timestamp, temperature);
                mqtt.publish(Config.telemetryTopic(deviceId), payload);
                if (temperature > limit) {
                    alarmEvents.offer(new AlarmEvent(temperature, limit, System.nanoTime()));
                }
                long period = periodMs;
                System.out.printf(Locale.ROOT, "[periodic] job=%d T=%d ms L=%.3f ms | %s%n",
                        ++job, period, (start - release) / 1e6, payload);
                release += TimeUnit.MILLISECONDS.toNanos(period);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    public void setPeriodMs(long value) {
        if (value <= 0 || value > Long.MAX_VALUE / 1_000_000L)
            throw new IllegalArgumentException("interval pozitiv, reprezentabil în nanosecunde");
        periodMs = value;
    }
    public void setThreshold(double value) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException("prag finit necesar");
        threshold = value;
    }
    public long getPeriodMs() { return periodMs; }
    public double getThreshold() { return threshold; }
}
