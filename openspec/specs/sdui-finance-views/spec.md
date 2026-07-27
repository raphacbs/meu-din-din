## Purpose

Contrato SDUI para telas financeiras com compatibilidade entre versões de cliente e evolução sem deploy obrigatório.

## Requirements

### Requirement: Envelope padrao para respostas SDUI
Os endpoints SDUI de listagem, extrato e projecao MUST responder no envelope `{ data, meta, links }`.

#### Scenario: Resposta de listagem SDUI
- **WHEN** o cliente consulta um endpoint SDUI de listagem financeira
- **THEN** a resposta contem `data`, `meta` e `links` no corpo principal

### Requirement: Componentes SDUI versionados
Cada componente SDUI MUST incluir identificador de tipo e versao para compatibilidade entre versoes de app mobile e validacao contra o catalogo de componentes suportados pelo renderer.

#### Scenario: Emissao de componente compativel
- **WHEN** o backend gera payload SDUI para um cliente com versao conhecida
- **THEN** o backend retorna componentes com `type` e `version` suportados por esse cliente

### Requirement: Evolucao de tela sem deploy obrigatorio do app
O sistema MUST permitir criar ou alterar telas por composicao de componentes ja suportados no renderer mobile, sem exigir update do app para mudancas simples de layout, conteudo e fluxo.

#### Scenario: Nova tela com componentes existentes
- **WHEN** o backend publica uma nova composicao SDUI usando somente componentes do catalogo ja suportado
- **THEN** o cliente renderiza a nova tela sem necessidade de atualizar o aplicativo

### Requirement: Bloqueio de componentes nao suportados
O sistema MUST impedir envio de componentes SDUI nao suportados pela versao do renderer informada pelo cliente.

#### Scenario: Componente fora da matriz de suporte
- **WHEN** a composicao de resposta inclui componente nao suportado pela versao do cliente
- **THEN** o backend substitui por fallback compativel ou rejeita a composicao antes da entrega

### Requirement: Rollout progressivo de componentes
O sistema MUST suportar rollout progressivo de componentes SDUI por coorte, versao de app ou feature flag.

#### Scenario: Rollout parcial de novo componente
- **WHEN** um novo componente SDUI e habilitado apenas para uma coorte de clientes
- **THEN** clientes fora da coorte recebem variante compativel anterior ou fallback definido
