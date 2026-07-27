## Context

A API já possui autenticação JWT via cookie HTTP-only com Spring Security. O `AuthController` expõe `POST /api/auth/session` (login) e `DELETE /api/auth/session` (logout). O login atual busca o usuário por email e emite o JWT sem validar senha — o `UserEntity` não tem campo de senha. O objetivo é substituir esse fluxo por autenticação real com BCrypt, adicionando também um endpoint de registro.

Não há infraestrutura de e-mail no projeto; recuperação de senha fica fora do escopo.

## Goals / Non-Goals

**Goals:**
- Adicionar `POST /api/auth/register` que cadastra usuário com email + senha e já emite JWT cookie
- Modificar `POST /api/auth/session` para validar senha via BCrypt
- Persistir `password_hash` na tabela `app_user`
- Manter o mecanismo JWT/cookie existente intacto

**Non-Goals:**
- Recuperação de senha (requer infraestrutura de e-mail — próximo change)
- Verificação de e-mail (e-mail válido basta)
- OAuth / login social
- Refresh token ou rotação de JWT

## Decisions

### 1. BCrypt via Spring Security

**Decisão**: Usar `BCryptPasswordEncoder` do próprio Spring Security.

**Rationale**: Já está no classpath (spring-boot-starter-security). Zero dependência nova. BCrypt é o padrão da indústria para hash de senha com salt embutido.

**Alternativa descartada**: Argon2 — mais seguro, mas requer dependência extra e não há requisito de segurança elevado neste momento.

---

### 2. Registro já emite JWT (login automático)

**Decisão**: `POST /api/auth/register` retorna 201 e emite o mesmo JWT cookie que o login.

**Rationale**: Melhor UX — usuário não precisa fazer login após cadastro. Consistente com o comportamento da tela de login no frontend.

**Alternativa descartada**: Retornar 201 sem cookie e redirecionar para login — adiciona fricção desnecessária.

---

### 3. Campo `password_hash` nullable na migration

**Decisão**: `ALTER TABLE app_user ADD COLUMN password_hash VARCHAR(255)` sem `NOT NULL`.

**Rationale**: Registros de desenvolvimento existentes no banco (H2 in-memory) não têm senha. Tornar nullable evita falha na migration. Em produção, quando houver dados reais, uma constraint `NOT NULL` pode ser adicionada em migration futura após todos os usuários terem senha.

**Alternativa descartada**: `NOT NULL DEFAULT ''` — hash vazio quebraria a lógica de validação silenciosamente.

---

### 4. Estrutura do endpoint de registro no mesmo AuthController

**Decisão**: Adicionar `POST /api/auth/register` no `AuthController` existente.

**Rationale**: Mantém coesão — todos os endpoints de autenticação num mesmo controller. O controller já tem a lógica de emissão de cookie JWT que será reutilizada.

**Alternativa descartada**: Novo `RegisterController` — fragmentação desnecessária para dois endpoints relacionados.

---

### 5. Validação de unicidade de email

**Decisão**: Verificar unicidade antes de salvar; retornar `409 Conflict` se email já existir.

**Rationale**: Resposta semântica clara para o frontend mostrar "email já cadastrado". Evitar capturar `DataIntegrityViolationException` como fluxo principal.

## Risks / Trade-offs

- **Testes existentes de auth precisam ser atualizados** → Os testes que criam usuários sem senha e chamam `POST /api/auth/session` sem body de senha vão quebrar. Devem ser atualizados como parte deste change.

- **Usuários sem senha no banco de desenvolvimento** → O campo nullable resolve a migration, mas qualquer código que tente validar senha de um usuário sem `password_hash` precisa tratar o caso (retornar 401 com mensagem genérica de credenciais inválidas).

- **Sem rate limiting no login** → Brute force não é mitigado. Aceitável para este estágio do projeto.

## Migration Plan

1. Criar `V3__add_password_to_user.sql` com `ALTER TABLE app_user ADD COLUMN password_hash VARCHAR(255)`
2. Atualizar `UserEntity` com campo `passwordHash`
3. Implementar `POST /api/auth/register` no `AuthController`
4. Atualizar `POST /api/auth/session` para validar senha
5. Atualizar testes existentes de autenticação
6. Testar fluxo completo: registro → login → logout

**Rollback**: Como é H2 in-memory em dev, basta reverter o código. Em produção, a migration é reversível com `ALTER TABLE app_user DROP COLUMN password_hash`.

## Open Questions

- *(resolvido)* Registro deve emitir JWT? **Sim**
- *(resolvido)* `cohort` no body do registro? **Não — é campo interno**
- Deve haver alguma política de senha mínima (tamanho, complexidade)? Por ora: mínimo de 8 caracteres.
