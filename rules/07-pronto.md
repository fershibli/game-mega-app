# 07 — Pronto: checklist antes do merge

Copie na descrição do PR as partes que se aplicam e marque item a item. Um item que não se aplica fica de fora, em vez de marcado.

## Todo PR
- [ ] PR para a `stag`, sem empilhar; título `tipo(escopo): …` em inglês.
- [ ] Chaves salvas inalteradas (`GameId.key`, enums salvos, `WorldStore`); saves no formato antigo continuam abrindo, com teste.
- [ ] Nada de `delay` fixo: pausas pelo `currentPace`, animações pelo `currentMotion`.
- [ ] Nada de alocação por quadro; trabalho pesado fora da thread principal.
- [ ] Nada de 1000 na tela, nada de nome ou visual comercial, nada de castigo pesado.
- [ ] `lintDebug` e `testDebugUnitTest` com `EXIT=0`.
- [ ] CI verde no commit atual do PR, sem conflito.

## Se mexeu em texto
- [ ] Strings nos 10 idiomas, com os placeholders conferidos.
- [ ] Nada de "%d palavra" em inglês (lint `PluralsCandidate`).
- [ ] "Aprenda a jogar" atualizado nos 10 idiomas, com os nomes de botão iguais aos do app.
- [ ] Uma linha no `CHANGELOG.md`, se a pessoa que joga percebe a mudança.

## Se mexeu em tela
- [ ] Conferido em claro, escuro, alto contraste e daltonismo.
- [ ] Se o visual de um jogo mudou de forma significativa, a miniatura da tela inicial foi atualizada (veja [`06`](06-visual-e-acessibilidade.md#miniatura-na-tela-inicial)).
- [ ] Alvos de toque ≥ 48 dp; `contentDescription` e `testTag` em toda área tocável.
- [ ] Capturas novas, conferidas uma a uma e otimizadas; as outras imagens revertidas.
- [ ] Teste de tela novo passou 3 vezes seguidas.

## Se é um jogo novo
- [ ] Regras em Kotlin puro e determinísticas, com teste; tela com os componentes comuns.
- [ ] O computador não olha informação escondida.
- [ ] Funciona contra o computador e revezando o celular, quando o jogo permite.
- [ ] Já vem com lição interativa (como a da Paciência; veja o item 08 do backlog), com textos nos 10 idiomas.
- [ ] Uma linha em cada lista comum, no fim.

## Se é um item do backlog
- [ ] Status do item atualizado em `backlog/specs.md`.
