# 12 — Ação calma: jogos novos

Aprovados; Atravessar vias (PR #179) e Argolas na água (PR #185) já entraram, os outros ainda não começaram. Sempre **calmos**: velocidade baixa no Fácil, pausa automática (`rememberRunning`) e nada de reflexo exigente. Usam `games/arcade/` (`GameTicker`, `Records`, `KeepBest`, `PadButton`) e, depois do item 01, pixel art.

| Jogo | Notas |
|---|---|
| Sinuca | Mirar arrastando e tocar em "Tacar"; mostrar a trajetória prevista no Fácil |
| Boliche | Escolher posição, direção e força com botões grandes; 10 frames |
| Tênis | Contra o computador, com raquete automática que só escolhe a direção |
| Tênis de mesa | Igual ao Tênis, numa mesa vista de cima |
| Futebol de botão | Peteleco arrastando o botão; partida curta |
| Carrom | Peteleco no atacante; 9 peças por lado |
| Corrente de bolinhas | Atirador de bolinhas coloridas numa trilha (estilo "Zuma"), que fica lenta no Fácil |
| Quebra-tijolos | Raquete grande e bola lenta; fases desenhadas |
| Invasores | Naves que descem devagar; sem morte instantânea (escudos) |
| Plataforma | Personagem que anda e pula com botões grandes; fases curtas, sem inimigos rápidos e com pontos de retorno frequentes |
| Atravessar vias | Pedido de quem decide o produto (23/12/2026): "atravessar faixas, atravessar obstáculos... atravessar vias" e "deixar escolher o bichinho". Um bichinho escolhido (pintinho, coelhinho, tartaruga ou ouriço) pula do campo até o jardim, por ruas com carros lentos e rios com troncos; susto tira um coração e volta para a última faixa de grama, nunca para o começo. **Feito** (PR #179) |
| Argolas na água | Pedido de quem decide o produto (23/12/2026): o brinquedo de lembrancinha de festa "de pressão e água para mover argolas", "com toda a física e mecânica de fluidos (não necessariamente todo o cálculo, mas de tal forma que seja convincente, com sprites de bolhas)", pinos em lugares aleatórios e "fundo animado, tipo uns corais e tal, bichinhos bem devagar no fundo". Depois (23/12): "Cada pino poderia ter uma base diferente para indicar quantos pontos ele dá" e modos de física pelo giro do celular (total, parcial, limitada, nenhuma). **Feito** (PR #185): placas de 1, 2 e 3 pontos, quatro modos de giro, "Sem giro" como primeira opção |
| Jogo de ritmo | Pedido de quem decide o produto (24/12/2026): "algo entre Piano Tiles e Guitar Hero". Notas grandes descem devagar até teclas embaixo; errar não para a música. Plano no [item 34](34-jogo-de-ritmo.md); **aguardando decisão** sobre a origem das músicas |
| ~~Pinball~~ | Feito no PR #64; a evolução visual está no item 04 |

## Plataformas (Plataforma da tabela)

Pedido de quem decide o produto (23/12/2026): "aquele jogo plataforma infinito com fases" e "queria que os controles fossem visualmente mais parecidos com supernintendo, uma arte que lembrasse aquele plástico"; depois, "só os botões, não precisa desenhar a carcaça inteira". Feito como **Plataformas** (`games/platforms/`): fases geradas uma após a outra, sem fim, cada uma um pouco mais longa; bandeiras de retorno; um susto (laguinho ou caracol) tira um coração e volta para a última bandeira. Os botões de plástico retrô (cruz, botão redondo e pílula) ficam em `games/arcade/RetroPad.kt` para outros jogos de ação. Em andamento na branch `clean-authorship/project-thread-jv4yt3`.
