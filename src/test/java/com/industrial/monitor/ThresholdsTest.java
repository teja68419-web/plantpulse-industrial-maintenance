package com.industrial.monitor;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ThresholdsTest {
    Reading reading(double t,double v,double b){return new Reading(Machine.MOTOR_01,Instant.now(),t,v,b);}
    @Test void normal(){assertEquals(Severity.NORMAL,reading(69.9,400,4.4).status);}
    @Test void warningBoundary(){assertEquals(Severity.WARNING,reading(70,400,1).status);assertEquals(Severity.WARNING,reading(48,440,1).status);assertEquals(Severity.WARNING,reading(48,400,4.5).status);}
    @Test void criticalBoundary(){assertEquals(Severity.CRITICAL,reading(85,400,1).status);assertEquals(Severity.CRITICAL,reading(48,340,1).status);assertEquals(Severity.CRITICAL,reading(48,400,7).status);}
    @Test void highestSeverityWins(){assertEquals(Severity.CRITICAL,reading(72,400,8).status);}
}
