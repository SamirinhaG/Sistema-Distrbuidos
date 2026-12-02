package ws.entity;

public class Emprestimo {
  Integer idEmprestimo;
  Usuario usuario;
  Livro livro;
  String dataEmprestimo, dataPrevistaDevolucao, dataDevolucao;
  StatusEmprestimo status;

  public Emprestimo() {}

  public Emprestimo(Integer i, Usuario u, Livro l) {
    idEmprestimo = i;
    usuario = u;
    livro = l;
    var hoje = java.time.LocalDate.now();
    dataEmprestimo = hoje.toString();
    dataPrevistaDevolucao = hoje.plusDays(u.getPrazoDias()).toString();
    status = StatusEmprestimo.ATIVO;
  }

  public void registrarDevolucao() {
    dataDevolucao = java.time.LocalDate.now().toString();
    status = StatusEmprestimo.DEVOLVIDO;
  }

  public Integer getIdEmprestimo() {
    return idEmprestimo;
  }

  public Usuario getUsuario() {
    return usuario;
  }

  public Livro getLivro() {
    return livro;
  }

  public String getDataEmprestimo() {
    return dataEmprestimo;
  }

  public String getDataPrevistaDevolucao() {
    return dataPrevistaDevolucao;
  }

  public String getDataDevolucao() {
    return dataDevolucao;
  }

  public StatusEmprestimo getStatus() {
    return status;
  }
}
