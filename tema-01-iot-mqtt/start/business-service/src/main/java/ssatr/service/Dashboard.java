package ssatr.service;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class Dashboard {
    // TODO 5: un monitor comun protejează toate actualizările și citirea tabelului.
    private static class State {
        Double temperature;
        long telemetryTime = -1;
        long lastMessage;
        long statusTime = -1;
        long alarmCount;
        String status = "-";
    }
    private final Map<String, State> states = new HashMap<>();

    private State touch(String id, long timestamp) {
        State state = states.computeIfAbsent(id, key -> new State());
        state.lastMessage = Math.max(state.lastMessage, timestamp);
        return state;
    }
    public synchronized void telemetry(String id, long timestamp, double value) {
        State state = touch(id, timestamp);
        if (timestamp >= state.telemetryTime) {
            state.temperature = value;
            state.telemetryTime = timestamp;
        }
    }
    public synchronized void alarm(String id, long timestamp) {
        touch(id, timestamp).alarmCount++;
    }
    public synchronized void status(String id, long timestamp, String value) {
        State state = touch(id, timestamp);
        if (timestamp >= state.statusTime) {
            state.status = value;
            state.statusTime = timestamp;
        }
    }
    public synchronized void print() {
        if (states.isEmpty()) {
            System.out.println("Niciun dispozitiv inregistrat.");
            return;
        }
        long now = System.currentTimeMillis();
        StringBuilder table = new StringBuilder();
        table.append(String.format("%-18s %10s %14s %8s  %s%n", "DEVICE", "TEMP (C)", "VECHIME (s)", "ALARME", "STATUS"));
        for (String id : states.keySet().stream().sorted().toList()) {
            State state = states.get(id);
            String temp = state.temperature == null ? "-" : String.format(Locale.ROOT, "%.2f", state.temperature);
            table.append(String.format(Locale.ROOT, "%-18s %10s %14d %8d  %s%n", id, temp,
                    Math.max(0, now - state.lastMessage) / 1000, state.alarmCount, state.status));
        }
        System.out.print(table);
    }
}
