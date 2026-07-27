## 1. Dependência Maven

- [x] 1.1 Adicionar `springdoc-openapi-starter-webmvc-ui:2.6.0` ao `pom.xml`

## 2. Configuração por Profile

- [x] 2.1 Adicionar `springdoc.api-docs.enabled: false` no `application.yml` (desabilitar por padrão)
- [x] 2.2 Criar `src/main/resources/application-dev.yml` com `springdoc.api-docs.enabled: true`, `springdoc.swagger-ui.try-it-out-enabled: false` e `springdoc.swagger-ui.disable-swagger-default-url: true`

## 3. Segurança

- [x] 3.1 Adicionar `permitAll` para `/swagger-ui/**`, `/v3/api-docs/**` e `/swagger-ui.html` no `SecurityConfig.securityFilterChain`

## 4. Workflow Postman

- [x] 4.1 Criar `postman/export.ps1` que faz `Invoke-WebRequest` em `http://localhost:8080/v3/api-docs` e salva em `postman/openapi.json`, com tratamento de erro quando o app não está acessível
- [x] 4.2 Criar `postman/environment-dev.json` com variáveis `baseUrl`, `email` e `password`

## 5. Validação

- [x] 5.1 Iniciar app com `-Dspring.profiles.active=dev` e verificar que `http://localhost:8080/swagger-ui/index.html` retorna 200
- [x] 5.2 Verificar que `http://localhost:8080/v3/api-docs` retorna JSON com os endpoints da API
- [x] 5.3 Executar `.\postman\export.ps1` e verificar que `postman/openapi.json` é gerado
- [x] 5.4 Importar `postman/openapi.json` no Postman e confirmar que a coleção é criada com `{{baseUrl}}`
- [x] 5.5 Importar `postman/environment-dev.json` no Postman e confirmar as variáveis
