package ws.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.EXISTING_PROPERTY,
    property = "tipo",
    visible = true)
@JsonSubTypes({
  @JsonSubTypes.Type(value = Aluno.class, name = "ALUNO"),
  @JsonSubTypes.Type(value = Professor.class, name = "PROFESSOR"),
  @JsonSubTypes.Type(value = Bibliotecario.class, name = "BIBLIOTECARIO")
})
public abstract class Usuario {
  Integer idUsuario;
  String nome, login, senha, email;

  @JsonProperty("tipo")
  public abstract String getTipo();

  @JsonIgnore
  public abstract int getLimiteEmprestimos();

  @JsonIgnore
  public abstract int getPrazoDias();

  public Integer getIdUsuario() {
    return idUsuario;
  }

  public void setIdUsuario(Integer x) {
    idUsuario = x;
  }

  public String getNome() {
    return nome;
  }

  public void setNome(String x) {
    nome = x;
  }

  public String getLogin() {
    return login;
  }

  public void setLogin(String x) {
    login = x;
  }

  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  public String getSenha() {
    return senha;
  }

  public void setSenha(String x) {
    senha = x;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String x) {
    email = x;
  }
}
