package com.industrial.monitor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import java.time.Instant;
import java.util.*;
public interface AlertRepository extends JpaRepository<Alert,Long> {
    List<Alert> findByMachineAndResolvedAtIsNull(Machine machine);
    List<Alert> findByResolvedAtIsNullOrderByOpenedAtDescIdDesc();
    List<Alert> findAllByOrderByOpenedAtDescIdDesc(Pageable page);
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("delete from Alert e where e.resolvedAt < :cutoff")
    int deleteByResolvedAtBefore(@org.springframework.data.repository.query.Param("cutoff") Instant cutoff);
}
