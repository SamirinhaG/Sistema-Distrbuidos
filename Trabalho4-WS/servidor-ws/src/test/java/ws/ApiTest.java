package ws;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ApiTest {
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;

  String requestJson(String path, Object data, String token) throws Exception {
    var b =
        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(path)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(data));
    if (token != null) b.header("Authorization", "Bearer " + token);
    return mvc.perform(b).andReturn().getResponse().getContentAsString();
  }

  String login(String user, String pass) throws Exception {
    return json.readTree(requestJson("/sessoes", Map.of("login", user, "senha", pass), null))
        .get("token")
        .asText();
  }

  @Test
  void endpointsRulesAndWebhook() throws Exception {
    mvc.perform(get("/emprestimos")).andExpect(status().isUnauthorized());
    String user = login("maria", "123"), admin = login("admin", "admin123");
    mvc.perform(
            post("/livros")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")
                .header("Authorization", "Bearer " + user))
        .andExpect(status().isForbidden());
    mvc.perform(get("/livros/99999")).andExpect(status().isNotFound());
    mvc.perform(
            post("/usuarios")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"tipo\":\"ALUNO\",\"nome\":\"X\",\"login\":\"maria\",\"senha\":\"x\"}"))
        .andExpect(status().isConflict());
    var seen = new CopyOnWriteArrayList<String>();
    HttpServer hook = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    hook.createContext(
        "/callback",
        x -> {
          String body = new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
          seen.add(json.readTree(body).get("tipo").asText());
          x.sendResponseHeaders(204, -1);
          x.close();
        });
    hook.start();
    try {
      mvc.perform(
              put("/grupo/membros/me")
                  .header("Authorization", "Bearer " + user)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      "{\"callbackUrl\":\"http://127.0.0.1:"
                          + hook.getAddress().getPort()
                          + "/callback\"}"))
          .andExpect(status().isOk());
      mvc.perform(
              post("/livros")
                  .header("Authorization", "Bearer " + admin)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(
                      "{\"titulo\":\"Último\",\"descricao\":\"Teste\",\"anoPublicacao\":2026,\"autor\":{\"nome\":\"Autor Único\",\"nacionalidade\":\"BR\"},\"exemplaresTotal\":1}"))
          .andExpect(status().isOk());
      Thread.sleep(200);
      int book =
          json.readTree(mvc.perform(get("/livros")).andReturn().getResponse().getContentAsString())
              .get(3)
              .get("idLivro")
              .asInt();
      String loan = requestJson("/emprestimos", Map.of("idLivro", book), user);
      int id = json.readTree(loan).get("idEmprestimo").asInt();
      mvc.perform(
              post("/emprestimos/" + id + "/devolucao").header("Authorization", "Bearer " + user))
          .andExpect(status().isOk());
      mvc.perform(
              post("/emprestimos/" + id + "/devolucao").header("Authorization", "Bearer " + user))
          .andExpect(status().isConflict());
      int[] available = {1, 2, 3};
      for (int bookId : available) requestJson("/emprestimos", Map.of("idLivro", bookId), user);
      mvc.perform(
              post("/emprestimos")
                  .header("Authorization", "Bearer " + user)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("{\"idLivro\":1}"))
          .andExpect(status().isConflict());
      Thread.sleep(600);
      assertTrue(
          seen.containsAll(List.of("NOTIFICACAO", "ALERTA", "ATUALIZACAO")),
          "callbacks recebidos: " + seen);
      mvc.perform(
              put("/grupo/membros/me")
                  .header("Authorization", "Bearer " + user)
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("{\"callbackUrl\":\"file:///etc/passwd\"}"))
          .andExpect(status().isBadRequest());
    } finally {
      hook.stop(0);
    }
  }
}
