package ws;

class Aluno extends Usuario {
  String matricula, curso;

  public Aluno() {}

  Aluno(Integer i, String n, String l, String s, String e, String m, String c) {
    idUsuario = i;
    nome = n;
    login = l;
    senha = s;
    email = e;
    matricula = m;
    curso = c;
  }

  String getTipo() {
    return "ALUNO";
  }

  int getLimiteEmprestimos() {
    return 3;
  }

  int getPrazoDias() {
    return 14;
  }

  public String getMatricula() {
    return matricula;
  }

  public String getCurso() {
    return curso;
  }
}
