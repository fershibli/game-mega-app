# 02 — Produto: para quem é o app

O **Mili Games** é para pessoas idosas. Cada decisão passa por esta pergunta: **uma pessoa de 75 anos, sem pressa e com a vista cansada, consegue e gosta de fazer isso?**

## Sempre
- **Calma:** nada de reflexo rápido nem tempo correndo, a não ser que a pessoa escolha (o "contra o relógio" é uma opção, nunca o padrão). Os jogos de ação são lentos no Fácil.
- **Ritmo e animações:** toda pausa e toda animação seguem as configurações de Ritmo e Animações (`currentPace`, `currentMotion`). Nenhum `delay` fixo. Por quê: cada pessoa ajusta a velocidade do app nas configurações.
- **Nada de castigo pesado:** ninguém volta ao início, ninguém "morre" de forma violenta, ninguém perde o que construiu. Perder na Jornada (o RPG) leva à estalagem. Na Trilha da vida, ninguém volta à partida.
- **Mundos duradouros** (Pet, Fazenda, Jornada) **nunca se perdem** com "Novo jogo". Ficam no `WorldStore`.
- **Jogos em movimento começam pausados** e pausam sozinhos quando a pessoa sai do app ou abre as configurações.
- **O computador nunca olha informação escondida** (cartas na mão, frota, peças viradas). A IA só usa o que um jogador veria.
- **Uma página antes de jogar:** a página do jogo mostra a figura, Aprenda a jogar e todas as perguntas que o jogo tem (regras, quem joga, nível, mesa, partida, tempo), cada uma numa fileira de botões grandes, com as respostas da última vez naquele jogo já marcadas. Um toque em Jogar começa. Só as perguntas que o jogo tem; uma pergunta que não vale para a escolha feita (o nível revezando o celular) some. Por quê: com uma pergunta por tela, um jogo levava até 6 toques para começar (item 15 de [`17-decisoes`](../backlog/items/17-decisoes.md)).
- **Linguagem gentil e simples.** Na forca virou uma flor que perde pétalas; nunca imagem de enforcamento, de violência ou de morte. Na Jornada, os inimigos "fogem" ou "desmaiam".

## Nunca
- **Nunca o número 1000 na tela** (textos, níveis, pontuação, metas). É um pedido explícito de quem decide o produto. Vale para o que a pessoa vê: um dicionário com mais de mil palavras, por exemplo, não é problema.
- **Nunca nomes ou visual de jogos comerciais.** Use nomes genéricos ("Quatro em linha", "Pinball", "Estacionamento"), e nada de personagens, arte, música ou fases copiados. Uma ideia genérica pode, uma cópia não. Por quê: uma reclamação de marca na loja derruba o app inteiro, não só um jogo (veja `docs/en/trust.md`).
- **Nunca os jogos recusados** por quem decide o produto: Pôquer, Damagol, visual de Tetris, Corrida, Bingo.
- **Nunca peça nem grave segredos** (chaves de assinatura, tokens) no código, nos commits, nas issues ou nos PRs. A assinatura do app usa os secrets do GitHub.
- **Nunca dados pessoais** de ninguém (nomes de família, endereços, telefones) no repositório. Ele é público.

## Decisões
- **Mudanças de comportamento que a pessoa percebe** (o que aparece, o que se perde, o que muda de lugar) e escolhas de produto passam por quem decide o produto. Registre a pergunta em `backlog/items/17-decisoes.md` e não implemente antes da resposta.
- **O retorno de quem decide o produto vira item do backlog**, com as palavras da pessoa citadas: por exemplo, "esperava um visual mais pixel art".
