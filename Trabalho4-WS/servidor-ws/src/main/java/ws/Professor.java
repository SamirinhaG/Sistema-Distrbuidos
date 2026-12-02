package ws;

class Professor extends Usuario {
  String departamento;

  public Professor() {}

  Professor(Integer i, String n, String l, String s, String e, String d) {
    idUsuario = i;
    nome = n;
    login = l;
    senha = s;
    email = e;
    departamento = d;
  }

  String getTipo() {
    return "PROFESSOR";
  }

  int getLimiteEmprestimos() {
    return 5;
  }

  int getPrazoDias() {
    return 30;
  }

  public String getDepartamento() {
    return departamento;
  }
}
