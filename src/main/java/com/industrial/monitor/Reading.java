package com.industrial.monitor;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="sensor_readings", indexes=@Index(name="idx_reading_machine_time", columnList="machine,recorded_at"))
public class Reading {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Long id;
    @Enumerated(EnumType.STRING) @Column(nullable=false)
    public Machine machine;
    @Column(name="recorded_at", nullable=false)
    public Instant recordedAt;
    public double temperature, voltage, vibration;
    @Enumerated(EnumType.STRING) @Column(nullable=false)
    public Severity status;
    protected Reading() {}
    Reading(Machine machine, Instant recordedAt, double temperature, double voltage, double vibration) {
        this.machine=machine; this.recordedAt=recordedAt; this.temperature=temperature;
        this.voltage=voltage; this.vibration=vibration;
        this.status=Thresholds.evaluate(this).stream().map(Thresholds.Breach::severity)
            .max(java.util.Comparator.naturalOrder()).orElse(Severity.NORMAL);
    }
}
