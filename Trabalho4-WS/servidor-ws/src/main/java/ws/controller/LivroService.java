package ws.controller;

import static ws.config.Util.err;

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
class LivroService {
  private final Biblioteca b;
  private final Grupo g;

  LivroService(Biblioteca b, Grupo g) {
    this.b = b;
    this.g = g;
  }

  @GetMapping("/livros")
  Object listar() {
    return b.listarLivros().stream().map(l -> b.view(l, "/livros/" + l.getIdLivro())).toList();
  }

  @GetMapping("/livros/{id}")
  Object buscar(@PathVariable int id) {
    return b.view(b.livro(id), "/livros/" + id);
  }

  @PostMapping("/livros")
  Object criar(
      @RequestHeader(value = "Authorization", required = false) String a, @RequestBody Livro l) {
    b.admin(a);
    if (l == null
        || UsuarioService.blank(l.getTitulo())
        || l.getAutor() == null
        || UsuarioService.blank(l.getAutor().getNome()))
      throw err(400, "Título e autor são obrigatórios");
    if (l.getExemplaresTotal() < 1) l.setExemplaresTotal(1);
    Livro n = b.salvar(l);
    g.enviar(
        new Notificacao(
            TipoNotificacao.NOTIFICACAO,
            "Novo livro no acervo: " + n.getTitulo() + " (" + n.getAutor() + ")"));
    return b.view(n, "/livros/" + n.getIdLivro());
  }
}
