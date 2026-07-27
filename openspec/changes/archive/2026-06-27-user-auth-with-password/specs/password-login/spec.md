## MODIFIED Requirements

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
