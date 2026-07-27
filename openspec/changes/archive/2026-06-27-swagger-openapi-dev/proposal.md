## Why

A API não tem documentação interativa navegável, dificultando o entendimento dos contratos de endpoint durante o desenvolvimento. A ausência de um spec exportável também torna a criação de coleções Postman manual e sujeita a ficar desatualizada.

## What Changes

- Adicionar `springdoc-openapi-starter-webmvc-ui` ao `pom.xml`
- Criar `application-dev.yml` com Swagger habilitado (somente no profile `dev`)
- Desabilitar `springdoc.api-docs.enabled` no `application.yml` principal (comportamento padrão seguro)
- Liberar `/swagger-ui/**`, `/v3/api-docs/**` e `/swagger-ui.html` no `SecurityConfig`
- Adicionar script `postman/export.ps1` que baixa o spec OpenAPI do app em execução e salva como `postman/openapi.json`
- Adicionar `postman/environment-dev.json` com variáveis de ambiente pré-configuradas para Postman

## Capabilities

### New Capabilities

- `api-documentation`: Documentação interativa da API via Swagger UI, visível apenas no profile `dev`, com spec exportável em `/v3/api-docs`
- `postman-dev-workflow`: Script e ambiente Postman para geração da coleção a partir do spec OpenAPI, com variáveis `baseUrl`, `email` e `password` pré-configuradas para testes locais

### Modified Capabilities

*(nenhuma capability existente tem seus requisitos alterados)*

## Impact

- **`pom.xml`**: nova dependência `springdoc-openapi-starter-webmvc-ui:2.6.0`
- **`SecurityConfig.java`**: novas regras `permitAll` para rotas do Swagger
- **`src/main/resources/application.yml`**: desabilitar springdoc por padrão
- **`src/main/resources/application-dev.yml`** (novo): configuração do Swagger para dev
- **`postman/`** (novo): script de exportação e arquivo de environment
- Sem breaking changes — a API de negócio não é alterada
