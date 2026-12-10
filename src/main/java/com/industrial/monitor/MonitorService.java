package com.industrial.monitor;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MonitorService {
    private final ReadingRepository readings;
    private final AlertRepository alerts;
    private final EquipmentRepository assets;
    private final TransactionTemplate writes;
    private final Map<Machine, Fault> faults=new EnumMap<>(Machine.class);
    private boolean running;
    private boolean initialized;
    private record Fault(Thresholds.Metric metric, int remaining) {}
    public record Equipment(String code,String name,String location,double nominalVoltage,Reading latest) {}
    public record Dashboard(Instant serverTime,boolean simulationRunning,List<Equipment> equipment,List<Alert> activeAlerts) {}
    public record Simulation(boolean running) {}
    public MonitorService(ReadingRepository readings, AlertRepository alerts, EquipmentRepository assets, PlatformTransactionManager transactionManager, @Value("${monitor.simulation.enabled:true}") boolean running) {
        this.readings=readings; this.alerts=alerts; this.assets=assets; this.writes=new TransactionTemplate(transactionManager); this.running=running;
    }
    public synchronized void seed() {
        writes.executeWithoutResult(status -> {
            Instant now=Instant.now();
            for(Machine m:Machine.values()) {
                if(!assets.existsById(m)) assets.save(new EquipmentAsset(m));
                if(readings.findFirstByMachineOrderByRecordedAtDescIdDesc(m).isPresent()) continue;
                for(int i=59;i>=0;i--) readings.save(generate(m,now.minusSeconds(i*5L),null));
            }
        });
        initialized=true;
    }
    public synchronized void tick() {
        if(!initialized || !running) return;
        writes.executeWithoutResult(status -> {
            Instant now=Instant.now();
            for(Machine m:Machine.values()) {
                Fault fault=faults.get(m);
                // Occasional automatic fault lasting four samples (~20 seconds).
                if(fault==null && ThreadLocalRandom.current().nextDouble()<.012) {
                    Thresholds.Metric[] metrics=Thresholds.Metric.values();
                    fault=new Fault(metrics[ThreadLocalRandom.current().nextInt(metrics.length)],4);
                }
                persist(generate(m,now,fault==null?null:fault.metric()));
                if(fault!=null && fault.remaining()>1) faults.put(m,new Fault(fault.metric(),fault.remaining()-1));
                else faults.remove(m);
            }
        });
    }
    private static double round(double x) {return Math.round(x*10)/10.0;}
    private Reading generate(Machine m,Instant time,Thresholds.Metric fault) {
        ThreadLocalRandom random=ThreadLocalRandom.current();
        double wave=Math.sin(time.getEpochSecond()/40.0+m.ordinal());
        double t=48+m.ordinal()*3+wave*3+random.nextDouble(-2,2);
        double v=m.nominalVoltage*(1+random.nextDouble(-.035,.035));
        double b=1.6+m.ordinal()*.25+random.nextDouble(-.4,.4);
        if(fault==Thresholds.Metric.TEMPERATURE) t=random.nextDouble(87,96);
        if(fault==Thresholds.Metric.VOLTAGE) v=m.nominalVoltage*random.nextDouble(.75,.81);
        if(fault==Thresholds.Metric.VIBRATION) b=random.nextDouble(7.5,9.5);
        return new Reading(m,time,round(t),round(v),round(b));
    }
    private Reading persist(Reading r) {
        readings.save(r);
        Map<Thresholds.Metric,Thresholds.Breach> current=new EnumMap<>(Thresholds.Metric.class);
        Thresholds.evaluate(r).forEach(b -> current.put(b.metric(),b));
        for(Alert a:alerts.findByMachineAndResolvedAtIsNull(r.machine)) {
            Thresholds.Breach b=current.remove(a.metric);
            if(b==null) {a.resolvedAt=r.recordedAt; a.updatedAt=r.recordedAt;}
            else a.update(b,r.recordedAt);
            alerts.save(a);
        }
        current.values().forEach(b -> alerts.save(new Alert(r.machine,b,r.recordedAt)));
        return r;
    }
    public synchronized Reading inject(String code,Thresholds.Metric metric) {
        return writes.execute(status -> {
            Machine m=Machine.fromCode(code);
            if(metric==null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Metric is required");
            if(!running) throw new ResponseStatusException(HttpStatus.CONFLICT,"Resume simulation first");
            faults.put(m,new Fault(metric,5));
            return persist(generate(m,Instant.now(),metric));
        });
    }
    public record SensorInput(Double temperature, Double voltage, Double vibration) {}
    public synchronized Reading ingest(String code, SensorInput input) {
        return writes.execute(status -> {
            Machine m=Machine.fromCode(code);
            if(running) throw new ResponseStatusException(HttpStatus.CONFLICT,"Pause simulation before manual ingestion");
            if(input==null || !valid(input.temperature(),-40,200) || !valid(input.voltage(),0,1000) || !valid(input.vibration(),0,100))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Sensor values out of demo range or missing");
            return persist(new Reading(m,Instant.now(),input.temperature(),input.voltage(),input.vibration()));
        });
    }
    private static boolean valid(Double x,double min,double max) {return x!=null && Double.isFinite(x) && x>=min && x<=max;}
    @Transactional(readOnly=true)
    public synchronized Dashboard dashboard() {
        List<Equipment> equipment=assets.findAll().stream().sorted(Comparator.comparingInt(a -> a.machine.ordinal())).map(a -> new Equipment(a.code,a.name,a.location,a.nominalVoltage,
            readings.findFirstByMachineOrderByRecordedAtDescIdDesc(a.machine).orElse(null))).toList();
        return new Dashboard(Instant.now(),running,equipment,alerts.findByResolvedAtIsNullOrderByOpenedAtDescIdDesc());
    }
    @Transactional(readOnly=true)
    public List<Reading> history(String code,int limit) {
        List<Reading> result=new ArrayList<>(readings.findByMachineOrderByRecordedAtDescIdDesc(Machine.fromCode(code),PageRequest.of(0,Math.max(1,Math.min(limit,720)))));
        Collections.reverse(result); return result;
    }
    @Transactional(readOnly=true)
    public List<Alert> alertHistory(int limit) {return alerts.findAllByOrderByOpenedAtDescIdDesc(PageRequest.of(0,Math.max(1,Math.min(limit,500))));}
    public synchronized Alert acknowledge(long id) {
        return writes.execute(status -> {
            Alert a=alerts.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Unknown alert"));
            if(a.resolvedAt!=null) throw new ResponseStatusException(HttpStatus.CONFLICT,"Alert already resolved");
            if(a.acknowledgedAt==null) a.acknowledgedAt=Instant.now();
            return alerts.save(a);
        });
    }
    public synchronized Simulation setRunning(boolean value) {running=value;if(!running) faults.clear();return new Simulation(running);}
    public synchronized void prune() {
        writes.executeWithoutResult(status -> {
            Instant cutoff=Instant.now().minus(7,ChronoUnit.DAYS);
            readings.deleteByRecordedAtBefore(cutoff); alerts.deleteByResolvedAtBefore(cutoff);
        });
    }
}
