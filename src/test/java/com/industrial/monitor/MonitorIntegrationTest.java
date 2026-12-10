package com.industrial.monitor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:monitor-test;DB_CLOSE_DELAY=-1", "spring.jpa.hibernate.ddl-auto=create-drop", "monitor.simulation.enabled=false", "monitor.risk.url=http://127.0.0.1:1/predict"})
@AutoConfigureMockMvc
class MonitorIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired MonitorService service;
    @Autowired EquipmentRepository assets;
    @Test void lifecycle() throws Exception {
        assertEquals(4,assets.count());
        mvc.perform(get("/api/dashboard")).andExpect(status().isOk()).andExpect(jsonPath("$.equipment.length()").value(4));
        mvc.perform(get("/api/equipment/MTR-01/history")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(60));
        mvc.perform(post("/api/equipment/MTR-01/readings").contentType(MediaType.APPLICATION_JSON).content("{\"temperature\":90,\"voltage\":400,\"vibration\":2}")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CRITICAL"));
        service.ingest("MTR-01",new MonitorService.SensorInput(92.0,400.0,2.0));
        var active=service.dashboard().activeAlerts();assertEquals(1,active.size());long id=active.get(0).id;
        mvc.perform(post("/api/alerts/"+id+"/acknowledge")).andExpect(status().isOk()).andExpect(jsonPath("$.acknowledgedAt").isNotEmpty());
        service.ingest("MTR-01",new MonitorService.SensorInput(48.0,400.0,2.0));assertTrue(service.dashboard().activeAlerts().isEmpty());
        assertNotNull(service.alertHistory(10).get(0).resolvedAt);
        mvc.perform(get("/api/equipment/MTR-01/risk")).andExpect(status().isOk()).andExpect(jsonPath("$.engine").value("Java"));
        mvc.perform(post("/api/equipment/MTR-01/readings").contentType(MediaType.APPLICATION_JSON).content("{\"temperature\":90}")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/equipment/UNKNOWN/history")).andExpect(status().isNotFound());
    }
}
