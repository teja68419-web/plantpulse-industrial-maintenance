package com.industrial.monitor;

import java.util.List;

/** Explainable heuristic. No trained ML model or real failure probabilities. */
public final class RiskModel {
    private RiskModel() {}
    public record Sample(double temperature, double voltage, double vibration) {}
    public record Result(Integer score, String level, String driver, int samples, String engine) {}
    public static Result assess(double nominal, List<Sample> data) {
        int n = data.size();
        if (n < 10) return new Result(null, "INSUFFICIENT", "Collect at least 10 readings", n, "Java");
        String[] names = {"Temperature", "Voltage deviation", "Vibration"};
        double max = -1; int driver = 0;
        int half = Math.min(5, n / 2);
        for (int m = 0; m < 3; m++) {
            double first = 0, last = 0, mean = 0; int warnings = 0;
            for (int i = 0; i < n; i++) {
                Sample s = data.get(i);
                double ratio = switch(m) {
                    case 0 -> s.temperature() / 70.0;
                    case 1 -> Math.abs(s.voltage() - nominal) / (nominal * .10);
                    default -> s.vibration() / 4.5;
                };
                mean += ratio;
                if (ratio >= 1) warnings++;
                if (i < half) first += ratio;
                if (i >= n - half) last += ratio;
            }
            double recent = last / half;
            double trend = Math.max(0, recent - first / half);
            double score = 30 * mean / n + 30 * recent + 25 * trend + 15.0 * warnings / n;
            if (score > max) { max = score; driver = m; }
        }
        int score = (int)Math.round(Math.min(100, Math.max(0, max)));
        return new Result(score, score >= 75 ? "HIGH" : score >= 50 ? "MEDIUM" : "LOW", names[driver], n, "Java");
    }
}
