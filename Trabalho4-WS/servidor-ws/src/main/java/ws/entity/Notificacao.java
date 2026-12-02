package ws.entity;

public class Notificacao {
  TipoNotificacao tipo;
  String mensagem;
  long timestamp;

  public Notificacao() {}

  public Notificacao(TipoNotificacao t, String m) {
    tipo = t;
    mensagem = m;
    timestamp = System.currentTimeMillis();
  }

  public TipoNotificacao getTipo() {
    return tipo;
  }

  public void setTipo(TipoNotificacao x) {
    tipo = x;
  }

  public String getMensagem() {
    return mensagem;
  }

  public void setMensagem(String x) {
    mensagem = x;
  }

  public long getTimestamp() {
    return timestamp;
  }

  public void setTimestamp(long x) {
    timestamp = x;
  }
}
