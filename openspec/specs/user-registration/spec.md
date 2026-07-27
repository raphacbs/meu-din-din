## Purpose

Cadastro de novos usuários com email e senha, com autenticação imediata após registro.

## Requirements

### Requirement: Cadastro de usuário com email e senha
O sistema SHALL permitir que novos usuários se cadastrem fornecendo email e senha. O email SHALL ser único no sistema. A senha SHALL ser armazenada como hash BCrypt. Ao concluir o cadastro com sucesso, o sistema SHALL emitir um JWT cookie HTTP-only e retornar 201, autenticando o usuário imediatamente.

#### Scenario: Cadastro com sucesso
- **WHEN** uma requisição `POST /api/auth/register` é feita com email válido e senha de pelo menos 8 caracteres
- **THEN** o sistema cria o usuário, armazena o hash da senha, emite JWT cookie e retorna 201

#### Scenario: Email já cadastrado
- **WHEN** uma requisição `POST /api/auth/register` é feita com um email que já existe no banco
- **THEN** o sistema retorna 409 Conflict sem criar o usuário

#### Scenario: Email inválido
- **WHEN** uma requisição `POST /api/auth/register` é feita com email em formato inválido
- **THEN** o sistema retorna 400 Bad Request com mensagem de validação

#### Scenario: Senha muito curta
- **WHEN** uma requisição `POST /api/auth/register` é feita com senha com menos de 8 caracteres
- **THEN** o sistema retorna 400 Bad Request com mensagem de validação

#### Scenario: Body incompleto
- **WHEN** uma requisição `POST /api/auth/register` é feita sem email ou sem senha
- **THEN** o sistema retorna 400 Bad Request

### Requirement: Rota de registro é pública
O endpoint `POST /api/auth/register` SHALL ser acessível sem autenticação prévia (não requer JWT).

#### Scenario: Acesso sem token
- **WHEN** uma requisição `POST /api/auth/register` é feita sem JWT cookie
- **THEN** o sistema processa normalmente (não retorna 401)
