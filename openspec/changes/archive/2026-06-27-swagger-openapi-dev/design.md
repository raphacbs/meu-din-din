## Context

A API usa Spring Boot 3.3.2 com Spring Security (JWT em cookie HTTP-only). Não existe nenhuma documentação de API automatizada. O ambiente de desenvolvimento usa H2 em memória com o profile padrão. Em produção (profile `prod`) a API usa PostgreSQL e não deve expor documentação interna.

A mudança é aditiva: nenhum endpoint de negócio é alterado. O impacto de segurança é zero em produção, pois o springdoc fica completamente desabilitado fora do profile `dev`.

## Goals / Non-Goals

**Goals:**
- Swagger UI acessível em `http://localhost:8080/swagger-ui/index.html` quando o app roda com profile `dev`
- Spec OpenAPI disponível em `/v3/api-docs` (JSON) para consumo pelo Postman
- Script PowerShell para baixar o spec e salvar em `postman/openapi.json`
- Arquivo `postman/environment-dev.json` com variáveis de ambiente para Postman
- Swagger completamente desabilitado no profile padrão (produção segura por omissão)

**Non-Goals:**
- Autenticação via Swagger UI (usar Postman para testes autenticados)
- Anotações `@Operation` / `@Schema` nos controllers neste momento
- Geração de coleção Postman automaticamente (export manual pelo script)

## Decisions

### Desabilitar por padrão no `application.yml`, habilitar no `application-dev.yml`

**Decisão:** `springdoc.api-docs.enabled=false` no yml principal; `true` no `application-dev.yml`.

**Alternativa considerada:** `@Profile("dev")` num bean `SpringDocConfig`. Mais verboso, requer classe extra, e comportamento do Spring Security se torna condicional de forma menos explícita.

**Escolha:** yml por profile é a convenção Spring Boot. Mais legível, sem código extra, sem risco de conflito com outras configurações de segurança.

### SecurityConfig sempre libera as rotas do Swagger

**Decisão:** Adicionar `permitAll` para `/swagger-ui/**`, `/v3/api-docs/**` e `/swagger-ui.html` na `SecurityFilterChain` sem condicional de profile.

**Alternativa considerada:** Tornar essas regras condicionais via `@ConditionalOnProperty`. Mais complexo, exige refatorar a chain.

**Escolha:** Quando `springdoc.api-docs.enabled=false`, essas rotas simplesmente não existem (404). A regra `permitAll` em rota inexistente não representa risco. Simplicidade vence.

### Export para Postman via script + import manual

**Decisão:** Script `postman/export.ps1` que faz `Invoke-WebRequest` no `/v3/api-docs` e salva `openapi.json`. O desenvolvedor importa no Postman manualmente.

**Alternativa considerada:** `openapi-to-postmanv2` via npm para gerar `collection.json` direto. Adiciona dependência de Node.js.

**Escolha:** O Postman importa nativamente arquivos OpenAPI 3. Zero dependência adicional. O `environment-dev.json` fornece as variáveis (`baseUrl`, `email`, `password`) que o Postman usa ao criar a coleção.

## Risks / Trade-offs

- **[Risco] Rotas do Swagger liberadas no `SecurityConfig` mesmo em prod** → Mitigação: quando desabilitado via yml, os endpoints não existem; a regra `permitAll` é inerte. Risco de superfície é zero.
- **[Risco] `application-dev.yml` não sendo ativado** → Mitigação: documentar na instrução de execução que o app deve ser iniciado com `--spring.profiles.active=dev` (já é o padrão no run config do IntelliJ/VS Code deste projeto).
- **[Trade-off] Coleção Postman não versionada automaticamente** → Desenvolvedor precisa re-importar após mudanças na API. Aceitável para uso dev individual.

## Migration Plan

1. Adicionar dependência no `pom.xml`
2. Atualizar `application.yml` (desabilitar springdoc)
3. Criar `application-dev.yml`
4. Atualizar `SecurityConfig.java`
5. Criar `postman/export.ps1` e `postman/environment-dev.json`
6. Iniciar app com `-Dspring.profiles.active=dev` e validar `/swagger-ui/index.html`
7. Executar `export.ps1` e importar no Postman

Rollback: remover dependência do `pom.xml` e reverter `SecurityConfig`. Zero impacto em dados ou schema.

## Open Questions

*(nenhuma)*
