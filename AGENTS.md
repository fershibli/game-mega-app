# Como trabalhar neste repositório

Este arquivo vale para pessoas e para qualquer agente de IA (Cursor, Copilot, Codex, Claude Code e outros). Ele foi escrito para quem chega sem contexto nenhum: tudo o que você precisa saber para começar está aqui ou num link daqui.

## O projeto

- **Mili Games** é um app Android gratuito de jogos clássicos (cartas, tabuleiro, quebra-cabeças, palavras, ação calma e "mundos" como Fazenda e Pet) para **pessoas idosas**: letras e toques grandes, nada de pressa, nada de castigo.
- **Stack:** Kotlin + Jetpack Compose, sem layouts em XML. Tudo é desenhado em `Canvas`: não há imagens nem bibliotecas de jogo. O app não pede permissões, não usa internet e não coleta dados.
- **Nomes antigos:** o repositório se chama `game-mega-app` e o pacote do código é `io.github.fershibli.megagames` porque o app começou como "Mega Games". O nome publicado e o `applicationId` são `Mili Games` / `io.github.fershibli.miligames`. Não renomeie pacotes.
- **10 idiomas:** en (padrão), pt, es, fr, it, de, ru, ja, zh e ar (direita para a esquerda).

## Quem decide

- **Decisões de produto** (o que a pessoa que joga vê, ganha ou perde; jogos novos; estilo visual): **[a definir antes do merge deste PR]**. Nas regras, "quem decide o produto" quer dizer essa pessoa.
- Pergunta de produto sem resposta vai para [`backlog/items/17-decisoes.md`](backlog/items/17-decisoes.md). Não implemente antes da resposta.
- Dúvida técnica que dá para resolver fazendo (um nome, uma estrutura, um teste) não precisa de pergunta: decida, siga o padrão do código e explique no PR.

## Mapa do repositório

| Onde | O quê |
|---|---|
| `app/src/main/java/.../megagames/core/` | Modelo (`GameId` em `Model.kt`), salvamento, configurações |
| `app/src/main/java/.../megagames/games/<jogo>/` | Um jogo: `<Jogo>Engine.kt` (regras), `<Jogo>Game.kt` (tela), `<Jogo>Art.kt` (desenho) |
| `app/src/main/java/.../megagames/ui/` | Componentes comuns, tema e o motor de pixel art (`ui/art/PixelArt.kt`) |
| `app/src/main/res/values*/` | Textos nos 10 idiomas |
| `app/src/test/` | Testes de regras e de tela (Robolectric) e as capturas de tela |
| `docs/<idioma>/` | Documentação; `docs/<idioma>/games/<jogo>.md` é o texto do "Aprenda a jogar" dentro do app |
| `backlog/` | O que está pendente: [`specs.md`](backlog/specs.md) (índice), `items/` (uma spec por item) e [`HANDOFF.md`](backlog/HANDOFF.md) (guia prático) |
| `rules/` | As regras obrigatórias, com o porquê de cada uma |
| `.github/workflows/` | CI, versão automática, publicação e o robô que mantém os PRs atualizados |

## Fluxo de um PR

1. Parta da `stag`: `git fetch origin stag && git checkout -b feat/<assunto> origin/stag`.
2. Implemente seguindo as [regras](rules/README.md).
3. Rode `./gradlew lintDebug testDebugUnitTest` e confira que terminou sem erro (veja [`rules/05`](rules/05-testes-e-ci.md)).
4. Abra o PR **para a `stag`**, com a descrição e o checklist de [`rules/07`](rules/07-pronto.md).
5. Espere o CI verde. Quem decide o produto faz o merge.

## Regras

As regras ficam em [`rules/`](rules/README.md) e são obrigatórias. Em caso de conflito vale, nesta ordem: pedido explícito de quem decide o produto > `rules/` > `backlog/HANDOFF.md` > o costume do código existente.

Se uma regra parecer errada ou não fizer sentido no seu caso, não a ignore em silêncio: diga isso no PR ou pergunte a quem decide o produto. Quando a resposta mudar a regra, o próprio PR atualiza o arquivo em `rules/`.

## Para agentes de IA

- **Não presuma contexto que não está escrito aqui.** Este repositório não guarda memória de conversas anteriores. Se precisar de um fato que não está no código, nas regras ou no backlog, pergunte.
- **Leia só o que a tarefa pede:** este arquivo, as regras do assunto que você vai mexer e, se a tarefa for um item do backlog, a spec do item.
- **Não altere `AGENTS.md` nem `rules/`** a não ser que a tarefa seja justamente essa.
