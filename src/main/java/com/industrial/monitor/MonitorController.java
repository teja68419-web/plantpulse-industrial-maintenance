package com.industrial.monitor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class MonitorController {
    private final MonitorService service;
    private final RiskService risk;
    public MonitorController(MonitorService service,RiskService risk){this.service=service;this.risk=risk;}
    @GetMapping("/equipment/{code}/risk") public RiskModel.Result risk(@PathVariable String code){return risk.assess(code);}
    @PostMapping("/equipment/{code}/readings") public Reading ingest(@PathVariable String code,@RequestBody MonitorService.SensorInput input){return service.ingest(code,input);}
    @GetMapping("/dashboard") public MonitorService.Dashboard dashboard(){return service.dashboard();}
    @GetMapping("/equipment/{code}/history") public List<Reading> history(@PathVariable String code,@RequestParam(defaultValue="60") int limit){return service.history(code,limit);}
    @GetMapping("/alerts") public List<Alert> alerts(@RequestParam(defaultValue="100") int limit){return service.alertHistory(limit);}
    @PostMapping("/alerts/{id}/acknowledge") public Alert acknowledge(@PathVariable long id){return service.acknowledge(id);}
    @PostMapping("/simulation") public MonitorService.Simulation simulation(@RequestParam boolean running){return service.setRunning(running);}
    @PostMapping("/equipment/{code}/fault") public Reading fault(@PathVariable String code,@RequestParam Thresholds.Metric metric){return service.inject(code,metric);}
}
