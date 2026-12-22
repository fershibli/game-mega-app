# 01 — Git e PRs

## Branches e PRs
- **Todo PR aponta para a `stag`.** A `main` só recebe a `stag` quando quem decide o produto promove uma versão estável. O `versioning.yml` e o `deploy.yml` dependem desse caminho.
- **A `closed-testing` só recebe commits da `stag`** (`git push origin origin/stag:closed-testing`), e só quem decide o produto envia. Cada push coloca a rc daquele commit no teste fechado da Google Play e a manda para revisão (`closed-testing.yml`). Nunca faça commit direto nela nem abra PR para ela.
- **Nunca empilhe PRs** (um PR apontando para a branch de outro, ou cadeias como "17 → 18 → 21"). Cada PR sai da `stag` e é independente. Se um item depende de outro, espere o primeiro entrar na `stag`.
- **Um assunto por PR.** Um jogo novo, uma correção, uma migração. Uma correção pequena encontrada no caminho (por exemplo, um teste instável que atrapalha o seu PR) pode ir junto; diga isso na descrição.
- **O nome da branch descreve o trabalho:** `feat/<jogo>`, `fix/<assunto>`, `docs/<assunto>`, `test/<assunto>`, `build/<assunto>`.
- **Não crie branches temporárias no GitHub** (como `wip/*`) só para guardar trabalho. Elas ficam para trás e alguém precisa apagá-las à mão.

## Commits
- **Mensagem no padrão Conventional Commits** (`feat`, `fix`, `docs`, `test`, `refactor`, `perf`, `build`, `ci`), em inglês. O corpo explica o **porquê**. Por quê: o `versioning.yml` calcula a versão do app a partir desses prefixos.
- **Para fechar uma issue,** escreva `Closes #N` no corpo do commit ou no título/corpo do PR. No PR, o `Closes #N` precisa começar a linha (pode ser item de lista, `- Closes #N`); no meio de uma frase ele é ignorado, para um exemplo no texto não marcar a issue errada. O workflow `label-on-stag` marca a issue como "em avaliação (stag)" quando o PR entra.

## Histórico
- **Nunca reescreva o histórico de uma branch que já está no GitHub:** nada de rebase, amend ou force-push. Para atualizar a branch, faça `git merge` da `stag`.
- **O robô `sync-prs` faz merge da `stag` nos PRs abertos sozinho** sempre que a `stag` muda. Por isso, antes de enviar, faça `git pull` da sua própria branch. Se o push for recusado com "fetch first", quase sempre foi o robô: faça o merge, não force.
- **Num conflito nas listas comuns** (`GameId`, `GameContent`, `Thumbnails`, `ScreenshotTest`, `CHANGELOG`), mantenha os dois lados **e compile**. Já aconteceu duas vezes de a união dos lados apagar a `}` que fechava uma função do `ScreenshotTest`.

## Descrição do PR
- **Estrutura:** "What changed" (o que mudou, em tópicos), uma tabela de capturas de tela das telas novas ou mudadas e "Testing" (quais testes, e que o lint e a suíte passaram). Em inglês, como os commits.
- **Imagens:** use a sintaxe Markdown com o **endereço direto** da imagem num commit do próprio PR: `![legenda](https://github.com/fershibli/game-mega-app/raw/<sha>/docs/screenshots/x.png)`, onde `<sha>` é um commit do PR que já tem a captura (o último serve). Por quê: no corpo do PR, um caminho relativo como `docs/screenshots/x.png` não aparece, porque o GitHub o procura a partir da página do PR e não do repositório (foi assim nos PRs 169 e 171). Preso ao commit, o endereço continua mostrando a mesma imagem depois do merge, mesmo que a captura mude ou a branch seja apagada.
- **Confira no site:** antes de pedir a revisão, abra o PR no GitHub e veja se cada imagem aparece.

## Pedir o merge
- **Só com o CI verde no commit atual do PR** e sem conflito.
- **CI vermelho por causa externa** (o Maven Central respondendo 429, um download que falhou): rode o job de novo **uma vez**. Se falhar de novo pela mesma causa, avise no PR. Nunca faça commit vazio nem feche e reabra o PR só para disparar o CI.
- **CI vermelho num teste:** ache a causa e corrija (veja [`05-testes-e-ci.md`](05-testes-e-ci.md)). "Instável" não é causa. Nunca desligue, pule ou coloque um teste em quarentena para ficar verde.
