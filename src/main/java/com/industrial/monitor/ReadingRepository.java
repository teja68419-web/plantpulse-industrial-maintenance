package com.industrial.monitor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import java.time.Instant;
import java.util.*;
public interface ReadingRepository extends JpaRepository<Reading,Long> {
    Optional<Reading> findFirstByMachineOrderByRecordedAtDescIdDesc(Machine machine);
    List<Reading> findByMachineOrderByRecordedAtDescIdDesc(Machine machine, Pageable page);
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("delete from Reading e where e.recordedAt < :cutoff")
    int deleteByRecordedAtBefore(@org.springframework.data.repository.query.Param("cutoff") Instant cutoff);
}
