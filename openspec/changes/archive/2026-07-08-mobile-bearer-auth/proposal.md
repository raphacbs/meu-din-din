## Why

O app mobile (React Native/Expo) não consegue acessar cookies HTTP-only via stack de rede nativo (iOS URLSession / Android OkHttp), impossibilitando o uso do mecanismo de autenticação atual baseado em JWT cookie. É necessário um endpoint de autenticação dedicado ao cliente mobile que retorne o token no body para armazenamento seguro no dispositivo.

## What Changes

- Novo endpoint `POST /api/auth/mobile/session` para autenticação mobile com retorno do Bearer token no body da resposta
- O endpoint exige o header `X-Client-Id` (UUID v4) para identificar o cliente mobile
- Novo endpoint `POST /api/auth/mobile/register` para registro mobile com retorno do Bearer token no body
- O backend passa a aceitar `Authorization: Bearer <token>` além do cookie HTTP-only existente (os endpoints web existentes não são alterados)
- Nova spec `mobile-auth` cobrindo os contratos dos novos endpoints

## Capabilities

### New Capabilities

- `mobile-auth`: Autenticação e registro de usuários via endpoints dedicados ao cliente mobile, retornando Bearer token no body e exigindo header `X-Client-Id` (UUID)

### Modified Capabilities

- `password-login`: Adiciona suporte a Bearer token como mecanismo de autenticação alternativo ao cookie HTTP-only (leitura do JWT de `Authorization: Bearer` além do cookie)

## Impact

- **Novos endpoints**: `POST /api/auth/mobile/session`, `POST /api/auth/mobile/register`
- **SecurityConfig**: adicionar suporte a `BearerTokenAuthenticationFilter` ou leitura do header `Authorization` no filtro JWT existente
- **AuthController / novo MobileAuthController**: novo controller ou métodos adicionais
- **Sem breaking changes**: endpoints web existentes permanecem inalterados
- **Dependência**: app mobile (`meu-din-din-app`) passa a usar esses endpoints
