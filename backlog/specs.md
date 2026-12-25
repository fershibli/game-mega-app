# Backlog — Mili Games

Tudo o que está pendente, com uma especificação por arquivo em [`items/`](items/). Antes de pegar um item, leia o [hand-off](HANDOFF.md): ele explica o fluxo de trabalho, as armadilhas conhecidas e quais itens podem andar em paralelo sem conflito.

Status: `livre` (ninguém pegou), `em andamento` (diga a branch), `aguardando decisão` (só a dona do produto resolve), `feito`.

## Itens

| # | Item | Área | Depende de | Status |
|---|---|---|---|---|
| 01 | [Base de pixel art compartilhada](items/01-pixel-art-base.md) | visual | — | feito |
| 02 | [Fazenda em pixel art isométrico](items/02-fazenda-pixel-art.md) | visual | 01 | feito |
| 03 | [Trilha da vida com cara de tabuleiro](items/03-trilha-tabuleiro.md) | visual | 01 | feito |
| 04 | [Pinball: pixel art e mais elementos](items/04-pinball-visual.md) | visual + jogo | 01 | feito |
| 05 | [Estacionamento em pixel art](items/05-estacionamento-pixel-art.md) | visual | 01 | feito |
| 06 | [Batalha naval: navios e papel cartográfico](items/06-batalha-naval-carta.md) | visual | — | feito |
| 07 | [RPG "Jornada"](items/07-rpg-jornada.md) | jogo novo (grande) | 01 | feito |
| 08 | [Lições do tutorial interativo para outros jogos](items/08-tutoriais.md) | tutorial | — | em andamento: 1º lote (Buraco, Sudoku, Mahjong) e 2º lote (Damas, Palavras cruzadas, PR #161) feitos; próximos lotes livres |
| 09 | [Jogos novos de cartas](items/09-jogos-cartas.md) | jogos novos | — | em andamento: Dominó (PR #199) e Canastra (PR #208) feitos; Tranca (branch `clean-authorship/project-thread-jdqf3v`); os outros livres |
| 10 | [Jogos novos de tabuleiro](items/10-jogos-tabuleiro.md) | jogos novos | — | livre |
| 11 | [Quebra-cabeças novos](items/11-quebra-cabecas.md) | jogos novos | — | livre |
| 12 | [Ação calma: jogos novos](items/12-acao-calma.md) | jogos novos | 01 (visual) | em andamento: Atravessar vias (PR #179), Argolas na água (PR #185) e Pula Gatinho (PRs #190, #196 e #198) feitos; os outros livres |
| 13 | [Passatempos novos](items/13-passatempos.md) | jogos novos | 01 | em andamento: Aquário feito (PR #178); Colorir livre |
| 14 | [Documentação técnica nos outros idiomas](items/14-docs-tecnicas.md) | docs | — | feito |
| 15 | [Revisão dos dicionários](items/15-dicionarios.md) | conteúdo | — | aguardando decisão |
| 16 | [Dívida técnica e CI](items/16-divida-tecnica.md) | engenharia | — | livre (429, testes sem espera, v2 dos testes e avisos feitos; faltam as branches `wip/*`) |
| 17 | [Decisões que esperam a dona do produto](items/17-decisoes.md) | produto | — | aguardando decisão |
| 18 | [Timer só começa depois que o jogo carrega](items/18-timer-so-apos-carregar.md) | bug (jogos com tempo) | — | feito |
| 19 | [Recomeçar com confirmação nos jogos com tempo](items/19-recomecar-com-confirmacao.md) | jogos com tempo | 18 | feito |
| 20 | [Pinball: botões maiores, sem pausa e com Tilt](items/20-pinball-botoes-e-tilt.md) | jogo | — | feito |
| 21 | [Fazenda: versão do save e migração](items/21-fazenda-versao-do-save.md) | jogo + salvamento | — | feito |
| 22 | [Fazenda: progressão mais longa](items/22-fazenda-progressao-mais-longa.md) | jogo | 21 | feito |
| 23 | [Fazenda: "Coletar tudo" e "Regar tudo" pagos](items/23-fazenda-coletar-e-regar-pagos.md) | jogo | 21 | feito |
| 24 | [Fazenda: alimentar os animais, ração e receitas secretas](items/24-fazenda-racao-e-receitas.md) | jogo | 21, 22, 26 | feito |
| 25 | [Fazenda: construções como botões](items/25-fazenda-construcoes-como-botoes.md) | jogo + visual | — | feito |
| 26 | [Fazenda: melhorias](items/26-fazenda-melhorias.md) | jogo | 21, 22 | feito |
| 27 | [Fazenda: evolução visual das construções](items/27-fazenda-evolucao-visual.md) | visual | 26 | feito |
| 28 | [Fazenda: pedidos mais desafiadores](items/28-fazenda-pedidos-desafiadores.md) | jogo | 21, 24, 26 | feito |
| 29 | [Fazenda: fazenda maior com rolagem](items/29-fazenda-maior-com-rolagem.md) | jogo + tela | 26 | feito |
| 30 | [Janelas (diálogos) seguem o tamanho da letra](items/30-dialogos-tamanho-da-letra.md) | acessibilidade | — | feito (letreiro) |
| 31 | [Fazenda: objetos que ocupam mais de um tile](items/31-fazenda-objetos-de-varios-tiles.md) | motor da cena | — | feito |
| 32 | [Fazenda: forno a lenha ao lado do moinho](items/32-fazenda-forno-a-lenha.md) | jogo + visual | 31 | feito |
| 33 | [Fazenda: comedouro automático no cercado](items/33-fazenda-comedouro-automatico.md) | jogo | 24, 26 | feito |
| 34 | [Jogo de ritmo: notas que descem até as teclas](items/34-jogo-de-ritmo.md) | jogo novo + som | 01 | aguardando decisão (17.16 e 17.17) |
| 35 | [Jornada: ficha do personagem (modo simplificado)](items/35-jornada-ficha-do-personagem.md) | jogo + tela | 07 | feito |
| 36 | [Jornada: modo clássico](items/36-jornada-modo-classico.md) | jogo | 35 | livre depois do 35 |
| 37 | [Jornada: modo avançado (mapa andável)](items/37-jornada-modo-avancado-mapa.md) | jogo (grande) | 36 | livre depois do 36 |

### Fazenda (issue #111): ordem sugerida

Os itens 21 a 29 vêm da issue [#111](https://github.com/fershibli/game-mega-app/issues/111), dividida a pedido do autor. Ordem: **21 e 22 primeiro** (os mais urgentes), depois **23 e 25** (independentes), **26**, então **24, 27, 28 e 29**.

Todos feitos. Depois, a cara final que a issue pede entrou em cinco PRs (23/12/2026): prédios isométricos maiores (#181), caixa postal ao lado da camionete e um caminhão por tile (#184), casa e celeiro crescendo para os lados (#186), conquistas das melhorias do moinho (#187) e o lago que cresce até virar piscina (#188). A issue segue aberta até a dona do produto conferir.

## Recusados (não fazer)

Pôquer, Damagol, visual de Tetris, Corrida, Bingo.
