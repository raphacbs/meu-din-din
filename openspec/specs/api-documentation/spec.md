## Purpose

Documentação interativa da API via Swagger UI, visível apenas no profile `dev`, com spec OpenAPI exportável.

## Requirements

### Requirement: Swagger UI disponível apenas no profile dev
O sistema SHALL expor a interface Swagger UI em `/swagger-ui/index.html` somente quando iniciado com o Spring profile `dev` ativo. Em qualquer outro profile (inclusive o padrão sem profile ativo), o Swagger UI e os endpoints de spec OpenAPI SHALL retornar 404.

#### Scenario: Acesso com profile dev ativo
- **WHEN** o app está rodando com `spring.profiles.active=dev`
- **THEN** `GET /swagger-ui/index.html` retorna HTTP 200 com a interface Swagger

#### Scenario: Acesso sem profile dev
- **WHEN** o app está rodando sem o profile `dev`
- **THEN** `GET /swagger-ui/index.html` retorna HTTP 404
- **THEN** `GET /v3/api-docs` retorna HTTP 404

### Requirement: Endpoints do Swagger não requerem autenticação
As rotas `/swagger-ui/**`, `/v3/api-docs/**` e `/swagger-ui.html` SHALL ser acessíveis sem token de autenticação ou cookie de sessão, pois são recursos públicos de documentação.

#### Scenario: Acesso sem credenciais ao Swagger UI
- **WHEN** uma requisição sem cookie de autenticação é feita para `/swagger-ui/index.html`
- **THEN** a resposta é HTTP 200 (não 401 nem 403)

#### Scenario: Acesso sem credenciais ao spec JSON
- **WHEN** uma requisição sem cookie de autenticação é feita para `/v3/api-docs`
- **THEN** a resposta é HTTP 200 com o JSON do spec OpenAPI 3

### Requirement: Spec OpenAPI lista todos os endpoints da API
O endpoint `/v3/api-docs` SHALL retornar um documento OpenAPI 3 válido contendo todos os endpoints expostos pelos controllers da aplicação.

#### Scenario: Spec contém endpoints de transações
- **WHEN** `GET /v3/api-docs` é chamado com profile `dev` ativo
- **THEN** o JSON retornado contém paths para `/api/transactions`

#### Scenario: Spec contém endpoint de autenticação
- **WHEN** `GET /v3/api-docs` é chamado com profile `dev` ativo
- **THEN** o JSON retornado contém path para `POST /api/auth/session`
