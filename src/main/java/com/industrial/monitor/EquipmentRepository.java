package com.industrial.monitor;
import org.springframework.data.jpa.repository.JpaRepository;
public interface EquipmentRepository extends JpaRepository<EquipmentAsset,Machine> {}
