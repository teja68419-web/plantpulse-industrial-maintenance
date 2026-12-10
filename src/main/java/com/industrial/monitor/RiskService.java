package com.industrial.monitor;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class RiskService {
    private final MonitorService monitor;
    private final ObjectMapper json;
    private final URI endpoint;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(500)).build();
    private record Request(double nominalVoltage, List<RiskModel.Sample> samples) {}
    public RiskService(MonitorService monitor, ObjectMapper json,
                       @Value("${monitor.risk.url:http://127.0.0.1:8001/predict}") String url) {
        this.monitor=monitor; this.json=json; this.endpoint=URI.create(url);
    }
    public RiskModel.Result assess(String code) {
        Machine machine=Machine.fromCode(code);
        List<RiskModel.Sample> samples=monitor.history(code,30).stream()
            .map(r -> new RiskModel.Sample(r.temperature,r.voltage,r.vibration)).toList();
        try {
            HttpRequest request=HttpRequest.newBuilder(endpoint).timeout(Duration.ofMillis(900))
                .header("Content-Type","application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(new Request(machine.nominalVoltage,samples)))).build();
            HttpResponse<String> response=client.send(request,HttpResponse.BodyHandlers.ofString());
            if(response.statusCode()==200) {
                RiskModel.Result result=json.readValue(response.body(),RiskModel.Result.class);
                if(result != null && result.samples()==samples.size() && "Python".equals(result.engine())
                    && (result.score()==null ? "INSUFFICIENT".equals(result.level()) : result.score()>=0 && result.score()<=100)) return result;
            }
        } catch(InterruptedException e) { Thread.currentThread().interrupt(); }
          catch(java.io.IOException | RuntimeException e) { /* Local deterministic fallback. */ }
        return RiskModel.assess(machine.nominalVoltage,samples);
    }
}
