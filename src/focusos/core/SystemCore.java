package focusos.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import focusos.model.FocusMode;
import focusos.model.ProcessInfo;
import focusos.model.SystemSnapshot;

public class SystemCore {

    private static final SystemCore INSTANCE = new SystemCore();
    private final Random rnd = new Random();

    private FocusMode activeMode = FocusMode.PRODUCTIVITY;
    private FocusMode suggestedMode = FocusMode.PRODUCTIVITY;

    private double cpu = 25;
    private double ramUsed = 9000;
    private final double ramTotal = 16384;
    private double tempC = 48;
    private double battery = 88; // start aproape de real

    private SystemCore() {}

    public static SystemCore getInstance() {
        return INSTANCE;
    }

    public synchronized void setActiveMode(FocusMode mode) {
        if (mode == FocusMode.AUTO) return;
        this.activeMode = mode;
    }

    public synchronized FocusMode getActiveMode() {
        return activeMode;
    }

    public synchronized void enableAuto() {
        this.activeMode = FocusMode.AUTO;
    }

    public synchronized SystemSnapshot sample() {
        List<ProcessInfo> processes = simulateProcesses();
        FocusMode modeToApply = activeMode == FocusMode.AUTO ? decideSuggestedMode(processes) : activeMode;

        adjustByMode(processes, modeToApply);
        updateCpu(processes);
        updateRam(processes);
        updateTemp(modeToApply);
        updateBattery(modeToApply);

        suggestedMode = decideSuggestedMode(processes);

        double totalDown = 0;
        double totalUp = 0;
        int connections = 0;
        for (ProcessInfo p : processes) {
            totalDown += p.netDownKb;
            totalUp += p.netUpKb;
            connections += p.connections;
        }
        double ping = 18 + rnd.nextDouble() * 12 + cpu * 0.12;
        if (modeToApply == FocusMode.GAMING) ping -= 3;
        if (ping < 10) ping = 10;
        double packetLoss = Math.max(0, Math.min(3, 0.1 + rnd.nextGaussian() * 0.12 + (totalUp + totalDown) / 3000.0));

        return new SystemSnapshot(
                cpu,
                ramUsed,
                ramTotal,
                tempC,
                battery,
                activeMode,
                suggestedMode,
                totalDown,
                totalUp,
                connections,
                ping,
                packetLoss,
                processes);
    }

    private List<ProcessInfo> simulateProcesses() {
        List<ProcessInfo> list = new ArrayList<>();
        int count = 24 + rnd.nextInt(8);
        for (int i = 0; i < count; i++) {
            long pid = 1000 + i;
            String name;
            if (i == 0) name = "System";
            else if (i == 1) name = "explorer.exe";
            else if (i == 2) name = "chrome.exe";
            else if (i == 3) name = "Discord.exe";
            else if (i == 4) name = "Game.exe";
            else name = "proc-" + i;

            ProcessInfo p = new ProcessInfo(pid, name);
            p.system = name.equals("System") || name.equals("explorer.exe");
            p.game = name.toLowerCase().contains("game");
            p.distracting = name.toLowerCase().contains("chrome")
                    || name.toLowerCase().contains("discord")
                    || name.toLowerCase().contains("steam")
                    || p.game;
            p.background = i > 10 && !p.game;
            p.user = p.system ? "SYSTEM" : "User";
            p.type = p.game ? "Game" : (p.system ? "System" : (p.background ? "Service" : "App"));
            p.path = "C:\\\\Programs\\\\" + p.name;
            p.startTime = "10:" + String.format("%02d", 10 + rnd.nextInt(40));
            p.threadStates.clear();
            int threads = 3 + rnd.nextInt(6);
            String[] states = { "RUNNABLE", "WAITING", "BLOCKED", "SLEEPING" };
            for (int t = 0; t < threads; t++) {
                String state = states[rnd.nextInt(states.length)];
                p.threadStates.add("TID " + (3000 + pid + t) + " - " + state);
            }

            p.cpuPercent = 0.5 + rnd.nextDouble() * 15;
            if (p.game) p.cpuPercent += 18 + rnd.nextDouble() * 22;
            if (p.distracting && !p.game) p.cpuPercent += rnd.nextDouble() * 10;

            p.ramMb = 80 + rnd.nextInt(700);
            if (p.game) p.ramMb += 900 + rnd.nextInt(400);
            if (p.distracting && !p.game) p.ramMb += 200 + rnd.nextInt(200);

            p.threadCount = 4 + rnd.nextInt(60);
            if (p.game) p.threadCount += 60;

            p.netDownKb = rnd.nextDouble() * 80;
            p.netUpKb = rnd.nextDouble() * 40;
            if (p.game || name.toLowerCase().contains("chrome") || name.toLowerCase().contains("discord")) {
                p.netDownKb += 150 * rnd.nextDouble();
                p.netUpKb += 90 * rnd.nextDouble();
            }

            p.connections = 1 + rnd.nextInt(8);
            if (p.game) p.connections += 5;
            if (p.system) p.connections += 2;

            if (p.game) {
                p.protocol = "UDP";
                p.trafficType = "Gaming";
            } else if (name.toLowerCase().contains("chrome") || name.toLowerCase().contains("discord")) {
                p.protocol = rnd.nextBoolean() ? "HTTPS" : "HTTP";
                p.trafficType = "App";
            } else if (p.system) {
                p.protocol = "System";
                p.trafficType = "Service";
            } else {
                p.protocol = rnd.nextBoolean() ? "HTTP" : "Unknown";
                p.trafficType = p.background ? "Background" : "App";
            }

            double totalNet = p.netDownKb + p.netUpKb;
            boolean weirdName = name.startsWith("proc-") && name.length() < 8;
            if ((p.background && totalNet > 250) || (p.protocol.equals("Unknown") && totalNet > 120) || weirdName) {
                p.suspicious = true;
                p.suspiciousReason = weirdName ? "Nume necunoscut + trafic" : "Trafic mare in fundal";
            }

            list.add(p);
        }
        return list;
    }

    private void adjustByMode(List<ProcessInfo> procs, FocusMode mode) {
        for (ProcessInfo p : procs) {
            if (mode == FocusMode.PRODUCTIVITY && p.distracting && !p.system) {
                p.cpuPercent *= 0.55;
            }
            if (mode == FocusMode.GAMING && !p.game && !p.system) {
                p.cpuPercent *= 0.6;
            }
            if (mode == FocusMode.BATTERY && !p.system) {
                p.cpuPercent *= 0.6;
                p.ramMb *= 0.9;
            }
        }
    }

    private void updateCpu(List<ProcessInfo> procs) {
        double sum = 0;
        for (ProcessInfo p : procs) sum += p.cpuPercent;
        double avg = sum / Math.max(1, procs.size());
        cpu = cpu * 0.6 + avg * 0.8;
        cpu = Math.max(5, Math.min(95, cpu));
    }

    private void updateRam(List<ProcessInfo> procs) {
        double used = 3000;
        for (ProcessInfo p : procs) used += p.ramMb;
        if (used > ramTotal) used = ramTotal - 200 + rnd.nextInt(150);
        ramUsed = used;
    }

    private void updateTemp(FocusMode mode) {
        double target = 42 + cpu * 0.55;
        if (mode == FocusMode.GAMING) target += 4;
        tempC = tempC * 0.7 + target * 0.3 + rnd.nextGaussian() * 1.0;
        if (tempC < 38) tempC = 38;
        if (tempC > 92) tempC = 92;
    }

    private void updateBattery(FocusMode mode) {
        // simulare soft: nu vrem să cadă la 0 în câteva minute
        double drain = 0.005 * cpu + 0.0003 * (ramUsed / 1024.0);
        if (mode == FocusMode.GAMING) drain *= 1.4;
        else if (mode == FocusMode.BATTERY) drain *= 0.6;

        battery -= drain;
        if (battery < 18) battery = 18; // să nu arate 0% în demo
        if (battery > 100) battery = 100;
    }

    private FocusMode decideSuggestedMode(List<ProcessInfo> procs) {
        double ramPercent = 100.0 * ramUsed / ramTotal;
        boolean gameRunning = false;
        double netHeavy = 0;

        for (ProcessInfo p : procs) {
            if (p.game && p.cpuPercent > 10) gameRunning = true;
            netHeavy += p.netDownKb + p.netUpKb;
        }

        if (battery < 30 || (cpu > 70 && tempC > 80)) {
            return FocusMode.BATTERY;
        }
        if (gameRunning && cpu > 45) {
            return FocusMode.GAMING;
        }
        if (ramPercent > 85 || netHeavy > 1200) {
            return FocusMode.PRODUCTIVITY;
        }
        return activeMode;
    }
}
