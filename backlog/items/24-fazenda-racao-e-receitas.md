# 24 — Fazenda: alimentar os animais, ração no moinho e receitas secretas

**Issue:** [#111](https://github.com/fershibli/game-mega-app/issues/111). **Área:** jogo (Fazenda). **Depende de:** [21](21-fazenda-versao-do-save.md), [22](22-fazenda-progressao-mais-longa.md) e [26](26-fazenda-melhorias.md) (melhorias do moinho).

## Problema
Depois de concluir as conquistas o jogo perde o interesse: só se acumulam moedas. Os animais produzem sem precisar de cuidado, e o moinho tem poucas receitas.

## Solução combinada
- **Alimentar os animais:** o animal **só produz se for alimentado**; sem alimento, não há produto.
- **Cada animal come um alimento diferente.** Por isso as **conquistas passam a ser ordenadas** por esse alimento (o animal só faz sentido quando o alimento dele já pode ser obtido). A ordem exata fica **a definir**, junto com o item 22.
- **Ração específica no moinho**, com **receitas específicas** (mecânica do tipo Minecraft e outros jogos: combinar ingredientes).
- **Outras receitas para descobrir**, por **tentativa e erro**: os **ingredientes não são mostrados**; o jogador testa combinações e descobre. Receitas já descobertas ficam registradas.
- Os produtos de receita também alimentam os pedidos (item [28](28-fazenda-pedidos-desafiadores.md)).

### Pontos em aberto (a definir com a dona do produto)
- Quanto alimento cada animal consome e de quanto em quanto tempo.
- Como o jogador sabe o que o animal quer (sugestão: o balão do animal mostra o alimento com ícone grande, sem pressa e sem castigo: o animal só espera).
- Quantas receitas secretas e quais dicas (sugestão: nenhuma dica de ingrediente, só o resultado "descoberta!").

## Notas técnicas
- Hoje o moinho tem `Mill`/`MillJob` e `Recipe` (uma entrada, uma saída); a capacidade e o número de ingredientes vêm das melhorias do item 26.
- Efeito no save: `Pen` e `Mill` ganham campos novos com valor padrão; migração no item 21.
- Respeitar a regra de produto: nada de castigo nem pressa.

## Pronto quando
- [ ] Animal sem alimento não produz; alimentado, produz como hoje.
- [ ] Cada animal tem um alimento próprio e as conquistas seguem essa ordem.
- [ ] O moinho faz ração com receitas específicas.
- [ ] Há receitas extras sem ingredientes expostos; descobrir uma a registra.
- [ ] Nenhuma tela mostra os ingredientes das receitas não descobertas.
- [ ] Textos nos 10 idiomas, "Aprenda a jogar" atualizado, capturas em claro e escuro.

## Testes esperados
- `FarmTest`: produção só com alimento; receitas de ração; combinação certa e errada; descoberta registrada; migração de saves.
- `FarmUiTest`: o fluxo de alimentar e o de descobrir uma receita.

## Arquivos prováveis
- `games/farm/FarmEngine.kt` (`Animal`, `Pen`, `Recipe`, `Mill`, `FarmRules`)
- `games/farm/FarmGame.kt` (`MillDialog`, cartões dos animais)
- `games/farm/FarmPixels.kt` (ícones das rações e dos novos produtos)
- `res/values*/strings_farm*.xml` e `docs/<lang>/games/farm.md`

## Valores escolhidos
Sugestão para a dona do produto revisar. Os números ficam num só lugar: `FarmFood` (tempos), `Animal` (comida e ração de cada um), `Item` (preços) e `Recipe` (receitas) em `FarmEngine.kt`.

**A tabela de estrelas do item 22 não mudou.** Cada animal come uma planta que já abre antes dele (alface 0 ≤ galinha 6, milho 10 ≤ vaca 19, cenoura 3 ≤ ovelha 56), então as conquistas já seguem a ordem da comida sem trocar nenhum número (há teste para isso). Trocar a galinha pelo milho (a comida "natural" dela) obrigaria a inverter galinha e milho na tabela; preferi não mexer.

| Animal | Come | Uma porção dura | Ração do moinho | Uma porção dura |
|---|---|---|---|---|
| Galinha | Alface | 4 h | Ração de galinha | 12 h |
| Vaca | Milho | 4 h | Ração de vaca | 12 h |
| Ovelha | Cenoura | 4 h | Ração de ovelha | 12 h |

- **Quanto e de quanto em quanto tempo:** uma porção por vez. A comida (uma planta) alimenta por **4 horas** e a ração por **12 horas** (com ração, duas refeições por dia bastam). Alimentado, o animal produz exatamente como antes. Com fome, só espera: o produto que estava fazendo para onde estava e continua quando ele come, o que já estava pronto continua esperando, e nunca perde corações, adoece ou sai da fazenda.
- **Animal novo** chega alimentado por 4 horas (o vendedor deu uma porção), para a pessoa ver a produção antes de aprender a alimentar.
- **Saves antigos:** os animais começam alimentados por 12 horas.

| Receita | Tipo | Ingredientes | Tempo | Vende por | Precisa do moinho com |
|---|---|---|---|---|---|
| Fubá | básica | 2 milho | 10 min | 22 | — |
| Farinha | básica | 2 trigo | 12 min | 26 | — |
| Ração de galinha | ração | 1 milho, 1 trigo | 8 min | 20 | 1 melhoria |
| Ração de vaca | ração | 1 milho, 1 cenoura | 8 min | 16 | 1 melhoria |
| Ração de ovelha | ração | 1 trigo, 1 cenoura | 8 min | 18 | 1 melhoria |
| Queijo | secreta | 1 leite | 15 min | 40 | — |
| Pudim | secreta | leite, ovo | 20 min | 60 | 1 melhoria |
| Bolo | secreta | leite, ovo, farinha | 30 min | 110 | 2 melhorias |
| Torta de morango | secreta | leite, ovo, farinha, morango | 40 min | 150 | 3 melhorias |
| Bolo de festa | secreta | leite, ovo, farinha, morango, fubá | 60 min | 220 | 4 melhorias |

- **Passos de receita do item 26:** o moinho mistura `1 + melhorias` ingredientes **diferentes** (`FarmRules.recipeIngredients`), e agora isso vale: a ração pede 2 e as secretas de 1 a 5. A linha da melhoria do moinho passou a dizer "Ao mesmo tempo: 2 · Ingredientes: 2".
- **Quantas secretas:** 5, uma para cada tamanho. **Cada uma é a anterior com mais um ingrediente** (um de cada): a primeira se acha testando um item por vez, e cada nova está a um ingrediente da última descoberta, que fica listada com os ingredientes. Sem isso, achar uma de 5 ingredientes entre mais de 20 itens seria impossível por tentativa. A tela de mistura dá só essa dica geral ("cada receita secreta é a anterior com mais um ingrediente"), nunca um ingrediente.
- **Valem a pena:** o que fazem vende por pelo menos 1,5 vez o que vai nelas (o queijo por quase o dobro do leite, o bolo de festa por mais que o dobro).
- **Pedidos:** os vizinhos continuam pedindo fubá e farinha, nunca ração. Pedir os produtos das receitas secretas fica para os pedidos mais desafiadores do item 28. Testei colocá-los já nos pedidos: as estrelas vinham mais depressa (a rede chegava um dia antes para a jogadora ávida e quase dois para a calma), o que desfazia a progressão combinada no item 22.

**Balanceamento** (`FarmBalanceTest`): o jogador simulado agora alimenta os animais (toca no animal com fome ou usa "Coletar tudo", que alimenta), guarda no celeiro uma porção da comida e da ração de cada animal (plantando e moendo o que falta), mói a ração quando o moinho permite e testa a próxima receita secreta assim que o moinho a comporta (simula quem a descobre). Todas as conquistas, todas as melhorias e as cinco receitas secretas são alcançadas. Antes e depois (a fazenda começa à 0h do dia 1):

| Marco | Ávida (5 min, 7h–23h): antes | depois | Sem parar (2 min): antes | depois | Calma (1 h, 8h–22h): antes | depois |
|---|---|---|---|---|---|---|
| Moinho | dia 1, 17h30 | dia 1, 17h20 | dia 1, 21h26 | dia 1, 21h30 | dia 3, 12h | dia 3, 10h |
| Lago | dia 3, 10h | dia 3, 10h40 | dia 2, 17h26 | dia 2, 17h42 | dia 6, 12h | dia 5, 20h |
| Rede do lago | dia 6, 7h20 | dia 6, 7h15 | dia 4, 4h48 | dia 4, 5h04 | dia 11, 9h | dia 10, 19h |
| Moinho completo | dia 8, 14h25 | dia 8, 14h25 | dia 3, 4h30 | dia 3, 4h44 | dia 32, 19h | dia 32, 11h |
| Lago completo | dia 16, 8h45 | dia 16, 8h40 | dia 6, 1h34 | dia 6, 1h58 | dia 68, 11h | dia 66, 16h |
| Rede completa | dia 12, 13h10 | dia 12, 12h55 | dia 4, 18h44 | dia 4, 19h02 | dia 50, 17h | dia 49, 17h |
| Primeira ração | — | dia 2, 8h15 | — | dia 1, 21h34 | — | dia 5, 8h |
| Queijo descoberto | — | dia 1, 17h40 | — | dia 1, 21h40 | — | dia 3, 11h |
| Pudim | — | dia 2, 9h15 | — | dia 1, 22h14 | — | dia 5, 8h |
| Bolo | — | dia 3, 19h30 | — | dia 2, 0h02 | — | dia 12, 16h |
| Torta de morango | — | dia 5, 14h10 | — | dia 2, 7h10 | — | dia 19, 10h |
| Bolo de festa | — | dia 8, 15h | — | dia 3, 5h06 | — | dia 32, 17h |
| Animais com fome na chegada | — | 1,1% | — | 0,4% | — | 14,8% |

Alimentar quase não muda o ritmo: a comida custa pouco e, como cada animal guarda no máximo 3 produtos, a fome quase só pesa enquanto se joga. A jogadora calma encontra um animal com fome em cerca de 1 de cada 7 olhadas (é alimentado na hora). As receitas secretas acompanham as melhorias do moinho: a última chega junto com o moinho completo.

## Como ficou
- **Alimentar:** `Pen.fedUntil` guarda quando a refeição acaba. `FarmRules.waiting`/`penProgress` contam a produção só até ali; `FarmRules.feed` dá uma porção do celeiro (a ração, se houver, senão a comida; um animal alimentado não come de novo) e pula o tempo com fome, para o produto continuar de onde parou. `feedAll`, `hungryCount`, `canFeed`, `mealFor`, `wants` e `feedableCount` completam.
- **Como se alimenta (escolha):** **o mesmo toque de sempre no animal** recolhe, alimenta (se estiver com fome e houver comida) e faz carinho, e **"Coletar tudo"** também alimenta todos os animais com fome, depois de colher (a alface que acabou de sair já serve). Não criei um botão "Alimentar todos" à parte: a barra de baixo já tem cinco botões, e um gesto a menos para aprender é melhor para quem joga. Alimentação automática pelo celeiro, sem gesto nenhum, esconderia por que a comida some do celeiro. O cartão diz "Galinha, comeu: Alface · próxima refeição em: 4 h"; sem comida, "Galinha, com fome, come: Alface. Ainda não tem no celeiro: plante e toque no animal de novo." "Coletar tudo" acrescenta "Animais alimentados: 2". O botão acende também quando só há animal com fome e comida no celeiro.
- **Como se sabe o que come:** um **balão de pensamento** (redondo, com duas bolinhas embaixo, diferente do balão de produto) com o desenho da comida aparece sobre o animal com fome; se houver ração no celeiro, mostra a ração. Se ele também tem produto esperando, os dois balões ficam lado a lado. A descrição para leitores de tela diz "com fome, come: Alface". **Comprar animal** e a aba **Conquistas** dizem o que cada animal come ("Come: Alface").
- **Moinho:** o cartão lista as receitas conhecidas (básicas, rações e secretas já descobertas, estas com o rótulo **Receita secreta**), cada uma com todos os ingredientes e quanto há no celeiro. Uma receita grande demais para o moinho fica à vista com o botão **Precisa melhorar o moinho**. Logo abaixo da fila: "Receitas secretas descobertas: 1 de 5" e o botão **Experimentar uma mistura**.
- **Experimentar uma mistura:** cada item do celeiro vira um botão grande (desenho, nome e quantidade; escolhido, ganha moldura grossa, fundo de destaque e um ✓, e os leitores de tela ouvem o estado de caixa marcada). Escolhe-se até o número que o moinho mistura (os outros ficam apagados, com a frase "O moinho mistura no máximo: N"), e **Moer a mistura** tenta (`FarmRules.tryMix`). Mistura errada: "Essa mistura não vira nada. Nada foi gasto: tente outra!" e nada sai do celeiro. Receita conhecida: começa ("No moinho: Fubá"); faltando quantidade, diz o que falta. Secreta: "Descoberta! Receita nova: Queijo", fica guardada em `FarmWorld.discovered` e passa para a lista do cartão. Fila cheia: avisa e não gasta nada. Fechar volta ao cartão do moinho.
- **Nenhuma tela mostra ingredientes de receita não descoberta:** as secretas não aparecem no cartão nem no "Aprenda a jogar" (que só conta que são 5, de 1 a 5 ingredientes, cada uma a anterior com mais um); a mistura errada não diz se chegou perto.
- **Desenhos (só os da comida, para não esbarrar no item 27):** três sacos de ração com padrões próprios (grãos, manchas de vaca, cachinhos de lã, para a cor nunca ser a única pista), queijo, pudim, bolo, torta de morango e bolo de festa, e o balão de fome. Ficam em `FarmFoodPixels.kt`; `FarmPixels.kt` só ganhou a soma ao mapa de produtos e o desenho do balão no cercado.
- **Save:** `FarmRules.SAVE_VERSION = 3`. A migração da versão 2 para a 3 só põe `fedUntil` = agora + 12 h em cada animal; o resto fica igual (testes com um save v2 em JSON e com o save mais antigo, idempotência e ida e volta pelo JSON). `fedUntil` ausente vale como alimentado, então nenhum formato antigo quebra.
- **Fazenda travada:** o "resgate" (moedas para a alface quando nada mais rende) agora ignora animais com fome sem nada pronto.
- Testes: `FarmFeedTest` (produção só com comida, pausa e retomada, ração antes da comida, comida própria aberta antes do animal, "Coletar tudo" alimentando, receitas únicas, ração só com melhoria, cadeia das secretas, mistura errada e certa, descoberta guardada, fila cheia, migração v2), `FarmBalanceTest` (as três formas de jogar alimentam, moem ração, descobrem as 5 secretas e alcançam tudo), `FarmFeedUiTest` (tocar na galinha com fome, sem comida, "Coletar tudo" alimentando, mistura errada e descoberta do queijo, ração esperando a melhoria; passou 3 vezes seguidas).
