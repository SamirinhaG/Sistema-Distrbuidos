const express = require('express');
const readline = require('readline');
const crypto = require('crypto');

const argumentos = process.argv.slice(2);

function opcao(nome, valorPadrao) {
  const indice = argumentos.indexOf(nome);
  return indice < 0 ? valorPadrao : argumentos[indice + 1];
}

const servidor = opcao('--servidor', 'http://127.0.0.1:8080');
const meuEndereco = opcao('--meu-endereco', '127.0.0.1');
const portaInicial = Number(opcao('--porta-callback', '13000'));
const app = express();
app.use(express.json());

let token = null;
let tipoUsuario = null;
let notificacaoRecebida = false;
let portaCallback = portaInicial;

app.post('/callback', (req, res) => {
  notificacaoRecebida = true;
  console.log(`\n>>> [${req.body.tipo}] ${req.body.mensagem}\n> `);
  res.sendStatus(204);
});

function iniciarCallback(porta) {
  return new Promise((resolve, reject) => {
    const servidorCallback = app.listen(porta, '0.0.0.0');

    servidorCallback.once('listening', () => {
      const portaReal = servidorCallback.address().port;
      console.log(
        `Callback disponivel em http://${meuEndereco}:${portaReal}/callback`,
      );
      resolve({ servidorCallback, porta: portaReal });
    });

    servidorCallback.once('error', (erro) => {
      servidorCallback.close();

      if (erro.code === 'EADDRINUSE') {
        iniciarCallback(porta + 1).then(resolve).catch(reject);
      } else {
        reject(erro);
      }
    });
  });
}

async function doOperation(referencia, methodId, argumentosMetodo) {
  const metodo = methodId.split(' ')[0];
  const requestId = crypto.randomUUID();
  const headers = {
    'Content-Type': 'application/json',
    'X-Request-Id': requestId,
  };

  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const opcoes = { method: metodo, headers };
  if (argumentosMetodo !== undefined) {
    opcoes.body = JSON.stringify(argumentosMetodo);
  }

  const resposta = await fetch(servidor + referencia, opcoes);
  console.log(`[HTTP ${requestId}] ${methodId} -> ${resposta.status}`);

  const dados = await resposta.json().catch(() => null);
  if (!resposta.ok) {
    throw new Error(dados?.erro || `HTTP ${resposta.status}`);
  }
  return dados;
}

async function autenticar(login, senha) {
  const sessao = await doOperation(
    '/sessoes',
    'POST autenticar',
    { login, senha },
  );
  token = sessao.token;
  tipoUsuario = sessao.usuario.tipo;
  return sessao;
}

async function executarSmoke(portaCallback) {
  const login = `node-smoke-${crypto.randomUUID().slice(0, 8)}`;
  const usuario = {
    tipo: 'ALUNO',
    nome: 'Node Smoke',
    login,
    senha: '123',
    email: 'node@local',
    matricula: '2',
    curso: 'SI',
  };
  await doOperation('/usuarios', 'POST cadastrarUsuario', usuario);
  await autenticar(login, '123');

  const livros = await doOperation('/livros', 'GET listarLivros');
  const emprestimo = await doOperation(
    '/emprestimos',
    'POST emprestarLivro',
    { idLivro: livros[0].idLivro },
  );
  await doOperation(
    `/emprestimos/${emprestimo.idEmprestimo}/devolucao`,
    'POST devolverLivro',
  );
  await doOperation('/emprestimos', 'GET listarMeusEmprestimos');

  const callbackUrl = `http://${meuEndereco}:${portaCallback}/callback`;
  await doOperation(
    '/grupo/membros/me',
    'PUT joinGroup',
    { callbackUrl },
  );

  token = null;
  await autenticar('admin', 'admin123');
  await doOperation(
    '/grupo/notificacoes',
    'POST enviarNotificacao',
    { tipo: 'NOTIFICACAO', mensagem: 'Smoke Node' },
  );

  for (let tentativa = 0; tentativa < 40 && !notificacaoRecebida; tentativa++) {
    await new Promise((resolve) => setTimeout(resolve, 100));
  }
  if (!notificacaoRecebida) {
    throw new Error('Webhook nao foi recebido');
  }

  token = null;
  await autenticar(login, '123');
  await doOperation('/grupo/membros/me', 'DELETE leaveGroup');
  console.log('SMOKE OK');
}

function perguntar(rl, texto) {
  return new Promise((resolve) => rl.question(texto, resolve));
}

async function cadastrarUsuario(rl) {
  const tipo = await perguntar(rl, 'Tipo (1 Aluno / 2 Professor): ');
  const usuario = {
    tipo: tipo === '2' ? 'PROFESSOR' : 'ALUNO',
    nome: await perguntar(rl, 'Nome: '),
    login: await perguntar(rl, 'Login: '),
    senha: await perguntar(rl, 'Senha: '),
    email: await perguntar(rl, 'E-mail: '),
  };

  if (tipo === '2') {
    usuario.departamento = await perguntar(rl, 'Departamento: ');
  } else {
    usuario.matricula = await perguntar(rl, 'Matricula: ');
    usuario.curso = await perguntar(rl, 'Curso: ');
  }

  await doOperation('/usuarios', 'POST cadastrarUsuario', usuario);
}

async function executarMenu() {
  const rl = readline.createInterface({ input: process.stdin, output: process.stdout });
  let autenticado = false;

  while (!autenticado) {
    const opcao = await perguntar(rl, '\n1 Entrar  2 Cadastrar  0 Sair\n> ');
    try {
      if (opcao === '0') {
        rl.close();
        return;
      }
      if (opcao === '2') {
        await cadastrarUsuario(rl);
      } else if (opcao === '1') {
        const login = await perguntar(rl, 'Login: ');
        const senha = await perguntar(rl, 'Senha: ');
        const sessao = await autenticar(login, senha);
        console.log(`Bem-vindo, ${sessao.usuario.nome} [${tipoUsuario}]`);
        autenticado = true;
      }
    } catch (erro) {
      console.log(`Erro: ${erro.message}`);
    }
  }

  while (true) {
    let menu = '\n1 Livros  2 Emprestar  3 Devolver  4 Meus emprestimos';
    menu += '\n5 Entrar no grupo  6 Sair do grupo';
    if (tipoUsuario === 'BIBLIOTECARIO') {
      menu += '\n7 Cadastrar livro  8 Notificar grupo';
    }
    const opcao = await perguntar(rl, `${menu}\n0 Sair\n> `);

    try {
      if (opcao === '0') {
        rl.close();
        return;
      }
      if (opcao === '1') {
        console.log(await doOperation('/livros', 'GET listarLivros'));
      } else if (opcao === '2') {
        const idLivro = Number(await perguntar(rl, 'Id do livro: '));
        console.log(await doOperation('/emprestimos', 'POST emprestarLivro', { idLivro }));
      } else if (opcao === '3') {
        const id = await perguntar(rl, 'Id do emprestimo: ');
        console.log(await doOperation(`/emprestimos/${id}/devolucao`, 'POST devolverLivro'));
      } else if (opcao === '4') {
        console.log(await doOperation('/emprestimos', 'GET listarMeusEmprestimos'));
      } else if (opcao === '5') {
        const callbackUrl = `http://${meuEndereco}:${portaCallback}/callback`;
        console.log(await doOperation('/grupo/membros/me', 'PUT joinGroup', { callbackUrl }));
      } else if (opcao === '6') {
        console.log(await doOperation('/grupo/membros/me', 'DELETE leaveGroup'));
      } else if (opcao === '7' && tipoUsuario === 'BIBLIOTECARIO') {
        await cadastrarLivro(rl);
      } else if (opcao === '8' && tipoUsuario === 'BIBLIOTECARIO') {
        await enviarNotificacao(rl);
      } else {
        console.log('Opcao invalida.');
      }
    } catch (erro) {
      console.log(`Erro: ${erro.message}`);
    }
  }
}

async function cadastrarLivro(rl) {
  const livro = {
    titulo: await perguntar(rl, 'Titulo: '),
    descricao: await perguntar(rl, 'Descricao: '),
    anoPublicacao: Number(await perguntar(rl, 'Ano de publicacao: ')),
    autor: {
      nome: await perguntar(rl, 'Autor: '),
      nacionalidade: await perguntar(rl, 'Nacionalidade: '),
    },
    exemplaresTotal: Number(await perguntar(rl, 'Exemplares: ')),
  };
  console.log(await doOperation('/livros', 'POST cadastrarLivro', livro));
}

async function enviarNotificacao(rl) {
  const notificacao = {
    tipo: await perguntar(rl, 'Tipo: '),
    mensagem: await perguntar(rl, 'Mensagem: '),
  };
  console.log(
    await doOperation('/grupo/notificacoes', 'POST enviarNotificacao', notificacao),
  );
}

async function main() {
  const callback = await iniciarCallback(portaInicial);
  const servidorCallback = callback.servidorCallback;
  portaCallback = callback.porta;
  try {
    if (argumentos.includes('--smoke')) {
      await executarSmoke(portaCallback);
    } else {
      await executarMenu();
    }
  } catch (erro) {
    console.error(`Falha: ${erro.message}`);
    process.exitCode = 1;
  } finally {
    servidorCallback.close();
  }
}

main();
