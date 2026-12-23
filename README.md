# ObraFlow

[![CI](https://github.com/MDProgramado/obraflow/actions/workflows/ci.yml/badge.svg)](https://github.com/MDProgramado/obraflow/actions/workflows/ci.yml)

Pedidos de compra para construção civil com aprovação por alçada: a obra e o valor do pedido definem quem aprova, e em
que ordem.

**Java 17 · Spring Boot 4 · PostgreSQL · Flyway · Next.js 14 · TypeScript · Playwright**

[Ver no ar](https://obraflow-xi-liard.vercel.app) · Entre com `carlos.menezes@obraflow.com.br` (comprador) ou
`amanda.souza@obraflow.com.br` (aprovadora e admin), senha `obraflow123`

> A API fica no plano gratuito do Render e dorme sem uso. O primeiro acesso pode levar cerca de 2 minutos; depois,
> responde em poucos segundos.

![Detalhe do pedido com a cadeia de aprovação](assets/tela-pedido-detalhe.png)

> Nasceu de um desafio técnico de processo seletivo. O enunciado pedia três telas e uma API, com stack livre; a
> modelagem, a arquitetura e as decisões abaixo são minhas.

## O problema

Em uma obra, uma compra pequena pode ser liberada pelo responsável local, mas uma compra grande precisa passar por mais
gente. Sem controle, alguém aprova acima do que pode, a ordem é ignorada e ninguém sabe quem autorizou o quê.

## A solução

1. Cada obra tem **faixas de valor**, e cada faixa tem uma **lista ordenada de aprovadores**.
2. Ao criar o pedido, o sistema soma os itens, encontra a faixa e grava a cadeia de aprovação junto com o pedido.
3. Só o aprovador da etapa atual pode decidir. Rejeitar exige motivo e encerra o fluxo.

## Desafios que resolvi

**1. Nunca haver duas faixas para o mesmo valor.** O domínio valida a sobreposição, mas dois administradores salvando ao
mesmo tempo passariam pela validação. A garantia final fica no PostgreSQL, com uma restrição que recusa faixas
sobrepostas na mesma obra:

```sql
EXCLUDE USING gist (
    obra_id WITH =,
    numrange(limite_inferior, limite_superior, '[)') WITH &&
)
```

→ [`V2__constraints.sql`](backend/src/main/resources/db/migration/V2__constraints.sql)

**2. Dois cliques na mesma aprovação.** A decisão bloqueia a linha do pedido (`PESSIMISTIC_WRITE`) até o fim da transação.
A segunda tentativa já encontra a etapa decidida e é recusada.
→ [`PedidoService.java`](backend/src/main/java/com/br/obraflow/core/application/service/PedidoService.java)

**3. Trocar a ordem dos aprovadores.** Inverter duas pessoas viola a restrição de unicidade no meio da operação. As
restrições passaram a ser verificadas só no `COMMIT` (`DEFERRABLE INITIALLY DEFERRED`).
→ [`V3__constraints_deferrable_aprovadores.sql`](backend/src/main/resources/db/migration/V3__constraints_deferrable_aprovadores.sql)

## Decisões técnicas e trade-offs

| Decisão | Por quê | O que custa |
|---|---|---|
| **Gravar a cadeia no pedido** em vez de consultar a regra a cada decisão | Mudar a regra não altera pedidos em andamento, e o histórico fica fiel | Uma regra corrigida não vale para pedidos já abertos |
| **Arquitetura hexagonal**, verificada com ArchUnit | A regra de alçada é Java puro: testa sem banco e sem HTTP | Mais classes e mapeamentos entre camadas |
| **Regra no domínio e no banco** | O domínio explica o erro ao usuário; o banco segura a concorrência | A mesma regra existe em dois lugares |
| **Recusar pedido sem faixa** em vez de aprovar direto | Falta de configuração não pode virar compra sem controle | O comprador espera o administrador criar a faixa |
| **PostgreSQL embutido nos testes** | Testa migrações e restrições de verdade, sem depender de Docker | Testes mais lentos que com banco em memória |

## Resultados

- **151 testes no back-end** (domínio, integração e arquitetura), **12 de componentes** e **32 de ponta a ponta** com
  Playwright.
- De ponta a ponta, os testes cobrem aprovação em cadeia, rejeição com motivo e valor sem faixa cadastrada.

## Arquitetura

```mermaid
flowchart LR
    UI["Next.js"] -->|"REST + JWT"| IN["Adaptadores de entrada<br/>controllers HTTP"]
    subgraph core["Core: sem HTTP e sem banco"]
        APP["Casos de uso"] --> DOM["Domínio<br/>pedido e alçada"]
    end
    IN --> APP
    APP --> OUT["Adaptadores de saída<br/>JPA, JWT, BCrypt"]
    OUT --> DB[("PostgreSQL")]
```

## Rodar localmente

Com Docker, na raiz do projeto:

```bash
docker compose up --build
```

Abra http://localhost:3000. O banco já sobe com obras, faixas, usuários e pedidos de exemplo. A documentação da API fica
em http://localhost:8080/swagger-ui.html.

## Testes

```bash
cd backend && ./mvnw verify       # não precisa de banco instalado
cd frontend && npm ci && npm test
cd frontend && npm run test:e2e   # com a aplicação rodando
```

## O que eu faria a seguir

- Avisar o próximo aprovador por e-mail a cada etapa.
- Trocar o login próprio por um provedor OAuth.
- Rodar as migrações em uma etapa do deploy, e não na subida da aplicação.

Mais telas em [`assets/`](assets/).

---

Feito por [Maicon Douglas](https://github.com/MDProgramado) ·
[LinkedIn](https://www.linkedin.com/in/maicon-douglas-1a4718351/)
