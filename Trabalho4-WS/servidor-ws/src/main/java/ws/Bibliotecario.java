package ws;

class Bibliotecario extends Usuario {
  String matriculaFuncional;

  public Bibliotecario() {}

  Bibliotecario(Integer i, String n, String l, String s, String e, String m) {
    idUsuario = i;
    nome = n;
    login = l;
    senha = s;
    email = e;
    matriculaFuncional = m;
  }

  String getTipo() {
    return "BIBLIOTECARIO";
  }

  int getLimiteEmprestimos() {
    return 0;
  }

  int getPrazoDias() {
    return 0;
  }

  public String getMatriculaFuncional() {
    return matriculaFuncional;
  }
}
