# 33 — Fazenda: comedouro automático no cercado

**Origem:** pedido de @fershibli (23/12/2026). **Área:** jogo (Fazenda). **Depende de:** [24](24-fazenda-racao-e-receitas.md) (alimentar os animais) e [26](26-fazenda-melhorias.md) (melhorias). **Status:** feito.

## Problema
Desde o item 24, cada animal só produz alimentado, e alimentar é tocar em cada um (ou usar **Coletar tudo**). Com vários animais, isso vira trabalho repetitivo.

## Solução combinada
- Uma melhoria do cercado, o **comedouro automático**.
- A pessoa escolhe **quanta comida dedicar aos animais**, e eles comem sozinhos dali, sem precisar tocar em cada um.

## Valores escolhidos
Sugestão para quem decide o produto revisar; ficam num lugar só, `FarmUpgradeValues.FEEDER_PRICE` e `FEEDER_PORTIONS` em `FarmUpgrades.kt`.

| O quê | Valor provisório | Por quê |
|---|---|---|
| Preço | 1500 moedas | O mesmo do 1º passo do solo, a primeira melhoria que aparece. |
| Estrelas | 56 (com a ovelha) | É quando a fazenda pode ter os três animais e alimentar um por um começa a pesar. |
| Passos | 1 | O comedouro existe ou não; não tem níveis de visual e não conta para a camionete. |
| Capacidade | 30 porções ao todo | Com 6 animais comendo ração (12 h), dá para mais de dois dias; com a comida da horta (4 h), para quase um dia. |

Alternativas: aparecer com a vaca (19 estrelas) por um preço menor; passos que aumentam a capacidade (30 → 60 → 90), como a lata de iscas do lago; um comedouro que enche sozinho do celeiro até um limite escolhido, em vez de a comida sair do celeiro.

## Como ficou
- **Regras:** `UpgradeTrack.FEEDER` (um passo) guarda `FarmUpgrades.feeder`; o que está no comedouro fica em `FarmWorld.feeder` (item → porções). `FarmRules.putInFeeder`/`takeFromFeeder` movem a comida entre o celeiro e o comedouro, até `FEEDER_PORTIONS` ao todo; só entra a comida e a ração de algum animal.
- **Comer sozinho:** `FarmRules.autoFeed(mundo, agora)` dá a próxima refeição no instante em que a anterior acaba (ração primeiro), na ordem em que cada animal ficou com fome, então tanto faz se a fazenda foi aberta a cada segundo ou depois de um dia. A tela chama a cada segundo, ao abrir, ao tocar num animal e no **Coletar tudo** (antes do celeiro).
- **Escolha:** um animal com os 3 produtos esperando não produz e **não come**: assim o comedouro não esvazia enquanto a pessoa está longe. Ele come assim que os produtos são recolhidos. Pôr comida para um animal que já está com fome o alimenta na hora, sem contar o tempo com fome como produção.
- **Tela:** um cocho de madeira no canto do fundo do cercado, à direita (com comida enquanto tiver alguma). Um toque no cocho, ou o botão **Comedouro** no menu **Comprar** (com "No comedouro: N de 30"), abre a janela: o texto de ajuda, quanto há no comedouro e um cartão para cada comida dos animais que a fazenda tem, com **Tirar 1**, **Pôr 1** e **Pôr tudo**. O cocho fica ao lado de um animal: um toque perto dos dois vai para o que tiver o meio mais perto. Leitores de tela ouvem "Comedouro, No comedouro: 5 de 30, toque para encher".
- **Sem etiqueta (escolha):** testei uma etiqueta "Comedouro" sobre o cocho, como a do moinho, mas não havia lugar perto dele que não cobrisse os balões dos animais ou a casa; ela subia até a altura de "Pedidos", com a agulha atravessando a casa. Por isso o botão ficou no **Comprar**.
- **Saves antigos:** nada muda no formato (`feeder` ausente vale vazio, `upgrades.feeder` ausente vale 0), como no forno.
- **Testes:** `FarmFeederTest` (melhoria, encher e esvaziar, capacidade, refeições em ordem, ração primeiro, animal cheio não come, Coletar tudo, save antigo, lugar do cocho no cercado), `FarmFeederUiTest` (comprar, encher, tirar, abrir pela etiqueta, animal cheio come do comedouro ao ser tocado).
