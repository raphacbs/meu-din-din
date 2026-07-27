# Meu Din Din — Backend

API Spring Boot de finanças pessoais: autenticação JWT, transações (parcelamento/recorrência), tags, analytics, projeções, importação de fatura e SDUI.

## Pré-requisitos

- Java 17+
- Maven 3.9+
- PostgreSQL 15+ com o banco e usuário locais abaixo

```sql
CREATE DATABASE "meu-dindin-dev";
CREATE USER dev_user WITH PASSWORD 'dev_pass';
GRANT ALL PRIVILEGES ON DATABASE "meu-dindin-dev" TO dev_user;
```

## Configuração local

A configuração padrão está em `src/main/resources/application.yml`:

| Item | Valor |
|------|-------|
| Porta | `8080` |
| JDBC | `jdbc:postgresql://localhost:5432/meu-dindin-dev` |
| Usuário / senha | `dev_user` / `dev_pass` |
| CORS | `http://localhost:8081`, `http://localhost:19006` |

Para habilitar Swagger UI em desenvolvimento:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Sem o profile `dev`, a documentação OpenAPI fica desabilitada.

## Scripts

| Comando | Descrição |
|---------|-----------|
| `mvn spring-boot:run` | Sobe a API em `http://localhost:8080` |
| `mvn spring-boot:run -Dspring-boot.run.profiles=dev` | Sobe com Swagger UI |
| `mvn test` | Testes (H2 em memória + Flyway) |
| `mvn package` | Build do JAR em `target/` |

## Autenticação

- **Web (frontend Next.js):** cookie HttpOnly `ACCESS_TOKEN` + CSRF (`XSRF-TOKEN` / header `X-XSRF-TOKEN`) em mutações.
- **Mobile (app Expo):** `Authorization: Bearer <token>` via `/api/auth/mobile/*` (header `X-Client-Id` obrigatório).
- Rotas públicas: `POST /api/auth/register`, `POST /api/auth/session`, equivalentes mobile, `/actuator/health` e Swagger (profile `dev`).
- Respostas seguem o envelope `{ data, meta, links }`.

## Principais módulos

| Prefixo | Responsabilidade |
|---------|------------------|
| `/api/auth` | Registro, login e logout (cookie) |
| `/api/auth/mobile` | Registro e login com Bearer |
| `/api/transactions` | CRUD, extrato, lote, anexos, importação de fatura |
| `/api/tags` | Catálogo de tags do usuário |
| `/api/analytics` | Agregações do dashboard |
| `/api/projections` | Projeção de saldo |
| `/api/users/me/preferences` | Preferências do usuário |
| `/api/sdui` | Catálogo de views SDUI |

Documentação interativa (profile `dev`): [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

## Estrutura principal

```
src/main/java/com/meudindin/api/
  common/      — envelope, erros e utilitários
  config/      — Security, CORS, beans
  finance/     — domínio financeiro (transações, tags, analytics, import)
  security/    — JWT, cookies, auth web/mobile
  users/       — preferências
  sdui/        — catálogo SDUI
src/main/resources/
  application.yml
  application-dev.yml
  db/migration/  — Flyway (V1…V8)
```

## Banco e migrações

- Hibernate com `ddl-auto: validate` — o schema vem só do Flyway.
- Migrações em `src/main/resources/db/migration/`.
- Testes usam H2 em modo PostgreSQL (`src/test/resources/application.yml`).

## Jobs agendados

| Job | Cron padrão |
|-----|-------------|
| Refresh de status de transações | `0 0 1 * * *` (01:00) |
| Materialização de recorrências | `0 0 2 * * *` (02:00) |
| Projeção de saldo | a cada 5 min (`fixed-delay-ms`) |

## Verificação manual

1. Suba o PostgreSQL e confira o banco `meu-dindin-dev`.
2. Execute `mvn spring-boot:run -Dspring-boot.run.profiles=dev`.
3. Confirme `GET http://localhost:8080/actuator/health`.
4. Registre um usuário em `POST /api/auth/register` e valide login, listagem de transações e Swagger.
5. (Opcional) Suba o frontend em `http://localhost:8081` ou o app Expo apontando para esta API.
