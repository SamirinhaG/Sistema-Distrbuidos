package ws;

import static ws.Util.err;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class UsuarioService {
  private final Biblioteca b;

  UsuarioService(Biblioteca b) {
    this.b = b;
  }

  @PostMapping("/usuarios")
  ResponseEntity<?> cadastrar(@RequestBody Usuario u) {
    if (u == null || blank(u.getNome()) || blank(u.getLogin()) || blank(u.getSenha()))
      throw err(400, "Nome, login e senha sÃ£o obrigatÃ³rios");
    if (u instanceof Bibliotecario) throw err(403, "Cadastro de bibliotecÃ¡rio proibido");
    try {
      return ResponseEntity.status(201).body(b.criar(u));
    } catch (IllegalStateException e) {
      throw err(409, e.getMessage());
    }
  }

  @PostMapping("/sessoes")
  Object login(@RequestBody Map<String, String> x) {
    try {
      return b.login(x.get("login"), x.get("senha"));
    } catch (IllegalArgumentException e) {
      throw err(401, e.getMessage());
    }
  }

  static boolean blank(String s) {
    return s == null || s.isBlank();
  }
}
