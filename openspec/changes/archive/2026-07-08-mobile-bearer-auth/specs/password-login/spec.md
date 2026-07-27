## ADDED Requirements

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
