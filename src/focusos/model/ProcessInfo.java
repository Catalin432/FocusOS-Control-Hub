package focusos.model;

public class ProcessInfo {
    public long pid;
    public String name;
    public double cpuPercent;
    public long ramMb;
    public int threadCount;
    public double netDownKb;
    public double netUpKb;
    public boolean distracting;
    public boolean game;
    public boolean system;
    public boolean background;
    public boolean suspicious;
    public String suspiciousReason = "";
    public String protocol = "HTTP";
    public int connections = 1;
    public String trafficType = "HTTP";
    public boolean throttled;
    public boolean blocked;
    public String user = "User";
    public String path = "";
    public String startTime = "";
    public String type = "App";
    public java.util.List<String> threadStates = new java.util.ArrayList<>();

    public ProcessInfo(long pid, String name) {
        this.pid = pid;
        this.name = name;
    }
}
