# Roteiro (5–8 min)

1. Mostre a estrutura com servidor Java separado dos dois clientes CLI e destaque os quatro serviços HTTP.
2. Terminal A: `mvn spring-boot:run` em `servidor-ws`; informe IP local, porta 8080 e credenciais iniciais.
3. Terminal B e C: iniciar cliente Python e Node com `--servidor http://IP_A:8080 --meu-endereco IP_B` e IP_C.
4. Entrar como maria, listar livros, emprestar/devolver e exibir empréstimos; depois mostrar perfil professor e biblioteca.
5. Entrar no grupo no cliente B; autenticar admin no outro cliente e enviar notificação. Mostrar chegada enquanto o terminal aguarda.
6. Exibir `href` em recurso e correlacionar UUID `X-Request-Id`; explicar JSON por valor e URI/webhook como referências.
7. Encerrar com limitações: dados em memória e SHA-256 sem sal.
