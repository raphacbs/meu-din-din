## Context

O backend `meu-din-din` precisa entregar um nucleo funcional para o app mobile com contrato de API previsivel e evolutivo. A mudanca cobre transacoes financeiras, projecao com latencia de minutos, SDUI versionado e isolamento estrito de dados por usuario/tenant.

Restricoes principais:
- o produto deve minimizar releases do app: mudancas simples de tela devem sair apenas com deploy de backend, reutilizando componentes ja suportados pelo renderer mobile;
- seguranca exige JWT em cookie HTTP-only;
- a primeira onda deve evitar escopo de alertas e PDF.

## Goals / Non-Goals

**Goals:**
- Estabelecer dominio de transacoes (DESPESA/RECEITA) com recorrencia, anexos e confirmacao de pagamento.
- Definir projecao de saldo com processamento periodico e SLA de latencia em minutos.
- Padronizar SDUI com envelope `{ data, meta, links }`, versionamento de componentes e fallback.
- Permitir evolucao de telas por composicao SDUI sem exigir update do app para alteracoes simples.
- Garantir isolamento de dados em aplicacao e banco.

**Non-Goals:**
- Implementar envio de alertas por e-mail/push nesta change.
- Implementar geracao de relatorio PDF nesta change.
- Definir camada final de observabilidade avancada para workers externos.

## Decisions

1. **Projecao assíncrona por janela curta (5-15 min)**
   - Decisao: calcular projecoes em job periodico e expor timestamp de atualizacao.
   - Racional: o produto aceita latencia de minutos, reduzindo custo de processamento em requests.
   - Alternativa considerada: calculo 100% on-demand em toda consulta; rejeitada por risco de degradacao em consultas frequentes.

2. **Contrato SDUI versionado com rollout progressivo**
   - Decisao: cada componente SDUI tera `type`, `version`, `props` e opcao de `fallback`; backend seleciona variacao compativel por versao/coorte de cliente.
   - Racional: minimiza quebra em clientes com versoes diferentes e permite liberar mudancas gradualmente.
   - Alternativa considerada: catalogo fixo sem versao; rejeitada por rigidez e maior risco de regressao em producao.

3. **Renderer mobile como plataforma estavel**
   - Decisao: o app mobile atua como renderer de componentes ja embarcados; backend pode criar novas telas por combinacao desses componentes sem novo deploy do app.
   - Racional: reduz frequencia de publicacao mobile para mudancas de layout, fluxo e conteudo.
   - Alternativa considerada: adicionar componentes novos em toda mudanca de tela; rejeitada por aumentar ciclo de release.

4. **Envelope de resposta uniforme**
   - Decisao: endpoints SDUI respondem sempre em `{ data, meta, links }`.
   - Racional: simplifica parsing no cliente e padroniza navegacao/paginacao.
   - Alternativa considerada: payloads ad-hoc por endpoint; rejeitada por aumentar acoplamento cliente-servidor.

5. **Isolamento em duas camadas**
   - Decisao: aplicar escopo obrigatorio por usuario no service/repository e reforcar com politicas/constraints no banco.
   - Racional: defesa em profundidade contra vazamento por erro de logica.
   - Alternativa considerada: isolamento apenas na aplicacao; rejeitada por fragilidade operacional.

6. **Escopo em duas changes**
   - Decisao: manter alertas e PDF em change separada.
   - Racional: reduz risco, permite entrega incremental do nucleo financeiro.
   - Alternativa considerada: incluir tudo nesta primeira change; rejeitada por elevar complexidade e tempo de validacao.

## Risks / Trade-offs

- **[Dados de projecao defasados]** Janela de atualizacao pode divergir do estado mais recente -> **Mitigacao**: retornar `meta.generatedAt` e opcionalmente permitir recalc on-demand para casos criticos.
- **[Complexidade de compatibilidade SDUI]** Versionamento aumenta matriz de suporte -> **Mitigacao**: estabelecer politica de deprecacao por janela de versoes e testes de contrato por versao.
- **[Mudanca de tela exigir update do app]** Backend pode querer usar componente nao suportado no renderer atual -> **Mitigacao**: manter catalogo de capacidades do renderer e bloquear composicoes fora da matriz suportada.
- **[Sobrecarga de isolamento duplo]** Mais regras em app e banco aumentam manutencao -> **Mitigacao**: padronizar filtros de tenant e criar testes automatizados de nao vazamento.
- **[Evolucao de schema de transacoes]** Recorrencia e anexos podem exigir migracoes frequentes -> **Mitigacao**: migracoes incrementais com Flyway e rollout controlado.
