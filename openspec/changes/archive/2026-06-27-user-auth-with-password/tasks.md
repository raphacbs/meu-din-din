## 1. Banco de Dados

- [x] 1.1 Criar migration `V3__add_password_to_user.sql` com `ALTER TABLE app_user ADD COLUMN password_hash VARCHAR(255)`

## 2. Modelo de Domínio

- [x] 2.1 Adicionar campo `passwordHash` (String, nullable) em `UserEntity` com mapeamento JPA

## 3. Endpoint de Registro

- [x] 3.1 Criar record/DTO `RegisterRequest` com campos `email` e `password` (com anotações de validação: `@Email`, `@NotBlank`, `@Size(min=8)`)
- [x] 3.2 Implementar `POST /api/auth/register` no `AuthController`: validar body, checar unicidade de email (409 se duplicado), fazer hash BCrypt, salvar usuário e emitir JWT cookie (reutilizar lógica existente de emissão de cookie), retornar 201
- [x] 3.3 Liberar `/api/auth/register` no `SecurityConfig` (permitAll)

## 4. Endpoint de Login (atualização)

- [x] 4.1 Criar record/DTO `LoginRequest` com campos `email` e `password` (substituir body atual do session endpoint)
- [x] 4.2 Atualizar `POST /api/auth/session` para receber `password`, buscar usuário por email e validar senha com `BCryptPasswordEncoder.matches()`; retornar 401 com mensagem genérica em caso de falha

## 5. Testes

- [x] 5.1 Atualizar testes existentes de `AuthController` que criam usuário sem senha para usar `password_hash` e enviar `password` no body do login
- [x] 5.2 Escrever teste de integração para `POST /api/auth/register`: cadastro com sucesso, email duplicado (409), senha curta (400), email inválido (400)
- [x] 5.3 Escrever teste de integração para `POST /api/auth/session` com senha: credenciais válidas (200 + cookie), senha errada (401), email inexistente (401)
