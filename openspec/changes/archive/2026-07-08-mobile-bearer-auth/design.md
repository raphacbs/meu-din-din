## Context

O backend atual autentica requisições exclusivamente via JWT cookie HTTP-only (`JwtCookieAuthenticationFilter`). O `AuthController` emite o token apenas no cookie e retorna `SessionResponse` com `id` e `email` do usuário — sem o token no body.

Clientes mobile (React Native/Expo) não conseguem ler cookies HTTP-only pelo stack de rede nativo do iOS (URLSession) e Android (OkHttp). A solução é um canal de autenticação dedicado ao mobile: endpoints separados que retornam o Bearer token no body da resposta, e um filtro que também aceita `Authorization: Bearer <token>` nas requisições autenticadas.

O header `X-Client-Id` (UUID v4) identifica unicamente o cliente mobile — abre espaço futuro para rastreamento de sessões por dispositivo, revogação seletiva e auditoria.

## Goals / Non-Goals

**Goals:**
- Expor `POST /api/auth/mobile/session` e `POST /api/auth/mobile/register` retornando o JWT no body
- Exigir `X-Client-Id` (UUID v4) em ambos os endpoints mobile
- Aceitar `Authorization: Bearer <token>` como mecanismo de autenticação nas rotas protegidas (além do cookie existente)
- Manter os endpoints web (`/api/auth/session`, `/api/auth/register`) sem alterações

**Non-Goals:**
- Persistência de `clientId` em banco de dados (sem tabela de devices neste momento)
- Revogação de tokens individuais por dispositivo
- Refresh token / rotação de tokens
- Qualquer mudança no fluxo de autenticação web

## Decisions

### Decisão 1: Novo controller vs. estender o existente

**Escolha**: Novo `MobileAuthController` em `/api/auth/mobile/**`

**Alternativa considerada**: adicionar métodos ao `AuthController` existente com lógica condicional baseada no header `X-Client-Id`.

**Rationale**: Separação clara de responsabilidades. O controller web nunca retorna token no body; o controller mobile nunca seta cookie. Evita lógica condicional e torna cada controller mais simples e testável independentemente.

---

### Decisão 2: Extensão do filtro existente vs. novo filtro Bearer

**Escolha**: Estender `JwtCookieAuthenticationFilter` para ler também `Authorization: Bearer <token>`

Ordem de leitura dentro do filtro:
1. Cookie HTTP-only (`access_token`) — fluxo web
2. Header `Authorization: Bearer <token>` — fluxo mobile

**Alternativa considerada**: criar um `BearerTokenAuthenticationFilter` separado e encadear os dois.

**Rationale**: O filtro atual já faz exatamente o que precisamos (extrai token, valida, popula `SecurityContext`). Adicionar uma segunda fonte de leitura é uma mudança mínima e coesa. Dois filtros separados introduziriam risco de dupla autenticação e maior complexidade de ordenação na `SecurityFilterChain`.

---

### Decisão 3: Validação do X-Client-Id

**Escolha**: Validar formato UUID v4 no controller via anotação `@Pattern` no request record/DTO

**Rationale**: Rejeitar `X-Client-Id` malformado com 400 Bad Request antes de qualquer lógica de negócio. O valor é repassado ao `MobileSessionResponse` para que o cliente possa confirmar qual `clientId` foi reconhecido, mas não é persistido nesta iteração.

---

### Decisão 4: Response body do mobile

**Escolha**: Novo record `MobileSessionResponse` com campos `id`, `email` e `token`

```
MobileSessionResponse:
  id: Long
  email: String
  token: String   ← JWT raw (sem "Bearer " prefix)
```

**Rationale**: O `SessionResponse` atual não inclui o token por design (é cookie-only). Criar um record separado mantém o contrato do fluxo web inalterado.

## Risks / Trade-offs

- **Token exposto no body**: O JWT viaja no body da resposta de login — menos seguro que HTTP-only cookie em browser. Aceitável para mobile pois o token é armazenado no SecureStore (Keychain/Keystore), equivalente seguro no contexto nativo.
- **`X-Client-Id` sem persistência**: O valor é validado e retornado mas não rastreado. Significa que não é possível revogar sessões por dispositivo agora. Mitigação: o campo está no contrato desde o início, facilitando a evolução futura.
- **Bearer token visível em logs de proxy**: Risco padrão de Bearer tokens. Mitigação: garantir HTTPS em produção e não logar o header `Authorization`.

## Migration Plan

1. Implementar `MobileAuthController` com os dois endpoints
2. Estender `JwtCookieAuthenticationFilter` para ler Bearer token
3. Adicionar `/api/auth/mobile/**` à lista de rotas públicas na `SecurityConfig`
4. Nenhuma migração de dados necessária
5. Rollback: remover o controller e reverter o filtro — sem impacto no fluxo web existente
