package com.industrial.monitor;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class Simulator {
    private final MonitorService service;
    public Simulator(MonitorService service){this.service=service;}
    @EventListener(ApplicationReadyEvent.class)
    public void seed(){service.seed();}
    @Scheduled(fixedDelayString="${monitor.simulation.interval-ms:5000}",initialDelayString="${monitor.simulation.interval-ms:5000}")
    public void tick(){service.tick();}
    @Scheduled(fixedDelay=3600000,initialDelay=3600000)
    public void prune(){service.prune();}
}
