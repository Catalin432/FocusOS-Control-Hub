package focusos.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import focusos.model.ProcessInfo;

public class NetworkGuard {

    public static class NetInfo {
        public final ProcessInfo process;
        public final double totalKb;

        public NetInfo(ProcessInfo p, double totalKb) {
            this.process = p;
            this.totalKb = totalKb;
        }
    }

    public List<NetInfo> topNetworkProcesses(List<ProcessInfo> procs, int limit) {
        List<NetInfo> list = new ArrayList<>();
        for (ProcessInfo p : procs) {
            double total = p.netDownKb + p.netUpKb;
            if (total > 5) list.add(new NetInfo(p, total));
        }
        list.sort(Comparator.comparingDouble((NetInfo n) -> n.totalKb).reversed());
        if (list.size() > limit) return new ArrayList<>(list.subList(0, limit));
        return list;
    }

    public String adviceForProcess(ProcessInfo p) {
        double total = p.netDownKb + p.netUpKb;
        if (total < 40) return "Trafic normal";
        if (p.game) return "Gaming NetBoost recomandat";
        if (p.distracting) return "Limitare band„? / Focus";
        return "Aplicaˆ>ie de fundal cu trafic mare";
    }

    public String riskLabel(ProcessInfo p) {
        double total = p.netDownKb + p.netUpKb;
        double score = 0;
        if (p.suspicious) score += 2;
        if (total > 400) score += 2;
        else if (total > 200) score += 1;
        if ("Unknown".equals(p.protocol)) score += 1;
        if (p.connections > 10) score += 1;
        if (p.game) score += 0.5;
        if (p.distracting) score += 0.5;

        if (score >= 3) return "High";
        if (score >= 1.5) return "Med";
        return "Low";
    }

    public List<String> suspiciousConnections(List<ProcessInfo> procs) {
        List<String> alerts = new ArrayList<>();
        for (ProcessInfo p : procs) {
            double total = p.netDownKb + p.netUpKb;
            if (p.suspicious || (total > 280 && p.background) || ("Unknown".equals(p.protocol) && total > 140)) {
                String risk = riskLabel(p);
                alerts.add("\u26A0 " + p.name + " (PID " + p.pid + ") - " + String.format("%.1f KB/s", total)
                        + " | " + p.protocol + " | Risk " + risk);
            }
        }
        return alerts;
    }

    public Map<String, Double> protocolShare(List<ProcessInfo> procs) {
        Map<String, Double> totals = new HashMap<>();
        double sum = 0;
        for (ProcessInfo p : procs) {
            double t = p.netDownKb + p.netUpKb;
            sum += t;
            String proto = p.protocol == null ? "Unknown" : p.protocol;
            totals.put(proto, totals.getOrDefault(proto, 0.0) + t);
        }
        Map<String, Double> share = new HashMap<>();
        if (sum == 0) return share;
        for (Map.Entry<String, Double> e : totals.entrySet()) {
            share.put(e.getKey(), 100.0 * e.getValue() / sum);
        }
        return share;
    }

    public boolean hasGamingBoost(List<ProcessInfo> procs) {
        for (ProcessInfo p : procs) {
            if (p.game && (p.netDownKb + p.netUpKb) > 80) return true;
        }
        return false;
    }

    public List<String> autoThrottleTargets(List<ProcessInfo> procs) {
        List<String> r = new ArrayList<>();
        for (ProcessInfo p : procs) {
            double total = p.netDownKb + p.netUpKb;
            if (!p.game && !p.system && total > 300) {
                r.add(p.name + " (" + String.format("%.1f KB/s", total) + ")");
            }
        }
        return r;
    }
}
