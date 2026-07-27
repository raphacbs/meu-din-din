## Purpose

Autenticação e registro de usuários via endpoints dedicados ao cliente mobile, retornando Bearer token no body e exigindo header `X-Client-Id` (UUID v4).

## Requirements

### Requirement: Login mobile com retorno de Bearer token
O sistema SHALL autenticar clientes mobile via `POST /api/auth/mobile/session` com email, senha e header `X-Client-Id` (UUID v4). Em caso de sucesso, o sistema SHALL retornar 200 com o JWT no body da resposta, sem emitir cookie.

#### Scenario: Login mobile com credenciais válidas e client-id
- **WHEN** uma requisição `POST /api/auth/mobile/session` é feita com email cadastrado, senha correta e `X-Client-Id` UUID v4 válido
- **THEN** o sistema retorna 200 com body `{ data: { id, email, token } }` onde `token` é o JWT raw sem prefixo "Bearer"

#### Scenario: Login mobile sem X-Client-Id
- **WHEN** uma requisição `POST /api/auth/mobile/session` é feita sem o header `X-Client-Id`
- **THEN** o sistema retorna 400 Bad Request

#### Scenario: Login mobile com X-Client-Id inválido (não UUID)
- **WHEN** uma requisição `POST /api/auth/mobile/session` é feita com `X-Client-Id` em formato não UUID
- **THEN** o sistema retorna 400 Bad Request

#### Scenario: Login mobile com credenciais inválidas
- **WHEN** uma requisição `POST /api/auth/mobile/session` é feita com senha incorreta ou email não cadastrado
- **THEN** o sistema retorna 401 com mensagem genérica de credenciais inválidas

#### Scenario: Endpoint mobile não emite cookie
- **WHEN** uma requisição `POST /api/auth/mobile/session` é concluída com sucesso
- **THEN** a resposta não contém header `Set-Cookie`

### Requirement: Registro mobile com retorno de Bearer token
O sistema SHALL permitir que novos usuários se cadastrem via `POST /api/auth/mobile/register` com email, senha e header `X-Client-Id` (UUID v4). Em caso de sucesso, o sistema SHALL retornar 201 com o JWT no body da resposta, sem emitir cookie.

#### Scenario: Registro mobile com sucesso
- **WHEN** uma requisição `POST /api/auth/mobile/register` é feita com email válido, senha de ao menos 8 caracteres e `X-Client-Id` UUID v4 válido
- **THEN** o sistema cria o usuário, retorna 201 com body `{ data: { id, email, token } }` sem emitir cookie

#### Scenario: Registro mobile sem X-Client-Id
- **WHEN** uma requisição `POST /api/auth/mobile/register` é feita sem o header `X-Client-Id`
- **THEN** o sistema retorna 400 Bad Request

#### Scenario: Registro mobile com email já cadastrado
- **WHEN** uma requisição `POST /api/auth/mobile/register` é feita com email já existente
- **THEN** o sistema retorna 409 Conflict sem criar o usuário

#### Scenario: Endpoint de registro mobile é público
- **WHEN** uma requisição `POST /api/auth/mobile/register` é feita sem qualquer token de autenticação
- **THEN** o sistema processa normalmente (não retorna 401)
