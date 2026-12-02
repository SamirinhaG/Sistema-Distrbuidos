package ws;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@JsonIgnoreProperties(ignoreUnknown = true)
class Grupo {
  final Map<String, String> m = new ConcurrentHashMap<>();
  final ExecutorService pool = Executors.newCachedThreadPool();
  final java.net.http.HttpClient client =
      java.net.http.HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(4)).build();

  int enviar(Notificacao n) {
    List<Map.Entry<String, String>> t = new ArrayList<>(m.entrySet());
    for (var e : t)
      pool.submit(
          () -> {
            try {
              String json = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(n);
              var request =
                  java.net.http.HttpRequest.newBuilder(URI.create(e.getValue()))
                      .timeout(java.time.Duration.ofSeconds(4))
                      .header("Content-Type", "application/json")
                      .POST(java.net.http.HttpRequest.BodyPublishers.ofString(json))
                      .build();
              var response =
                  client.send(request, java.net.http.HttpResponse.BodyHandlers.discarding());
              if (response.statusCode() < 200 || response.statusCode() >= 300) m.remove(e.getKey());
            } catch (Exception ex) {
              m.remove(e.getKey());
            }
          });
    return t.size();
  }
}
