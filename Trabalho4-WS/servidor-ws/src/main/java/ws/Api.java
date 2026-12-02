package ws;
import static ws.Util.err;

import com.fasterxml.jackson.annotation.*;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.*;
import org.springframework.context.annotation.Bean;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.filter.OncePerRequestFilter;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

@SpringBootApplication
public class Api {
  public static void main(String[] args){ SpringApplication app=new SpringApplication(Api.class); app.run(args); System.out.println("API Biblioteca: http://0.0.0.0:"+System.getProperty("server.port","8080")+" (use IP desta mÃ¡quina)"); }
  @Bean Biblioteca biblioteca(){ return new Biblioteca(); }
  @Bean Grupo grupo(){ return new Grupo(); }
  @Bean RequestIdFilter requestIdFilter(){ return new RequestIdFilter(); }
}
class RequestIdFilter extends OncePerRequestFilter { protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException {String id=req.getHeader("X-Request-Id");if(id==null||id.isBlank())id=UUID.randomUUID().toString();res.setHeader("X-Request-Id",id);System.out.println("[HTTP "+id+"] "+req.getMethod()+" "+req.getRequestURI());chain.doFilter(req,res);} }

@RestControllerAdvice class Erros {
 @ExceptionHandler(ResponseStatusException.class) ResponseEntity<Map<String,String>> erro(ResponseStatusException e){return ResponseEntity.status(e.getStatusCode()).body(Map.of("erro",Objects.toString(e.getReason(),"Erro")));}
 @ExceptionHandler(Exception.class) ResponseEntity<Map<String,String>> interno(Exception e){return ResponseEntity.status(500).body(Map.of("erro",Objects.toString(e.getMessage(),"Erro interno")));}
}
@RestController class UsuarioService {
 private final Biblioteca b; UsuarioService(Biblioteca b){this.b=b;}
 @PostMapping("/usuarios") ResponseEntity<?> cadastrar(@RequestBody Usuario u){if(u==null||blank(u.getNome())||blank(u.getLogin())||blank(u.getSenha())) throw err(400,"Nome, login e senha sÃ£o obrigatÃ³rios"); if(u instanceof Bibliotecario)throw err(403,"Cadastro de bibliotecÃ¡rio proibido"); try{return ResponseEntity.status(201).body(b.criar(u));}catch(IllegalStateException e){throw err(409,e.getMessage());}}
 @PostMapping("/sessoes") Object login(@RequestBody Map<String,String> x){try{return b.login(x.get("login"),x.get("senha"));}catch(IllegalArgumentException e){throw err(401,e.getMessage());}}
 static boolean blank(String s){return s==null||s.isBlank();}
}
@RestController class LivroService {
 private final Biblioteca b; private final Grupo g; LivroService(Biblioteca b,Grupo g){this.b=b;this.g=g;}
 @GetMapping("/livros") Object listar(){return b.livros.values().stream().sorted(Comparator.comparing(Livro::getIdLivro)).map(l->b.view(l,"/livros/"+l.getIdLivro())).toList();}
 @GetMapping("/livros/{id}") Object buscar(@PathVariable int id){return b.view(b.livro(id),"/livros/"+id);}
 @PostMapping("/livros") Object criar(@RequestHeader(value="Authorization",required=false) String a,@RequestBody Livro l){b.admin(a);if(l==null||UsuarioService.blank(l.getTitulo())||l.getAutor()==null||UsuarioService.blank(l.getAutor().getNome()))throw err(400,"TÃ­tulo e autor sÃ£o obrigatÃ³rios"); if(l.getExemplaresTotal()<1)l.setExemplaresTotal(1); Livro n=b.salvar(l);g.enviar(new Notificacao(TipoNotificacao.NOTIFICACAO,"Novo livro no acervo: "+n.getTitulo()+" ("+n.getAutor()+")"));return b.view(n,"/livros/"+n.getIdLivro());}
}
@RestController class EmprestimoService {
 private final Biblioteca b;private final Grupo g;EmprestimoService(Biblioteca b,Grupo g){this.b=b;this.g=g;}
 @PostMapping("/emprestimos") Object emprestar(@RequestHeader(value="Authorization",required=false)String a,@RequestBody Map<String,Integer>x){Usuario u=b.user(a); synchronized(b){Livro l=b.livro(x.getOrDefault("idLivro",-1));if(u.getLimiteEmprestimos()==0)throw err(403,"Perfil nÃ£o realiza emprÃ©stimos");if(b.ativos(u)>=u.getLimiteEmprestimos())throw err(409,"Limite de emprÃ©stimos ativos atingido");if(!l.emprestar())throw err(409,"Nenhum exemplar disponÃ­vel");Emprestimo e=b.novo(u,l);if(l.getExemplaresDisponiveis()==0)g.enviar(new Notificacao(TipoNotificacao.ALERTA,"Ãšltimo exemplar de '"+l.getTitulo()+"' foi emprestado"));return b.view(e,"/emprestimos/"+e.getIdEmprestimo());}}
 @PostMapping("/emprestimos/{id}/devolucao") Object devolver(@RequestHeader(value="Authorization",required=false)String a,@PathVariable int id){Usuario u=b.user(a);synchronized(b){Emprestimo e=b.emp(id);if(!e.getUsuario().getIdUsuario().equals(u.getIdUsuario()))throw err(403,"Este emprÃ©stimo pertence a outro usuÃ¡rio");if(e.getStatus()==StatusEmprestimo.DEVOLVIDO)throw err(409,"Este emprÃ©stimo jÃ¡ foi devolvido");Livro l=e.getLivro();boolean zero=l.getExemplaresDisponiveis()==0;l.devolver();e.registrarDevolucao();if(zero)g.enviar(new Notificacao(TipoNotificacao.ATUALIZACAO,"'"+l.getTitulo()+"' voltou a ficar disponÃ­vel"));return b.view(e,"/emprestimos/"+id);}}
 @GetMapping("/emprestimos") Object meus(@RequestHeader(value="Authorization",required=false)String a){Usuario u=b.user(a);return b.todos.stream().filter(e->e.getUsuario().getIdUsuario().equals(u.getIdUsuario())).map(e->b.view(e,"/emprestimos/"+e.getIdEmprestimo())).toList();}
}
@RestController class NotificacaoService {
private final Biblioteca b;private final Grupo g;NotificacaoService(Biblioteca b,Grupo g){this.b=b;this.g=g;}
@PutMapping("/grupo/membros/me") Object entrar(@RequestHeader(value="Authorization",required=false)String a,@RequestBody Map<String,String>x){Usuario u=b.user(a);String url=x.get("callbackUrl");try{URI uri=URI.create(url);if(!Set.of("http","https").contains(uri.getScheme())||uri.getHost()==null)throw new Exception();}catch(Exception e){throw err(400,"callbackUrl deve ser HTTP ou HTTPS vÃ¡lido");}g.m.put(u.getLogin(),url);return Map.of("membros",g.m.size());}
@DeleteMapping("/grupo/membros/me") Object sair(@RequestHeader(value="Authorization",required=false)String a){Usuario u=b.user(a);return Map.of("removido",g.m.remove(u.getLogin())!=null);}
@PostMapping("/grupo/notificacoes") ResponseEntity<?> notificar(@RequestHeader(value="Authorization",required=false)String a,@RequestBody Notificacao n){b.admin(a);if(n==null||UsuarioService.blank(n.getMensagem()))throw err(400,"A mensagem nÃ£o pode ser vazia");if(n.getTipo()==null)n.setTipo(TipoNotificacao.NOTIFICACAO);return ResponseEntity.accepted().body(Map.of("destinatarios",g.enviar(n)));}
}

@JsonIgnoreProperties(ignoreUnknown=true) class Biblioteca {
 final Map<Integer,Usuario> usuarios=new ConcurrentHashMap<>();final Map<String,String> hashes=new ConcurrentHashMap<>(),sessoes=new ConcurrentHashMap<>();final Map<Integer,Livro> livros=new ConcurrentHashMap<>();final Map<String,Autor> autores=new ConcurrentHashMap<>();final List<Emprestimo> todos=new CopyOnWriteArrayList<>();int iu=1,il=1,ia=1,ie=1;
 Biblioteca(){crear(new Bibliotecario(null,"Administrador","admin","admin123","admin@ufc.br","BIB-001"));crear(new Aluno(null,"Maria Silva","maria","123","maria@alu.ufc.br","400001","Sistemas de InformaÃ§Ã£o"));crear(new Professor(null,"JoÃ£o Souza","joao","123","joao@ufc.br","ComputaÃ§Ã£o"));salvar(new Livro("Sistemas DistribuÃ­dos: Conceitos e Projeto","Texto adotado na disciplina QXD0043",2013,new Autor("George Coulouris","BritÃ¢nica"),2));salvar(new Livro("CÃ³digo Limpo","Habilidades prÃ¡ticas do Agile Software",2009,new Autor("Robert C. Martin","Americana"),3));salvar(new Livro("Dom Casmurro","Romance",1899,new Autor("Machado de Assis","Brasileira"),1));}
 synchronized Usuario criar(Usuario u){if(usuarios.values().stream().anyMatch(v->v.getLogin().equals(u.getLogin())))throw new IllegalStateException("Login jÃ¡ cadastrado");u.setIdUsuario(iu++);hashes.put(u.getLogin(),sha(u.getSenha()));u.setSenha(null);usuarios.put(u.getIdUsuario(),u);return u;}
 synchronized void crear(Usuario u){criar(u);} // init convenience
 synchronized Object login(String l,String p){Usuario u=usuarios.values().stream().filter(v->Objects.equals(v.getLogin(),l)).findFirst().orElse(null);if(u==null||!Objects.equals(hashes.get(l),sha(p)))throw new IllegalArgumentException("Login ou senha invÃ¡lidos");String t=UUID.randomUUID().toString();sessoes.put(t,l);return Map.of("token",t,"usuario",view(u,"/usuarios/"+u.getIdUsuario()));}
 String token(String a){return a!=null&&a.startsWith("Bearer ")?a.substring(7):null;}Usuario user(String a){String t=token(a);if(t==null||t.isBlank())throw err(401,"Sessao invalida: faca login novamente");String l=sessoes.get(t);if(l==null)throw err(401,"SessÃ£o invÃ¡lida: faÃ§a login novamente");return usuarios.values().stream().filter(u->u.getLogin().equals(l)).findFirst().orElseThrow();}void admin(String a){if(!(user(a) instanceof Bibliotecario))throw err(403,"OperaÃ§Ã£o permitida apenas para bibliotecÃ¡rios");}
 synchronized Livro salvar(Livro l){String k=l.getAutor().getNome().toLowerCase(Locale.ROOT);Autor au=autores.computeIfAbsent(k,z->{l.getAutor().setIdAutor(ia++);return l.getAutor();});l.setAutor(au);l.setIdLivro(il++);l.setExemplaresDisponiveis(l.getExemplaresTotal());livros.put(l.getIdLivro(),l);return l;}Livro livro(int id){Livro l=livros.get(id);if(l==null)throw err(404,"Livro #"+id+" nÃ£o encontrado");return l;}
 synchronized Emprestimo novo(Usuario u,Livro l){Emprestimo e=new Emprestimo(ie++,u,l);todos.add(e);return e;}long ativos(Usuario u){return todos.stream().filter(e->e.getUsuario().getIdUsuario().equals(u.getIdUsuario())&&e.getStatus()==StatusEmprestimo.ATIVO).count();}Emprestimo emp(int id){return todos.stream().filter(e->e.getIdEmprestimo()==id).findFirst().orElseThrow(()->err(404,"EmprÃ©stimo #"+id+" nÃ£o encontrado"));}
 Map<String,Object> view(Object o,String href){try{Map<String,Object>m=new com.fasterxml.jackson.databind.ObjectMapper().convertValue(o,Map.class);m.put("href","http://"+System.getenv().getOrDefault("PUBLIC_HOST","localhost")+":"+System.getProperty("server.port","8080")+href);if(o instanceof Usuario)m.remove("senha");return m;}catch(Exception e){throw new RuntimeException(e);}}
 static String sha(String x){try{return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(Objects.toString(x,"").getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(Exception e){throw new RuntimeException(e);}}
}
@JsonIgnoreProperties(ignoreUnknown=true) class Grupo {final Map<String,String>m=new ConcurrentHashMap<>();final ExecutorService pool=Executors.newCachedThreadPool();final java.net.http.HttpClient client=java.net.http.HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(4)).build();int enviar(Notificacao n){List<Map.Entry<String,String>>t=new ArrayList<>(m.entrySet());for(var e:t)pool.submit(()->{try{String json=new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(n);var request=java.net.http.HttpRequest.newBuilder(URI.create(e.getValue())).timeout(java.time.Duration.ofSeconds(4)).header("Content-Type","application/json").POST(java.net.http.HttpRequest.BodyPublishers.ofString(json)).build();var response=client.send(request,java.net.http.HttpResponse.BodyHandlers.discarding());if(response.statusCode()<200||response.statusCode()>=300)m.remove(e.getKey());}catch(Exception ex){m.remove(e.getKey());}});return t.size();}}
@JsonTypeInfo(use=JsonTypeInfo.Id.NAME,include=JsonTypeInfo.As.EXISTING_PROPERTY,property="tipo",visible=true) @JsonSubTypes({@JsonSubTypes.Type(value=Aluno.class,name="ALUNO"),@JsonSubTypes.Type(value=Professor.class,name="PROFESSOR"),@JsonSubTypes.Type(value=Bibliotecario.class,name="BIBLIOTECARIO")})
abstract class Usuario {Integer idUsuario;String nome,login,senha,email;@JsonProperty("tipo") abstract String getTipo();@JsonIgnore abstract int getLimiteEmprestimos();@JsonIgnore abstract int getPrazoDias();public Integer getIdUsuario(){return idUsuario;}public void setIdUsuario(Integer x){idUsuario=x;}public String getNome(){return nome;}public void setNome(String x){nome=x;}public String getLogin(){return login;}public void setLogin(String x){login=x;}@JsonProperty(access=JsonProperty.Access.WRITE_ONLY)public String getSenha(){return senha;}public void setSenha(String x){senha=x;}public String getEmail(){return email;}public void setEmail(String x){email=x;}}
class Aluno extends Usuario {String matricula,curso;public Aluno(){}Aluno(Integer i,String n,String l,String s,String e,String m,String c){idUsuario=i;nome=n;login=l;senha=s;email=e;matricula=m;curso=c;}String getTipo(){return "ALUNO";}int getLimiteEmprestimos(){return 3;}int getPrazoDias(){return 14;}public String getMatricula(){return matricula;}public String getCurso(){return curso;}}
class Professor extends Usuario {String departamento;public Professor(){}Professor(Integer i,String n,String l,String s,String e,String d){idUsuario=i;nome=n;login=l;senha=s;email=e;departamento=d;}String getTipo(){return "PROFESSOR";}int getLimiteEmprestimos(){return 5;}int getPrazoDias(){return 30;}public String getDepartamento(){return departamento;}}
class Bibliotecario extends Usuario {String matriculaFuncional;public Bibliotecario(){}Bibliotecario(Integer i,String n,String l,String s,String e,String m){idUsuario=i;nome=n;login=l;senha=s;email=e;matriculaFuncional=m;}String getTipo(){return "BIBLIOTECARIO";}int getLimiteEmprestimos(){return 0;}int getPrazoDias(){return 0;}public String getMatriculaFuncional(){return matriculaFuncional;}}
class Autor {Integer idAutor;String nome,nacionalidade;public Autor(){}Autor(String n,String x){nome=n;nacionalidade=x;}public Integer getIdAutor(){return idAutor;}public void setIdAutor(Integer x){idAutor=x;}public String getNome(){return nome;}public void setNome(String x){nome=x;}public String getNacionalidade(){return nacionalidade;}public void setNacionalidade(String x){nacionalidade=x;}public String toString(){return nome;}}
class Livro {Integer idLivro,anoPublicacao;String titulo,descricao;Autor autor;int exemplaresTotal,exemplaresDisponiveis;public Livro(){}Livro(String t,String d,Integer a,Autor au,int x){titulo=t;descricao=d;anoPublicacao=a;autor=au;exemplaresTotal=x;exemplaresDisponiveis=x;}synchronized boolean emprestar(){if(exemplaresDisponiveis<=0)return false;exemplaresDisponiveis--;return true;}synchronized void devolver(){if(exemplaresDisponiveis<exemplaresTotal)exemplaresDisponiveis++;}public Integer getIdLivro(){return idLivro;}public void setIdLivro(Integer x){idLivro=x;}public String getTitulo(){return titulo;}public void setTitulo(String x){titulo=x;}public String getDescricao(){return descricao;}public void setDescricao(String x){descricao=x;}public Integer getAnoPublicacao(){return anoPublicacao;}public void setAnoPublicacao(Integer x){anoPublicacao=x;}public Autor getAutor(){return autor;}public void setAutor(Autor x){autor=x;}public int getExemplaresTotal(){return exemplaresTotal;}public void setExemplaresTotal(int x){exemplaresTotal=x;}public int getExemplaresDisponiveis(){return exemplaresDisponiveis;}public void setExemplaresDisponiveis(int x){exemplaresDisponiveis=x;}}
enum StatusEmprestimo { ATIVO, DEVOLVIDO } enum TipoNotificacao { NOTIFICACAO, ALERTA, ATUALIZACAO }
class Emprestimo {Integer idEmprestimo;Usuario usuario;Livro livro;String dataEmprestimo,dataPrevistaDevolucao,dataDevolucao;StatusEmprestimo status;public Emprestimo(){}Emprestimo(Integer i,Usuario u,Livro l){idEmprestimo=i;usuario=u;livro=l;var hoje=java.time.LocalDate.now();dataEmprestimo=hoje.toString();dataPrevistaDevolucao=hoje.plusDays(u.getPrazoDias()).toString();status=StatusEmprestimo.ATIVO;}void registrarDevolucao(){dataDevolucao=java.time.LocalDate.now().toString();status=StatusEmprestimo.DEVOLVIDO;}public Integer getIdEmprestimo(){return idEmprestimo;}public Usuario getUsuario(){return usuario;}public Livro getLivro(){return livro;}public String getDataEmprestimo(){return dataEmprestimo;}public String getDataPrevistaDevolucao(){return dataPrevistaDevolucao;}public String getDataDevolucao(){return dataDevolucao;}public StatusEmprestimo getStatus(){return status;}}
class Notificacao {TipoNotificacao tipo;String mensagem;long timestamp;public Notificacao(){}Notificacao(TipoNotificacao t,String m){tipo=t;mensagem=m;timestamp=System.currentTimeMillis();}public TipoNotificacao getTipo(){return tipo;}public void setTipo(TipoNotificacao x){tipo=x;}public String getMensagem(){return mensagem;}public void setMensagem(String x){mensagem=x;}public long getTimestamp(){return timestamp;}public void setTimestamp(long x){timestamp=x;}}



class Util { static ResponseStatusException err(int status,String msg){return new ResponseStatusException(HttpStatus.valueOf(status),msg);} }

