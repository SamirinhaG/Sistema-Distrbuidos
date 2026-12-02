package ws.service;

import static ws.config.Util.err;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import ws.entity.*;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Biblioteca {
  final Map<Integer, Usuario> usuarios = new ConcurrentHashMap<>();
  final Map<String, String> hashes = new ConcurrentHashMap<>(), sessoes = new ConcurrentHashMap<>();
  final Map<Integer, Livro> livros = new ConcurrentHashMap<>();
  final Map<String, Autor> autores = new ConcurrentHashMap<>();
  final List<Emprestimo> todos = new CopyOnWriteArrayList<>();
  int iu = 1, il = 1, ia = 1, ie = 1;

  public Biblioteca() {
    crear(new Bibliotecario(null, "Administrador", "admin", "admin123", "admin@ufc.br", "BIB-001"));
    crear(
        new Aluno(
            null,
            "Maria Silva",
            "maria",
            "123",
            "maria@alu.ufc.br",
            "400001",
            "Sistemas de Informação"));
    crear(new Professor(null, "João Souza", "joao", "123", "joao@ufc.br", "Computação"));
    salvar(
        new Livro(
            "Sistemas Distribuídos: Conceitos e Projeto",
            "Texto adotado na disciplina QXD0043",
            2013,
            new Autor("George Coulouris", "Britânica"),
            2));
    salvar(
        new Livro(
            "Código Limpo",
            "Habilidades práticas do Agile Software",
            2009,
            new Autor("Robert C. Martin", "Americana"),
            3));
    salvar(
        new Livro("Dom Casmurro", "Romance", 1899, new Autor("Machado de Assis", "Brasileira"), 1));
  }

  public synchronized Usuario criar(Usuario u) {
    if (usuarios.values().stream().anyMatch(v -> v.getLogin().equals(u.getLogin())))
      throw new IllegalStateException("Login já cadastrado");
    u.setIdUsuario(iu++);
    hashes.put(u.getLogin(), sha(u.getSenha()));
    u.setSenha(null);
    usuarios.put(u.getIdUsuario(), u);
    return u;
  }

  synchronized void crear(Usuario u) {
    criar(u);
  } // init convenience

  public synchronized Object login(String l, String p) {
    Usuario u =
        usuarios.values().stream()
            .filter(v -> Objects.equals(v.getLogin(), l))
            .findFirst()
            .orElse(null);
    if (u == null || !Objects.equals(hashes.get(l), sha(p)))
      throw new IllegalArgumentException("Login ou senha inválidos");
    String t = UUID.randomUUID().toString();
    sessoes.put(t, l);
    return Map.of("token", t, "usuario", view(u, "/usuarios/" + u.getIdUsuario()));
  }

  String token(String a) {
    return a != null && a.startsWith("Bearer ") ? a.substring(7) : null;
  }

  public Usuario user(String a) {
    String t = token(a);
    if (t == null || t.isBlank()) throw err(401, "Sessao invalida: faca login novamente");
    String l = sessoes.get(t);
    if (l == null) throw err(401, "Sessão inválida: faça login novamente");
    return usuarios.values().stream().filter(u -> u.getLogin().equals(l)).findFirst().orElseThrow();
  }

  public void admin(String a) {
    if (!(user(a) instanceof Bibliotecario))
      throw err(403, "Operação permitida apenas para bibliotecários");
  }

  public synchronized Livro salvar(Livro l) {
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

  public Livro livro(int id) {
    Livro l = livros.get(id);
    if (l == null) throw err(404, "Livro #" + id + " não encontrado");
    return l;
  }

  public synchronized Emprestimo novo(Usuario u, Livro l) {
    Emprestimo e = new Emprestimo(ie++, u, l);
    todos.add(e);
    return e;
  }

  public long ativos(Usuario u) {
    return todos.stream()
        .filter(
            e ->
                e.getUsuario().getIdUsuario().equals(u.getIdUsuario())
                    && e.getStatus() == StatusEmprestimo.ATIVO)
        .count();
  }

  public Emprestimo emp(int id) {
    return todos.stream()
        .filter(e -> e.getIdEmprestimo() == id)
        .findFirst()
        .orElseThrow(() -> err(404, "Empréstimo #" + id + " não encontrado"));
  }

  public Map<String, Object> view(Object o, String href) {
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

  public List<Livro> listarLivros() {
    return livros.values().stream()
        .sorted(java.util.Comparator.comparing(Livro::getIdLivro))
        .toList();
  }

  public List<Emprestimo> listarEmprestimos(Usuario usuario) {
    return todos.stream()
        .filter(e -> e.getUsuario().getIdUsuario().equals(usuario.getIdUsuario()))
        .toList();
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
