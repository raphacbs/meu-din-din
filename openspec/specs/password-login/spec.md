## Purpose

Autenticação de usuários via email e senha com emissão de sessão JWT.

## Requirements

### Requirement: Login com email e senha
O sistema SHALL autenticar usuários via `POST /api/auth/session` com email e senha. O sistema SHALL validar a senha fornecida contra o hash BCrypt armazenado. Login com email apenas (sem senha) não SHALL mais ser aceito. Em caso de sucesso, o sistema SHALL emitir JWT cookie HTTP-only e retornar 200.

#### Scenario: Login com credenciais válidas
- **WHEN** uma requisição `POST /api/auth/session` é feita com email cadastrado e senha correta
- **THEN** o sistema emite JWT cookie e retorna 200

#### Scenario: Senha incorreta
- **WHEN** uma requisição `POST /api/auth/session` é feita com email cadastrado mas senha incorreta
- **THEN** o sistema retorna 401 com mensagem genérica (sem revelar se o email existe)

#### Scenario: Email não cadastrado
- **WHEN** uma requisição `POST /api/auth/session` é feita com email não existente no banco
- **THEN** o sistema retorna 401 com a mesma mensagem genérica de credenciais inválidas

#### Scenario: Senha ausente no body
- **WHEN** uma requisição `POST /api/auth/session` é feita sem o campo `password`
- **THEN** o sistema retorna 400 Bad Request

### Requirement: Autenticação via Bearer token em rotas protegidas
O sistema SHALL aceitar `Authorization: Bearer <token>` como mecanismo de autenticação em todas as rotas protegidas, além do cookie HTTP-only existente. O mecanismo de cookie permanece inalterado para clientes web.

#### Scenario: Requisição autenticada com Bearer token
- **WHEN** uma requisição a uma rota protegida é feita com header `Authorization: Bearer <jwt_válido>`
- **THEN** o sistema autentica o usuário e processa a requisição normalmente

#### Scenario: Cookie tem precedência sobre Bearer token quando ambos presentes
- **WHEN** uma requisição contém tanto o cookie HTTP-only quanto o header `Authorization: Bearer`
- **THEN** o sistema usa o cookie para autenticar (comportamento web preservado)

#### Scenario: Bearer token inválido é rejeitado
- **WHEN** uma requisição a uma rota protegida contém `Authorization: Bearer <token_inválido_ou_expirado>`
- **THEN** o sistema retorna 401 Unauthorized
