package ws.entity;

public class Professor extends Usuario {
  String departamento;

  public Professor() {}

  public Professor(Integer i, String n, String l, String s, String e, String d) {
    idUsuario = i;
    nome = n;
    login = l;
    senha = s;
    email = e;
    departamento = d;
  }

  public String getTipo() {
    return "PROFESSOR";
  }

  public int getLimiteEmprestimos() {
    return 5;
  }

  public int getPrazoDias() {
    return 30;
  }

  public String getDepartamento() {
    return departamento;
  }
}
