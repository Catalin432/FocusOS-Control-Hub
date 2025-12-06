package focusos.core;

public class BatteryEstimator {

    public double estimateHoursLeft(double batteryPercent, double cpuPercent, double ramUsedMb, double tempC) {
        double baseHours = 5.5; // laptop mediu
        double cpuPenalty = cpuPercent / 55.0;
        double ramPenalty = (ramUsedMb / 1024.0) / 10.0;
        double tempPenalty = Math.max(0, (tempC - 70) / 55.0);

        double totalPenalty = cpuPenalty + ramPenalty + tempPenalty;
        double hoursAtCurrentLoad = Math.max(1.0, baseHours - totalPenalty);
        return hoursAtCurrentLoad * (batteryPercent / 100.0);
    }
}
