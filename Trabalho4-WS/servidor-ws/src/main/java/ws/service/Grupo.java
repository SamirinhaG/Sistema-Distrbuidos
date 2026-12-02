package ws.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import ws.entity.Notificacao;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Grupo {
  private final Map<String, String> membros = new ConcurrentHashMap<>();
  final ExecutorService pool = Executors.newCachedThreadPool();
  final java.net.http.HttpClient client =
      java.net.http.HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(4)).build();

  public int entrar(String login, String callbackUrl) {
    membros.put(login, callbackUrl);
    return membros.size();
  }

  public boolean sair(String login) {
    return membros.remove(login) != null;
  }

  public int enviar(Notificacao n) {
    List<Map.Entry<String, String>> t = new ArrayList<>(membros.entrySet());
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
              if (response.statusCode() < 200 || response.statusCode() >= 300)
                membros.remove(e.getKey());
            } catch (Exception ex) {
              membros.remove(e.getKey());
            }
          });
    return t.size();
  }
}
