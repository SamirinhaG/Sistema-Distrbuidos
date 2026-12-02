# Trabalho 4 — Biblioteca REST

Serviço Java 17/Spring Boot separado dos clientes Python e Node. Uso integral pelo terminal; não há interface web.

## Organização do servidor

O código Java fica em `servidor-ws/src/main/java/ws/`:

- `controller/`: endpoints REST para usuários, livros, empréstimos e notificações.
- `entity/`: entidades e enums do domínio.
- `service/`: regras da biblioteca e entrega de notificações aos callbacks.
- `config/`: filtro de `X-Request-Id`, tratamento de erros e utilitário de status HTTP.
- `Api.java`: inicialização do Spring Boot e registro dos serviços.

## Rodar

Servidor (máquina A): `cd servidor-ws; mvn spring-boot:run`. Escuta em `0.0.0.0:8080`; para href público, defina `PUBLIC_HOST=IP_A`.

Cliente Python (máquina B): `cd cliente-python; python -m venv .venv; .\.venv\Scripts\Activate.ps1; pip install -r requirements.txt; python cliente.py --servidor http://IP_A:8080 --meu-endereco IP_B`

Cliente Node: `cd cliente-node; npm install; node cliente.js --servidor http://IP_A:8080 --meu-endereco IP_B`.

Abra firewall TCP 8080 e portas callback (Python a partir de 12000, Node a partir de 13000). Em redes diferentes, use Tailscale/ngrok com URL alcançável nos dois sentidos. Smoke: acrescente `--smoke` a cada cliente.

Credenciais iniciais: admin/admin123, maria/123 e joao/123.

Documentos: [mapeamento](docs/mapeamento.md), [OpenAPI](docs/openapi.yaml), [relatório](docs/relatorio.md), [roteiro](docs/roteiro-video.md). Link do vídeo: PREENCHER. Link do repositório: PREENCHER.
