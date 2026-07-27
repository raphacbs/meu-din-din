## Why

O app precisa de um fluxo real de autenticação com email e senha para suportar uma tela de login no frontend. Atualmente o login aceita qualquer email sem validação de senha, o que impede o uso em produção.

## What Changes

- **BREAKING** `POST /api/auth/session` passa a exigir `password` no body e valida contra o hash armazenado
- Novo endpoint `POST /api/auth/register` para cadastro de usuário com email e senha
- Registro emite JWT cookie imediatamente (usuário já entra logado após cadastrar)
- Campo `password_hash` adicionado na tabela `app_user` via migration Flyway
- Login sem senha removido — não há coexistência de fluxo sem senha

## Capabilities

### New Capabilities

- `user-registration`: Endpoint de cadastro com email e senha, com validação de unicidade de email e hash BCrypt
- `password-login`: Validação de senha no endpoint de login existente

### Modified Capabilities

- `tenant-data-isolation`: O isolamento por tenant continua, mas o `UserEntity` agora exige `password_hash`; a migration precisa ser nullable para compatibilidade com dados existentes em desenvolvimento

## Impact

- `AuthController` — novo endpoint de registro, lógica de login alterada
- `UserEntity` — novo campo `passwordHash`
- Flyway — nova migration `V3__add_password_to_user.sql`
- Spring Security — uso de `BCryptPasswordEncoder` (já disponível no classpath)
- Testes existentes de autenticação precisam ser atualizados para enviar senha
- Sem novas dependências no `pom.xml`
