package ssatr.service;

import java.util.Locale;
import java.util.concurrent.BlockingQueue;

public class MessageProcessor implements Runnable {
    private final String kind;
    private final BlockingQueue<String> inbox;
    private final CsvStorage storage;
    private final Dashboard dashboard;

    public MessageProcessor(String kind, BlockingQueue<String> inbox, CsvStorage storage, Dashboard dashboard) {
        this.kind = kind;
        this.inbox = inbox;
        this.storage = storage;
        this.dashboard = dashboard;
    }

    // TODO 4: păstrăm mesajul brut chiar dacă interpretarea lui eșuează.
    @Override public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                String message = inbox.take();
                storage.append(kind, message);
                try {
                    apply(message);
                } catch (IllegalArgumentException ex) {
                    System.out.println("[" + kind + "] Mesaj invalid: " + ex.getMessage());
                }
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private void apply(String message) {
        String[] fields = message.split(";", kind.equals("status") ? 3 : -1);
        int expected = kind.equals("alarm") ? 4 : 3;
        if (fields.length != expected || fields[0].isBlank())
            throw new IllegalArgumentException("format incorect");
        String id = fields[0];
        long time = Long.parseLong(fields[1]);
        if (time < 0) throw new IllegalArgumentException("timestamp negativ");
        switch (kind) {
            case "telemetry" -> dashboard.telemetry(id, time, finite(fields[2]));
            case "alarm" -> {
                double temperature = finite(fields[2]);
                double threshold = finite(fields[3]);
                dashboard.alarm(id, time);
                System.out.printf(Locale.ROOT, "[ALARM] %s: %.2f C / prag %.2f C%n", id, temperature, threshold);
            }
            case "status" -> {
                if (fields[2].isBlank()) throw new IllegalArgumentException("status gol");
                dashboard.status(id, time, fields[2]);
                System.out.println("[STATUS] " + id + " | " + fields[2]);
            }
            default -> throw new IllegalArgumentException("tip necunoscut");
        }
    }
    private static double finite(String text) {
        double value = Double.parseDouble(text);
        if (!Double.isFinite(value)) throw new IllegalArgumentException("valoare nefinita");
        return value;
    }
}
