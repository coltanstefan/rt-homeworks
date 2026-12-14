package ssatr.device;

import java.util.Locale;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class SporadicAlarmTask implements Runnable {
    static final long MIN_INTERARRIVAL_MS = 5000;
    private final String deviceId;
    private final MqttConnection mqtt;
    private final BlockingQueue<AlarmEvent> alarmEvents;

    public SporadicAlarmTask(String deviceId, MqttConnection mqtt, BlockingQueue<AlarmEvent> alarmEvents) {
        this.deviceId = deviceId;
        this.mqtt = mqtt;
        this.alarmEvents = alarmEvents;
    }

    // TODO 2: acceptăm evenimente numai la minimum 5 s între sosirile acceptate.
    @Override public void run() {
        Long previousArrival = null;
        Long previousRelease = null;
        long minimum = TimeUnit.MILLISECONDS.toNanos(MIN_INTERARRIVAL_MS);
        try {
            while (!Thread.currentThread().isInterrupted()) {
                AlarmEvent event = alarmEvents.take();
                long release = System.nanoTime();
                // Verificăm și eliberările reale, dacă s-au acumulat evenimente în coadă.
                if (previousArrival != null && (event.arrivalNanos() - previousArrival < minimum
                        || release - previousRelease < minimum)) {
                    System.out.printf(Locale.ROOT, "[sporadic] RESPINS %.2f C: interval minim %d ms%n",
                            event.temperature(), MIN_INTERARRIVAL_MS);
                    continue;
                }
                previousArrival = event.arrivalNanos();
                previousRelease = release;
                String payload = String.format(Locale.ROOT, "%s;%d;%.2f;%.2f", deviceId,
                        System.currentTimeMillis(), event.temperature(), event.threshold());
                mqtt.publish(Config.alarmTopic(deviceId), payload);
                System.out.println("[sporadic] ALARMA " + payload);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
