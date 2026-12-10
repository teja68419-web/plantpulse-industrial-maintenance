package com.industrial.monitor;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="equipment_alerts", indexes=@Index(name="idx_alert_machine_resolved",columnList="machine,resolved_at"))
public class Alert {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Long id;
    @Enumerated(EnumType.STRING) @Column(nullable=false)
    public Machine machine;
    @Enumerated(EnumType.STRING) @Column(nullable=false)
    public Thresholds.Metric metric;
    @Enumerated(EnumType.STRING) @Column(nullable=false)
    public Severity severity;
    public String message;
    public double lastValue;
    @Column(nullable=false) public Instant openedAt;
    @Column(nullable=false) public Instant updatedAt;
    public Instant acknowledgedAt;
    @Column(name="resolved_at") public Instant resolvedAt;
    protected Alert() {}
    Alert(Machine machine, Thresholds.Breach breach, Instant now) {
        this.machine=machine; this.metric=breach.metric(); this.openedAt=now; update(breach,now);
    }
    void update(Thresholds.Breach breach, Instant now) {
        if(severity != null && breach.severity().compareTo(severity)>0) acknowledgedAt=null;
        severity=breach.severity(); message=breach.message(); lastValue=breach.value(); updatedAt=now;
    }
}
