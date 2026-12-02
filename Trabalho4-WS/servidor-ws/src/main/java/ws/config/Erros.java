package ws.config;

import java.util.Map;
import java.util.Objects;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class Erros {
  @ExceptionHandler(ResponseStatusException.class)
  ResponseEntity<Map<String, String>> erro(ResponseStatusException e) {
    return ResponseEntity.status(e.getStatusCode())
        .body(Map.of("erro", Objects.toString(e.getReason(), "Erro")));
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<Map<String, String>> interno(Exception e) {
    return ResponseEntity.status(500)
        .body(Map.of("erro", Objects.toString(e.getMessage(), "Erro interno")));
  }
}
