package ws.entity;

public class Bibliotecario extends Usuario {
  String matriculaFuncional;

  public Bibliotecario() {}

  public Bibliotecario(Integer i, String n, String l, String s, String e, String m) {
    idUsuario = i;
    nome = n;
    login = l;
    senha = s;
    email = e;
    matriculaFuncional = m;
  }

  public String getTipo() {
    return "BIBLIOTECARIO";
  }

  public int getLimiteEmprestimos() {
    return 0;
  }

  public int getPrazoDias() {
    return 0;
  }

  public String getMatriculaFuncional() {
    return matriculaFuncional;
  }
}
