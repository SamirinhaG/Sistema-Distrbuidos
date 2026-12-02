package ws;

class Autor {
  Integer idAutor;
  String nome, nacionalidade;

  public Autor() {}

  Autor(String n, String x) {
    nome = n;
    nacionalidade = x;
  }

  public Integer getIdAutor() {
    return idAutor;
  }

  public void setIdAutor(Integer x) {
    idAutor = x;
  }

  public String getNome() {
    return nome;
  }

  public void setNome(String x) {
    nome = x;
  }

  public String getNacionalidade() {
    return nacionalidade;
  }

  public void setNacionalidade(String x) {
    nacionalidade = x;
  }

  public String toString() {
    return nome;
  }
}
