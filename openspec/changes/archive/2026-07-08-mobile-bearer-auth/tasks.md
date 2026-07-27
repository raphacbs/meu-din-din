## 1. Filtro de autenticação Bearer

- [x] 1.1 Estender `JwtCookieAuthenticationFilter.readToken()` para ler `Authorization: Bearer <token>` quando o cookie não estiver presente
- [x] 1.2 Garantir que o cookie HTTP-only tem precedência sobre o header Bearer quando ambos estiverem presentes
- [x] 1.3 Adicionar testes unitários ao filtro cobrindo: cookie presente, Bearer presente, ambos presentes (cookie prevalece), nenhum presente

## 2. MobileSessionResponse

- [x] 2.1 Criar record `MobileSessionResponse(Long id, String email, String token)` no pacote `security.web`

## 3. MobileAuthController

- [x] 3.1 Criar `MobileAuthController` mapeado em `/api/auth/mobile`
- [x] 3.2 Implementar `POST /api/auth/mobile/session`: validar `X-Client-Id` (UUID v4), autenticar email+senha, retornar `MobileSessionResponse` com token — sem emitir cookie
- [x] 3.3 Implementar `POST /api/auth/mobile/register`: validar `X-Client-Id` (UUID v4), criar usuário, retornar 201 com `MobileSessionResponse` com token — sem emitir cookie
- [x] 3.4 Adicionar validação do header `X-Client-Id`: obrigatório, formato UUID v4, retornar 400 quando ausente ou inválido

## 4. Security Config

- [x] 4.1 Adicionar `/api/auth/mobile/register` e `/api/auth/mobile/session` à lista de rotas públicas na `SecurityConfig` (sem autenticação prévia)

## 5. Testes de integração

- [x] 5.1 Teste: login mobile com credenciais válidas retorna 200 com token no body e sem Set-Cookie
- [x] 5.2 Teste: login mobile sem `X-Client-Id` retorna 400
- [x] 5.3 Teste: login mobile com `X-Client-Id` inválido (não UUID) retorna 400
- [x] 5.4 Teste: login mobile com senha errada retorna 401
- [x] 5.5 Teste: registro mobile com dados válidos retorna 201 com token no body e sem Set-Cookie
- [x] 5.6 Teste: registro mobile com email duplicado retorna 409
- [x] 5.7 Teste: rota protegida autenticada via Bearer token retorna 200
- [x] 5.8 Teste: rota protegida com Bearer token inválido retorna 401
