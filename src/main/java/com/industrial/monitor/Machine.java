package com.industrial.monitor;

import java.util.Arrays;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public enum Machine {
    MOTOR_01("MTR-01", "Drive motor", "Assembly line A", 400),
    PUMP_02("PMP-02", "Cooling pump", "Utility station", 230),
    COMPRESSOR_03("CMP-03", "Air compressor", "Pneumatic system", 400),
    CONVEYOR_04("CNV-04", "Conveyor drive", "Assembly line B", 230);

    public final String code, name, location;
    public final double nominalVoltage;
    Machine(String code, String name, String location, double nominalVoltage) {
        this.code = code; this.name = name; this.location = location; this.nominalVoltage = nominalVoltage;
    }
    public static Machine fromCode(String code) {
        return Arrays.stream(values()).filter(m -> m.code.equalsIgnoreCase(code)).findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown equipment"));
    }
}
