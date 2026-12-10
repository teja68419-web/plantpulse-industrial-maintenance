package com.industrial.monitor;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class RiskModelTest {
    private final RiskModel.Sample normal = new RiskModel.Sample(48,400,1.5);
    @Test void insufficient() {assertNull(RiskModel.assess(400,Collections.nCopies(9,normal)).score());}
    @Test void stable() {var r=RiskModel.assess(400,Collections.nCopies(30,normal)); assertEquals(41,r.score()); assertEquals("LOW",r.level());}
    @Test void risingVibration() {var data=new ArrayList<>(Collections.nCopies(25,normal));data.addAll(Collections.nCopies(5,new RiskModel.Sample(48,400,9)));var r=RiskModel.assess(400,data);assertEquals(100,r.score());assertEquals("HIGH",r.level());assertEquals("Vibration",r.driver());}
}
