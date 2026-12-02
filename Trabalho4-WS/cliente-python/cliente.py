"""Cliente de terminal da biblioteca REST."""

import argparse
import sys
import threading
import time
import uuid

import requests
from flask import Flask, request
from werkzeug.serving import make_server

app = Flask(__name__)
notificacao_recebida = threading.Event()
LARGURA = 52

@app.post("/callback")
def receber_notificacao():
    notificacao = request.get_json(force=True)
    tipo = notificacao.get("tipo", "NOTIFICACAO")
    mensagem = notificacao.get("mensagem", "")

    print(f"\n{'-' * LARGURA}\nNOTIFICACAO RECEBIDA | {tipo}\n{mensagem}\n{'-' * LARGURA}\n> ", flush=True)
    notificacao_recebida.set()
    return "", 204

class ClienteBiblioteca:
    def __init__(self, servidor):
        self.servidor = servidor.rstrip("/")
        self.http = requests.Session()
        self.token = None
        self.tipo_usuario = None
        self.login = None

    def do_operation(self, referencia, metodo_id, argumentos=None):
        metodo = metodo_id.split()[0]
        request_id = str(uuid.uuid4())
        headers = {"X-Request-Id": request_id}

        if self.token:
            headers["Authorization"] = f"Bearer {self.token}"

        resposta = self.http.request(
            metodo,
            self.servidor + referencia,
            headers=headers,
            json=argumentos,
            timeout=8,
        )
        print(f"  HTTP {request_id[:8]} | {metodo_id} | {resposta.status_code}", flush=True)

        if not resposta.ok:
            try:
                mensagem = resposta.json().get("erro", resposta.text)
            except ValueError:
                mensagem = resposta.text
            raise RuntimeError(mensagem)

        if not resposta.content:
            return None
        return resposta.json()

    def autenticar(self, login, senha):
        sessao = self.do_operation(
            "/sessoes",
            "POST autenticar",
            {"login": login, "senha": senha},
        )
        self.token = sessao["token"]
        self.tipo_usuario = sessao["usuario"]["tipo"]
        self.login = sessao["usuario"]["login"]
        return sessao

    def executar_smoke(self, endereco, porta_callback):
        login = f"py-smoke-{uuid.uuid4().hex[:8]}"
        usuario = {
            "tipo": "ALUNO",
            "nome": "Python Smoke",
            "login": login,
            "senha": "123",
            "email": "py@local",
            "matricula": "1",
            "curso": "SI",
        }
        self.do_operation("/usuarios", "POST cadastrarUsuario", usuario)
        self.autenticar(login, "123")
        imprimir_cabecalho(self)

        livros = self.do_operation("/livros", "GET listarLivros")
        emprestimo = self.do_operation(
            "/emprestimos",
            "POST emprestarLivro",
            {"idLivro": livros[0]["idLivro"]},
        )
        id_emprestimo = emprestimo["idEmprestimo"]
        self.do_operation(
            f"/emprestimos/{id_emprestimo}/devolucao",
            "POST devolverLivro",
        )
        self.do_operation("/emprestimos", "GET listarMeusEmprestimos")

        callback_url = f"http://{endereco}:{porta_callback}/callback"
        self.do_operation(
            "/grupo/membros/me",
            "PUT joinGroup",
            {"callbackUrl": callback_url},
        )

        administrador = ClienteBiblioteca(self.servidor)
        administrador.autenticar("admin", "admin123")
        administrador.do_operation(
            "/grupo/notificacoes",
            "POST enviarNotificacao",
            {"tipo": "NOTIFICACAO", "mensagem": "Smoke Python"},
        )

        if not notificacao_recebida.wait(timeout=4):
            raise RuntimeError("Webhook nao foi recebido")

        self.do_operation("/grupo/membros/me", "DELETE leaveGroup")
        print("SMOKE OK")


def iniciar_callback(porta_inicial):
    porta = porta_inicial
    while True:
        try:
            servidor = make_server("0.0.0.0", porta, app, threaded=True)
            break
        except OSError:
            porta += 1

    thread = threading.Thread(target=servidor.serve_forever, daemon=True)
    thread.start()
    return servidor, porta


def cadastrar_usuario(cliente):
    tipo = input("Tipo (1 Aluno / 2 Professor): ")
    dados = {
        "tipo": "PROFESSOR" if tipo == "2" else "ALUNO",
        "nome": input("Nome: "),
        "login": input("Login: "),
        "senha": input("Senha: "),
        "email": input("E-mail: "),
    }

    if tipo == "2":
        dados["departamento"] = input("Departamento: ")
    else:
        dados["matricula"] = input("Matricula: ")
        dados["curso"] = input("Curso: ")

    cliente.do_operation("/usuarios", "POST cadastrarUsuario", dados)
    print("\nCadastro realizado. Entre com seu login.")


def imprimir_cabecalho(cliente):
    print("\n" + "=" * LARGURA)
    print("BIBLIOTECA REST - CLIENTE DE TERMINAL")
    print("=" * LARGURA)
    usuario = cliente.login or "nao autenticado"
    print(f"API: {cliente.servidor} | usuario: {usuario}")
    print("=" * LARGURA)


def imprimir_livros(livros):
    print("\nLIVROS DISPONIVEIS")
    print("-" * LARGURA)
    if not livros:
        print("Nenhum livro cadastrado.")
        return
    for livro in livros:
        autor = livro.get("autor", {}).get("nome", "Autor desconhecido")
        print(
            f"{livro['idLivro']:>3}. {livro['titulo']}\n"
            f"     Autor: {autor} | Exemplares: "
            f"{livro['exemplaresDisponiveis']}/{livro['exemplaresTotal']}"
        )


def imprimir_emprestimos(emprestimos):
    print("\nMEUS EMPRESTIMOS")
    print("-" * LARGURA)
    if not emprestimos:
        print("Voce nao possui emprestimos.")
        return
    for item in emprestimos:
        livro = item.get("livro", {}).get("titulo", "Livro")
        print(
            f"{item['idEmprestimo']:>3}. {livro} | {item['status']} | "
            f"Devolucao prevista: {item.get('dataPrevistaDevolucao', '-')}"
        )


def imprimir_menu(cliente):
    print("\nOPCOES")
    print("1. Listar livros")
    print("2. Solicitar emprestimo")
    print("3. Listar emprestimos")
    print("4. Devolver livro")
    print("5. Inscrever-se no grupo HTTP")
    print("6. Cancelar inscricao HTTP")
    if cliente.tipo_usuario == "BIBLIOTECARIO":
        print("7. Cadastrar livro")
        print("8. Publicar notificacao")
    print("0. Sair")


def menu_autenticacao(cliente):
    imprimir_cabecalho(cliente)
    while True:
        print("\nOPCOES")
        print("1. Entrar")
        print("2. Cadastrar-se")
        print("0. Sair")
        opcao = input("Opcao: ").strip()
        try:
            if opcao == "0":
                return False
            if opcao == "1":
                sessao = cliente.autenticar(
                    input("Login: "),
                    input("Senha: "),
                )
                print(
                    f"Bem-vindo, {sessao['usuario']['nome']} "
                    f"[{cliente.tipo_usuario}]"
                )
                imprimir_cabecalho(cliente)
                return True
            if opcao == "2":
                cadastrar_usuario(cliente)
        except Exception as erro:
            print(f"\nERRO: {erro}")


def cadastrar_livro(cliente):
    livro = {
        "titulo": input("Titulo: "),
        "descricao": input("Descricao: "),
        "anoPublicacao": int(input("Ano de publicacao: ")),
        "autor": {
            "nome": input("Autor: "),
            "nacionalidade": input("Nacionalidade: "),
        },
        "exemplaresTotal": int(input("Exemplares: ")),
    }
    resultado = cliente.do_operation("/livros", "POST cadastrarLivro", livro)
    print(resultado)


def enviar_notificacao(cliente):
    notificacao = {
        "tipo": input("Tipo (NOTIFICACAO/ALERTA/ATUALIZACAO): "),
        "mensagem": input("Mensagem: "),
    }
    resultado = cliente.do_operation(
        "/grupo/notificacoes",
        "POST enviarNotificacao",
        notificacao,
    )
    print(f"Notificacao enviada a {resultado['destinatarios']} membro(s).")


def executar_menu(cliente, endereco, porta_callback):
    if not menu_autenticacao(cliente):
        return

    while True:
        imprimir_menu(cliente)
        opcao = input("Opcao: ").strip()

        try:
            if opcao == "0":
                return
            if opcao == "1":
                imprimir_livros(cliente.do_operation("/livros", "GET listarLivros"))
            elif opcao == "2":
                id_livro = int(input("Id do livro: "))
                resultado = cliente.do_operation(
                    "/emprestimos", "POST emprestarLivro", {"idLivro": id_livro}
                )
                print(
                    f"\nEmprestimo #{resultado['idEmprestimo']} registrado. "
                    f"Devolucao prevista: {resultado['dataPrevistaDevolucao']}"
                )
            elif opcao == "3":
                imprimir_emprestimos(
                    cliente.do_operation("/emprestimos", "GET listarMeusEmprestimos")
                )
            elif opcao == "4":
                id_emprestimo = input("Id do emprestimo: ")
                cliente.do_operation(
                    f"/emprestimos/{id_emprestimo}/devolucao",
                    "POST devolverLivro",
                )
                print("Devolucao registrada.")
            elif opcao == "5":
                callback_url = f"http://{endereco}:{porta_callback}/callback"
                resposta = cliente.do_operation(
                    "/grupo/membros/me", "PUT joinGroup", {"callbackUrl": callback_url}
                )
                print(f"\nInscricao realizada. Membros no grupo: {resposta['membros']}.")
            elif opcao == "6":
                resposta = cliente.do_operation("/grupo/membros/me", "DELETE leaveGroup")
                mensagem = "Inscricao cancelada." if resposta["removido"] else "Voce nao estava inscrito."
                print(f"\n{mensagem}")
            elif opcao == "7" and cliente.tipo_usuario == "BIBLIOTECARIO":
                cadastrar_livro(cliente)
            elif opcao == "8" and cliente.tipo_usuario == "BIBLIOTECARIO":
                enviar_notificacao(cliente)
            else:
                print("Opcao invalida.")
        except (ValueError, RuntimeError) as erro:
            print(f"\nERRO: {erro}")


def main():
    parser = argparse.ArgumentParser(description="Cliente de terminal da biblioteca")
    parser.add_argument("--servidor", default="http://127.0.0.1:8080")
    parser.add_argument("--meu-endereco", default="127.0.0.1")
    parser.add_argument("--porta-callback", type=int, default=12000)
    parser.add_argument("--smoke", action="store_true")
    argumentos = parser.parse_args()

    servidor_callback, porta_callback = iniciar_callback(
        argumentos.porta_callback
    )
    print(
        "Callback disponivel em "
        f"http://{argumentos.meu_endereco}:{porta_callback}/callback"
    )

    cliente = ClienteBiblioteca(argumentos.servidor)
    time.sleep(0.2)

    try:
        if argumentos.smoke:
            cliente.executar_smoke(argumentos.meu_endereco, porta_callback)
        else:
            executar_menu(
                cliente,
                argumentos.meu_endereco,
                porta_callback,
            )
    except Exception as erro:
        print(f"Falha: {erro}", file=sys.stderr)
        sys.exit(1)
    finally:
        servidor_callback.shutdown()


if __name__ == "__main__":
    main()
