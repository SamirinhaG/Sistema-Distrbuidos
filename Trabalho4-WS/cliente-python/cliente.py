import argparse, threading, time, uuid, sys
from datetime import datetime
import requests
from flask import Flask, request, jsonify
from werkzeug.serving import make_server

app=Flask(__name__)
notificacao_recebida=threading.Event()
@app.post('/callback')
def callback():
    n=request.get_json(force=True); print(f"\n>>> [{n.get('tipo')}] {n.get('mensagem')}\n> ",flush=True); notificacao_recebida.set(); return '',204

class Cliente:
    def __init__(self, base): self.base=base.rstrip('/'); self.s=requests.Session(); self.token=None; self.role=None
    def doOperation(self, ref, methodId, args=None):
        rid=str(uuid.uuid4()); headers={'X-Request-Id':rid}
        if self.token: headers['Authorization']='Bearer '+self.token
        r=self.s.request(methodId.split()[0],self.base+ref,headers=headers,json=args,timeout=8)
        print(f'[HTTP {rid}] {methodId} -> {r.status_code}',flush=True)
        if not r.ok: raise RuntimeError(r.json().get('erro',r.text))
        return r.json() if r.content else None
    def login(self,l,p):
        x=self.doOperation('/sessoes','POST autenticar',{'login':l,'senha':p}); self.token=x['token']; self.role=x['usuario']['tipo']; return x
    def smoke(self, addr, port):
        login='py-smoke-'+str(uuid.uuid4())[:8]
        self.doOperation('/usuarios','POST cadastrarUsuario',{'tipo':'ALUNO','nome':'Python Smoke','login':login,'senha':'123','email':'py@local','matricula':'1','curso':'SI'})
        self.login(login,'123'); books=self.doOperation('/livros','GET listarLivros'); e=self.doOperation('/emprestimos','POST emprestarLivro',{'idLivro':books[0]['idLivro']})
        self.doOperation('/emprestimos/'+str(e['idEmprestimo'])+'/devolucao','POST devolverLivro'); self.doOperation('/emprestimos','GET listarMeusEmprestimos')
        self.doOperation('/grupo/membros/me','PUT joinGroup',{'callbackUrl':f'http://{addr}:{port}/callback'})
        admin=self.__class__(self.base); admin.login('admin','admin123'); admin.doOperation('/grupo/notificacoes','POST enviarNotificacao',{'tipo':'NOTIFICACAO','mensagem':'Smoke Python'})
        if not notificacao_recebida.wait(4): raise RuntimeError('Webhook não foi recebido')
        self.doOperation('/grupo/membros/me','DELETE leaveGroup'); print('SMOKE OK')

def main():
    p=argparse.ArgumentParser();p.add_argument('--servidor',default='http://127.0.0.1:8080');p.add_argument('--meu-endereco',default='127.0.0.1');p.add_argument('--porta-callback',type=int,default=12000);p.add_argument('--smoke',action='store_true');a=p.parse_args()
    port=a.porta_callback
    while True:
        try: server=make_server('0.0.0.0',port,app,threaded=True); break
        except OSError: port+=1
    threading.Thread(target=server.serve_forever,daemon=True).start()
    c=Cliente(a.servidor); time.sleep(.3)
    if a.smoke:
        try:c.smoke(a.meu_endereco,port)
        except Exception as e:print('SMOKE FALHOU:',e,file=sys.stderr);sys.exit(1)
        return
    while True:
        op=input('\n1 Entrar  2 Cadastrar  0 Sair\n> ')
        if op=='0':return
        try:
            if op=='2':
                tipo=input('1 Aluno / 2 Professor: '); d={'tipo':'PROFESSOR' if tipo=='2' else 'ALUNO','nome':input('Nome: '),'login':input('Login: '),'senha':input('Senha: '),'email':input('Email: ')};d.update({'departamento':input('Departamento: ')} if tipo=='2' else {'matricula':input('Matrícula: '),'curso':input('Curso: ')});c.doOperation('/usuarios','POST cadastrarUsuario',d)
            if op=='1':c.login(input('Login: '),input('Senha: '));break
        except Exception as e:print('Erro:',e)
    while True:
        print('\n1 Livros 2 Emprestar 3 Devolver 4 Meus empréstimos 5 Entrar grupo 6 Sair grupo'+(' 7 Cadastrar livro 8 Notificar grupo' if c.role=='BIBLIOTECARIO' else '')+' 0 Sair')
        op=input('> ')
        try:
            if op=='0':return
            if op=='1':print(c.doOperation('/livros','GET listarLivros'))
            if op=='2':print(c.doOperation('/emprestimos','POST emprestarLivro',{'idLivro':int(input('Id livro: '))}))
            if op=='3':print(c.doOperation('/emprestimos/'+input('Id empréstimo: ')+'/devolucao','POST devolverLivro'))
            if op=='4':print(c.doOperation('/emprestimos','GET listarMeusEmprestimos'))
            if op=='5':print(c.doOperation('/grupo/membros/me','PUT joinGroup',{'callbackUrl':f'http://{a.meu_endereco}:{port}/callback'}))
            if op=='6':print(c.doOperation('/grupo/membros/me','DELETE leaveGroup'))
            if op=='7' and c.role=='BIBLIOTECARIO':
                book={'titulo':input('Título: '),'descricao':input('Descrição: '),'anoPublicacao':int(input('Ano: ')),'autor':{'nome':input('Autor: '),'nacionalidade':input('Nacionalidade: ')},'exemplaresTotal':int(input('Exemplares: '))};print(c.doOperation('/livros','POST cadastrarLivro',book))
            if op=='8' and c.role=='BIBLIOTECARIO':print(c.doOperation('/grupo/notificacoes','POST enviarNotificacao',{'tipo':input('Tipo (NOTIFICACAO/ALERTA/ATUALIZACAO): '),'mensagem':input('Mensagem: ')}))
        except Exception as e:print('Erro:',e)
if __name__=='__main__':main()
