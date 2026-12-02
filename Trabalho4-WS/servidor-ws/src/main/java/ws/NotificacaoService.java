package ws;

import static ws.Util.err;

import java.net.URI;
import java.util.Map;
import java.util.Set;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
class NotificacaoService {
  private final Biblioteca b;
  private final Grupo g;

  NotificacaoService(Biblioteca b, Grupo g) {
    this.b = b;
    this.g = g;
  }

  @PutMapping("/grupo/membros/me")
  Object entrar(
      @RequestHeader(value = "Authorization", required = false) String a,
      @RequestBody Map<String, String> x) {
    Usuario u = b.user(a);
    String url = x.get("callbackUrl");
    try {
      URI uri = URI.create(url);
      if (!Set.of("http", "https").contains(uri.getScheme()) || uri.getHost() == null)
        throw new Exception();
    } catch (Exception e) {
      throw err(400, "callbackUrl deve ser HTTP ou HTTPS vÃ¡lido");
    }
    g.m.put(u.getLogin(), url);
    return Map.of("membros", g.m.size());
  }

  @DeleteMapping("/grupo/membros/me")
  Object sair(@RequestHeader(value = "Authorization", required = false) String a) {
    Usuario u = b.user(a);
    return Map.of("removido", g.m.remove(u.getLogin()) != null);
  }

  @PostMapping("/grupo/notificacoes")
  ResponseEntity<?> notificar(
      @RequestHeader(value = "Authorization", required = false) String a,
      @RequestBody Notificacao n) {
    b.admin(a);
    if (n == null || UsuarioService.blank(n.getMensagem()))
      throw err(400, "A mensagem nÃ£o pode ser vazia");
    if (n.getTipo() == null) n.setTipo(TipoNotificacao.NOTIFICACAO);
    return ResponseEntity.accepted().body(Map.of("destinatarios", g.enviar(n)));
  }
}
