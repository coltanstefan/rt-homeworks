package ssatr.service;

import java.util.Scanner;

public class CommandConsole implements Runnable {
    private final MqttConnection mqtt;
    private final Dashboard dashboard;

    public CommandConsole(MqttConnection mqtt, Dashboard dashboard) {
        this.mqtt = mqtt;
        this.dashboard = dashboard;
    }
    @Override public void run() {
        help();
        Scanner input = new Scanner(System.in);
        while (input.hasNextLine()) {
            String line = input.nextLine().strip();
            switch (line) {
                case "" -> { }
                case "show" -> dashboard.print();
                case "help" -> help();
                case "exit" -> { return; }
                default -> sendCommand(line);
            }
        }
    }
    // TODO 6: separăm doar primul câmp; device-ul validează comanda propriu-zisă.
    private void sendCommand(String line) {
        String[] parts = line.split("\\s+", 2);
        if (parts.length != 2 || !parts[0].matches("[A-Za-z0-9_-]+") || parts[1].isBlank()) {
            System.out.println("Format: <deviceId> <COMANDA> [parametru]");
            return;
        }
        mqtt.publish(Config.commandTopic(parts[0]), parts[1]);
        System.out.println("Comanda catre " + parts[0] + ": " + parts[1]);
    }
    private void help() {
        System.out.println("show | help | exit | <deviceId> SET_INTERVAL <ms> | <deviceId> SET_THRESHOLD <valoare>");
        System.out.println("<deviceId> RESET | <deviceId> STATUS");
    }
}
