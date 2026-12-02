# Mapeamento do protocolo

| Protocolo do Trabalho 2 | HTTP no Trabalho 4 |
|---|---|
| `messageType` | Verbo HTTP e status (POST/GET/PUT/DELETE; 200/201/202/4xx). O dispatcher Spring interpreta requisições e `ResponseEntity` constrói respostas; não há servidor HTTP implementado à mão. |
| `requestId` | `X-Request-Id`; clientes geram UUID e imprimem método, id e status. |
| `objectReference` | URI de recurso; respostas Livro/Empréstimo/Usuário têm `href` absoluto para operações subsequentes. |
| `methodId` | verbo + caminho, documentados como `operationId` em `openapi.yaml`. |
| `arguments` | JSON no corpo, path/query e cabeçalho Bearer para sessão. |
| `doOperation` | função em cada cliente que monta método, URL, JSON, token e id de correlação. |
| `getRequest` / `sendReply` | dispatcher Spring MVC e `ResponseEntity`; JSON é serializado pelo Jackson. |

Objetos enviados em JSON (usuário, livro, autor, notificação) são valores: desserialização cria cópias no servidor e as respostas são novas representações JSON. `senha` é de entrada e write-only. Recursos mantêm identidade por URI `href`, e o cliente pode invocar ações sobre o mesmo registro do servidor. O webhook informado no join é referência por URL ao receptor remoto do cliente; as notificações são POST concorrentes, e falha remove o membro. URLs aceitam somente HTTP/HTTPS.
