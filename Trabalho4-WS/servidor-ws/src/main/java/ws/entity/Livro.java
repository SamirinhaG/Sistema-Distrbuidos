package ws.entity;

public class Livro {
  Integer idLivro, anoPublicacao;
  String titulo, descricao;
  Autor autor;
  int exemplaresTotal, exemplaresDisponiveis;

  public Livro() {}

  public Livro(String t, String d, Integer a, Autor au, int x) {
    titulo = t;
    descricao = d;
    anoPublicacao = a;
    autor = au;
    exemplaresTotal = x;
    exemplaresDisponiveis = x;
  }

  public synchronized boolean emprestar() {
    if (exemplaresDisponiveis <= 0) return false;
    exemplaresDisponiveis--;
    return true;
  }

  public synchronized void devolver() {
    if (exemplaresDisponiveis < exemplaresTotal) exemplaresDisponiveis++;
  }

  public Integer getIdLivro() {
    return idLivro;
  }

  public void setIdLivro(Integer x) {
    idLivro = x;
  }

  public String getTitulo() {
    return titulo;
  }

  public void setTitulo(String x) {
    titulo = x;
  }

  public String getDescricao() {
    return descricao;
  }

  public void setDescricao(String x) {
    descricao = x;
  }

  public Integer getAnoPublicacao() {
    return anoPublicacao;
  }

  public void setAnoPublicacao(Integer x) {
    anoPublicacao = x;
  }

  public Autor getAutor() {
    return autor;
  }

  public void setAutor(Autor x) {
    autor = x;
  }

  public int getExemplaresTotal() {
    return exemplaresTotal;
  }

  public void setExemplaresTotal(int x) {
    exemplaresTotal = x;
  }

  public int getExemplaresDisponiveis() {
    return exemplaresDisponiveis;
  }

  public void setExemplaresDisponiveis(int x) {
    exemplaresDisponiveis = x;
  }
}
