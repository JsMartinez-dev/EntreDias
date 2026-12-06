package co.entredias.presentation;

import co.entredias.application.DatabaseHealth;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
record HealthController(DatabaseHealth database) {
  @GetMapping("/api/v1/health")
  Map<String, Boolean> health() {
    return Map.of("ready", database.ready());
  }
}
