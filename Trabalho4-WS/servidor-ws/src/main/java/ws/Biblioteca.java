package ws;

import static ws.Util.err;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@JsonIgnoreProperties(ignoreUnknown = true)
class Biblioteca {
  final Map<Integer, Usuario> usuarios = new ConcurrentHashMap<>();
  final Map<String, String> hashes = new ConcurrentHashMap<>(), sessoes = new ConcurrentHashMap<>();
  final Map<Integer, Livro> livros = new ConcurrentHashMap<>();
  final Map<String, Autor> autores = new ConcurrentHashMap<>();
  final List<Emprestimo> todos = new CopyOnWriteArrayList<>();
  int iu = 1, il = 1, ia = 1, ie = 1;

  Biblioteca() {
    crear(new Bibliotecario(null, "Administrador", "admin", "admin123", "admin@ufc.br", "BIB-001"));
    crear(
        new Aluno(
            null,
            "Maria Silva",
            "maria",
            "123",
            "maria@alu.ufc.br",
            "400001",
            "Sistemas de InformaÃ§Ã£o"));
    crear(new Professor(null, "JoÃ£o Souza", "joao", "123", "joao@ufc.br", "ComputaÃ§Ã£o"));
    salvar(
        new Livro(
            "Sistemas DistribuÃ­dos: Conceitos e Projeto",
            "Texto adotado na disciplina QXD0043",
            2013,
            new Autor("George Coulouris", "BritÃ¢nica"),
            2));
    salvar(
        new Livro(
            "CÃ³digo Limpo",
            "Habilidades prÃ¡ticas do Agile Software",
            2009,
            new Autor("Robert C. Martin", "Americana"),
            3));
    salvar(
        new Livro("Dom Casmurro", "Romance", 1899, new Autor("Machado de Assis", "Brasileira"), 1));
  }

  synchronized Usuario criar(Usuario u) {
    if (usuarios.values().stream().anyMatch(v -> v.getLogin().equals(u.getLogin())))
      throw new IllegalStateException("Login jÃ¡ cadastrado");
    u.setIdUsuario(iu++);
    hashes.put(u.getLogin(), sha(u.getSenha()));
    u.setSenha(null);
    usuarios.put(u.getIdUsuario(), u);
    return u;
  }

  synchronized void crear(Usuario u) {
    criar(u);
  } // init convenience

  synchronized Object login(String l, String p) {
    Usuario u =
        usuarios.values().stream()
            .filter(v -> Objects.equals(v.getLogin(), l))
            .findFirst()
            .orElse(null);
    if (u == null || !Objects.equals(hashes.get(l), sha(p)))
      throw new IllegalArgumentException("Login ou senha invÃ¡lidos");
    String t = UUID.randomUUID().toString();
    sessoes.put(t, l);
    return Map.of("token", t, "usuario", view(u, "/usuarios/" + u.getIdUsuario()));
  }

  String token(String a) {
    return a != null && a.startsWith("Bearer ") ? a.substring(7) : null;
  }

  Usuario user(String a) {
    String t = token(a);
    if (t == null || t.isBlank()) throw err(401, "Sessao invalida: faca login novamente");
    String l = sessoes.get(t);
    if (l == null) throw err(401, "SessÃ£o invÃ¡lida: faÃ§a login novamente");
    return usuarios.values().stream().filter(u -> u.getLogin().equals(l)).findFirst().orElseThrow();
  }

  void admin(String a) {
    if (!(user(a) instanceof Bibliotecario))
      throw err(403, "OperaÃ§Ã£o permitida apenas para bibliotecÃ¡rios");
  }

  synchronized Livro salvar(Livro l) {
    String k = l.getAutor().getNome().toLowerCase(Locale.ROOT);
    Autor au =
        autores.computeIfAbsent(
            k,
            z -> {
              l.getAutor().setIdAutor(ia++);
              return l.getAutor();
            });
    l.setAutor(au);
    l.setIdLivro(il++);
    l.setExemplaresDisponiveis(l.getExemplaresTotal());
    livros.put(l.getIdLivro(), l);
    return l;
  }

  Livro livro(int id) {
    Livro l = livros.get(id);
    if (l == null) throw err(404, "Livro #" + id + " nÃ£o encontrado");
    return l;
  }

  synchronized Emprestimo novo(Usuario u, Livro l) {
    Emprestimo e = new Emprestimo(ie++, u, l);
    todos.add(e);
    return e;
  }

  long ativos(Usuario u) {
    return todos.stream()
        .filter(
            e ->
                e.getUsuario().getIdUsuario().equals(u.getIdUsuario())
                    && e.getStatus() == StatusEmprestimo.ATIVO)
        .count();
  }

  Emprestimo emp(int id) {
    return todos.stream()
        .filter(e -> e.getIdEmprestimo() == id)
        .findFirst()
        .orElseThrow(() -> err(404, "EmprÃ©stimo #" + id + " nÃ£o encontrado"));
  }

  Map<String, Object> view(Object o, String href) {
    try {
      Map<String, Object> m =
          new com.fasterxml.jackson.databind.ObjectMapper().convertValue(o, Map.class);
      m.put(
          "href",
          "http://"
              + System.getenv().getOrDefault("PUBLIC_HOST", "localhost")
              + ":"
              + System.getProperty("server.port", "8080")
              + href);
      if (o instanceof Usuario) m.remove("senha");
      return m;
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  static String sha(String x) {
    try {
      return HexFormat.of()
          .formatHex(
              java.security.MessageDigest.getInstance("SHA-256")
                  .digest(
                      Objects.toString(x, "").getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }
}
