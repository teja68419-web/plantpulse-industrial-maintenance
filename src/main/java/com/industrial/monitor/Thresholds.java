package com.industrial.monitor;

import java.util.ArrayList;
import java.util.List;

public final class Thresholds {
    private Thresholds() {}
    public enum Metric { TEMPERATURE, VOLTAGE, VIBRATION }
    public record Breach(Metric metric, Severity severity, double value, String message) {}
    public static List<Breach> evaluate(Reading r) {
        List<Breach> breaches=new ArrayList<>();
        add(breaches, Metric.TEMPERATURE, r.temperature, r.temperature >= 85 ? Severity.CRITICAL : r.temperature >= 70 ? Severity.WARNING : Severity.NORMAL, "High temperature");
        double deviation=Math.abs(r.voltage-r.machine.nominalVoltage)/r.machine.nominalVoltage;
        add(breaches, Metric.VOLTAGE, r.voltage, deviation >= .15 ? Severity.CRITICAL : deviation >= .10 ? Severity.WARNING : Severity.NORMAL, "Voltage outside nominal range");
        add(breaches, Metric.VIBRATION, r.vibration, r.vibration >= 7 ? Severity.CRITICAL : r.vibration >= 4.5 ? Severity.WARNING : Severity.NORMAL, "Excessive vibration");
        return breaches;
    }
    private static void add(List<Breach> list, Metric metric, double value, Severity severity, String message) {
        if(severity != Severity.NORMAL) list.add(new Breach(metric,severity,value,message));
    }
}
