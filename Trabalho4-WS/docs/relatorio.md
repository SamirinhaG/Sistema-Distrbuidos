# Relatório — Trabalho 4 (rascunho)

## Serviço e arquitetura

Biblioteca cliente-servidor para QXD0043, transportada por HTTP/JSON. Quatro objetos distribuídos: UsuarioService, LivroService, EmprestimoService e NotificacaoService; cada um é exposto por controller e mantém regras no domínio local. Os programas Python e Node são separados e possuem apenas contrato HTTP em comum.

```mermaid
flowchart LR
  P[CLI Python] -->|HTTP JSON| S[Spring MVC / Dispatcher]
  N[CLI Node] -->|HTTP JSON| S
  S --> U[UsuarioService]
  S --> L[LivroService]
  S --> E[EmprestimoService]
  S --> G[NotificacaoService / Grupo]
  G -->|POST webhook concorrente| P
  G -->|POST webhook concorrente| N
```

## Migração T2 → T4

| T2 | T4 |
|---|---|
| Mensagem do protocolo e despachante | Verbo/caminho HTTP, dispatcher Spring e `ResponseEntity` |
| `RemoteObjectRef` para serviços | Rotas e `href` de recurso |
| ProxyRemoto / `doOperation` | Função HTTP de cada cliente |
| CallbackCliente | Receptor webhook HTTP em segundo plano |
| Gson | Jackson e JSON com nomes de campo preservados |

## Endpoints

Consulte `openapi.yaml`: cadastro/login, consulta/cadastro de livros, empréstimo/devolução/listagem, associação ao grupo e publicação de notificações.

## Valores, referências e dados

Usuario, Livro, Autor e Notificacao são JSON passados por valor. O servidor desserializa cópias e não armazena instâncias vindas do cliente; senha nunca é serializada na resposta. Usuário polimórfico usa o discriminador `tipo`. ISO-8601 é usado nas datas. `href` identifica recurso no servidor; callback URL é a referência ao endpoint remoto do cliente, validada para HTTP/HTTPS. Notificações são postadas em pool concorrente com timeout do cliente HTTP; membro é removido em falha.

## Regras mantidas

4 entidades/serviços; agregações Emprestimo→Usuario/Livro e Livro→Autor; herança Aluno/Professor/Bibliotecario→Usuario. Tokens Bearer; hash SHA-256; cadastro público não cria bibliotecário; aluno/professor têm limites 3/5 e prazos 14/30 dias; bibliotecário não empresta. Autor reutilizado sem diferenciar caixa. Devolução valida dono e duplicidade. Alertas automáticos para novo livro, último exemplar e retorno à disponibilidade. Estado é concorrente/em memória.

## Checklist do enunciado

| Requisito | Atendimento |
|---|---|
| API cliente-servidor sem transporte proibido | Spring REST em `servidor-ws` |
| 3+ objetos distribuídos (entregar 4) | Quatro controllers/services |
| Serviço separado dos clientes | Pastas/projetos separados; contrato em OpenAPI |
| Modelo T2, entidades, agregações, extensão, métodos remotos | classes de domínio e rotas equivalentes |
| Passagem por valor e referência | Seção acima; `href` e callback |
| JSON | Jackson/OpenAPI |
| Dois clientes em linguagens distintas | Python e Node, terminal |
| Máquinas diferentes | README documenta IP, firewall e túnel bidirecional |
| Código, relatório e roteiro | Este arquivo e `roteiro-video.md`; vídeo/link ainda são tarefa de entrega |

## Verificação executada

Validation run 2026-12-02: `mvn test` passed (integration test covers 401/403, 404, duplicate login 409, active-loan limit, repeated return, and a fake webhook receiving all three automatic notification types). The server started on port 8080. Python and Node clients passed `--smoke` with confirmed callback delivery. `curl.exe` ran login, list, borrow, list-my-loans, and return. Build used JDK 25.0.4 with Java 17 target; JDK 17 was not installed for direct execution.
