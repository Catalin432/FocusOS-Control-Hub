package focusos.model;

import java.util.List;

public class SystemSnapshot {
    public final double cpuPercent;
    public final double ramUsedMb;
    public final double ramTotalMb;
    public final double temperatureC;
    public final double batteryPercent;
    public final FocusMode activeMode;
    public final FocusMode suggestedMode;
    public final double netDownTotalKb;
    public final double netUpTotalKb;
    public final int connections;
    public final double pingMs;
    public final double packetLoss;
    public final java.util.List<ProcessInfo> processes;

    public SystemSnapshot(
            double cpuPercent,
            double ramUsedMb,
            double ramTotalMb,
            double temperatureC,
            double batteryPercent,
            FocusMode activeMode,
            FocusMode suggestedMode,
            double netDownTotalKb,
            double netUpTotalKb,
            int connections,
            double pingMs,
            double packetLoss,
            List<ProcessInfo> processes) {
        this.cpuPercent = cpuPercent;
        this.ramUsedMb = ramUsedMb;
        this.ramTotalMb = ramTotalMb;
        this.temperatureC = temperatureC;
        this.batteryPercent = batteryPercent;
        this.activeMode = activeMode;
        this.suggestedMode = suggestedMode;
        this.netDownTotalKb = netDownTotalKb;
        this.netUpTotalKb = netUpTotalKb;
        this.connections = connections;
        this.pingMs = pingMs;
        this.packetLoss = packetLoss;
        this.processes = processes;
    }
}
