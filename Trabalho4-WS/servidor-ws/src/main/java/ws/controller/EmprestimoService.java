package ws.controller;

import static ws.config.Util.err;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import ws.entity.*;
import ws.service.Biblioteca;
import ws.service.Grupo;

@RestController
class EmprestimoService {
  private final Biblioteca b;
  private final Grupo g;

  EmprestimoService(Biblioteca b, Grupo g) {
    this.b = b;
    this.g = g;
  }

  @PostMapping("/emprestimos")
  Object emprestar(
      @RequestHeader(value = "Authorization", required = false) String a,
      @RequestBody Map<String, Integer> x) {
    Usuario u = b.user(a);
    synchronized (b) {
      Livro l = b.livro(x.getOrDefault("idLivro", -1));
      if (u.getLimiteEmprestimos() == 0) throw err(403, "Perfil não realiza empréstimos");
      if (b.ativos(u) >= u.getLimiteEmprestimos())
        throw err(409, "Limite de empréstimos ativos atingido");
      if (!l.emprestar()) throw err(409, "Nenhum exemplar disponível");
      Emprestimo e = b.novo(u, l);
      if (l.getExemplaresDisponiveis() == 0)
        g.enviar(
            new Notificacao(
                TipoNotificacao.ALERTA,
                "Último exemplar de '" + l.getTitulo() + "' foi emprestado"));
      return b.view(e, "/emprestimos/" + e.getIdEmprestimo());
    }
  }

  @PostMapping("/emprestimos/{id}/devolucao")
  Object devolver(
      @RequestHeader(value = "Authorization", required = false) String a, @PathVariable int id) {
    Usuario u = b.user(a);
    synchronized (b) {
      Emprestimo e = b.emp(id);
      if (!e.getUsuario().getIdUsuario().equals(u.getIdUsuario()))
        throw err(403, "Este empréstimo pertence a outro usuário");
      if (e.getStatus() == StatusEmprestimo.DEVOLVIDO)
        throw err(409, "Este empréstimo já foi devolvido");
      Livro l = e.getLivro();
      boolean zero = l.getExemplaresDisponiveis() == 0;
      l.devolver();
      e.registrarDevolucao();
      if (zero)
        g.enviar(
            new Notificacao(
                TipoNotificacao.ATUALIZACAO, "'" + l.getTitulo() + "' voltou a ficar disponível"));
      return b.view(e, "/emprestimos/" + id);
    }
  }

  @GetMapping("/emprestimos")
  Object meus(@RequestHeader(value = "Authorization", required = false) String a) {
    Usuario u = b.user(a);
    return b.listarEmprestimos(u).stream()
        .map(e -> b.view(e, "/emprestimos/" + e.getIdEmprestimo()))
        .toList();
  }
}
