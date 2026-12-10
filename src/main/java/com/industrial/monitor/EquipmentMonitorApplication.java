package com.industrial.monitor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class EquipmentMonitorApplication {
    public static void main(String[] args) {
        SpringApplication.run(EquipmentMonitorApplication.class, args);
    }
}
