## Purpose

Script e ambiente Postman para geração da coleção a partir do spec OpenAPI, com variáveis pré-configuradas para testes locais.

## Requirements

### Requirement: Script de exportação do spec OpenAPI para Postman
O repositório SHALL conter um script PowerShell `postman/export.ps1` que, quando executado com o app rodando localmente, baixa o spec OpenAPI de `http://localhost:8080/v3/api-docs` e salva em `postman/openapi.json`.

#### Scenario: Execução bem-sucedida do script
- **WHEN** o app está rodando com profile `dev` na porta 8080
- **WHEN** o desenvolvedor executa `.\postman\export.ps1` no terminal
- **THEN** o arquivo `postman/openapi.json` é criado ou sobrescrito com o spec atual
- **THEN** o script exibe mensagem de sucesso com o caminho do arquivo gerado

#### Scenario: Execução com app fora do ar
- **WHEN** o app não está rodando
- **WHEN** o desenvolvedor executa `.\postman\export.ps1`
- **THEN** o script exibe mensagem de erro indicando que o app não está acessível

### Requirement: Arquivo de environment Postman versionado
O repositório SHALL conter `postman/environment-dev.json` com as variáveis de ambiente necessárias para importar e usar a coleção no Postman durante desenvolvimento local.

#### Scenario: Importação do environment no Postman
- **WHEN** o desenvolvedor importa `postman/environment-dev.json` no Postman
- **THEN** um environment chamado "meu-din-din - dev" é criado
- **THEN** as variáveis `baseUrl`, `email` e `password` estão disponíveis na coleção

#### Scenario: Variável baseUrl configurada corretamente
- **WHEN** o environment "meu-din-din - dev" está ativo
- **THEN** a variável `baseUrl` aponta para `http://localhost:8080`

### Requirement: Coleção Postman gerada a partir do spec OpenAPI
Após executar o script de exportação, o desenvolvedor SHALL conseguir importar `postman/openapi.json` diretamente no Postman para gerar uma coleção com todos os endpoints organizados.

#### Scenario: Import do spec no Postman
- **WHEN** o desenvolvedor importa `postman/openapi.json` no Postman
- **THEN** uma coleção é criada com os endpoints agrupados por controller/tag
- **THEN** as requisições usam `{{baseUrl}}` como variável de URL base
