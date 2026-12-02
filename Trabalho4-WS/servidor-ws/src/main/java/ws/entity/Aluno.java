package ws.entity;

public class Aluno extends Usuario {
  String matricula, curso;

  public Aluno() {}

  public Aluno(Integer i, String n, String l, String s, String e, String m, String c) {
    idUsuario = i;
    nome = n;
    login = l;
    senha = s;
    email = e;
    matricula = m;
    curso = c;
  }

  public String getTipo() {
    return "ALUNO";
  }

  public int getLimiteEmprestimos() {
    return 3;
  }

  public int getPrazoDias() {
    return 14;
  }

  public String getMatricula() {
    return matricula;
  }

  public String getCurso() {
    return curso;
  }
}
