package com.industrial.monitor;
import jakarta.persistence.*;

@Entity
@Table(name="equipment_assets")
public class EquipmentAsset {
    @Id @Enumerated(EnumType.STRING) public Machine machine;
    @Column(nullable=false, unique=true) public String code;
    @Column(nullable=false) public String name;
    @Column(nullable=false) public String location;
    @Column(nullable=false) public double nominalVoltage;
    protected EquipmentAsset() {}
    EquipmentAsset(Machine m) {machine=m;code=m.code;name=m.name;location=m.location;nominalVoltage=m.nominalVoltage;}
}
