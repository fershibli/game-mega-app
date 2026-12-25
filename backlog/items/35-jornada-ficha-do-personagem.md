# 35 — Jornada: ficha do personagem (modo simplificado)

**Issue:** [#98](https://github.com/fershibli/game-mega-app/issues/98) (de @isabelmaito). **Área:** jogo (Jornada), tela. **Depende de:** 07 (feito). **Status:** feito. **Primeiro dos três modos** (decisão 17.12): simplificado (este), clássico ([36](36-jornada-modo-classico.md)) e avançado ([37](37-jornada-modo-avancado-mapa.md)).

## Problema
Na Jornada não há como ver o que um personagem está usando nem o que cada número faz. Na loja, a pessoa compra uma espada sem saber quanto o ataque melhora.

## O que fazer
- **Ficha ao tocar num personagem**: no grupo, na taverna e na batalha (fora do turno de escolher alvo, para não atrapalhar o toque que escolhe o alvo). Abre num `AppDialog`/`BigDialog` (nunca `Dialog` direto: veja o HANDOFF).
- **Retrato e história:** o desenho grande do personagem, nome, classe (ou papel, para os amigos), nível e a biografia.
  - As biografias dos amigos são as da Isabel (abaixo), traduzidas para os 10 idiomas sem mudar o sentido.
  - O herói ganha uma frase curta por classe; Isabel revisa no PR.
- **Equipamento:** três espaços com desenho, **arma** (ataque), **armadura** (defesa) e **amuleto** (mana), com o nome do item e o que ele acrescenta. Hoje só o herói usa equipamento (`Gear`, `Slot`); nos amigos a seção não aparece.
- **Números:** os cinco que o jogo já usa (**vida, mana, ataque, defesa e velocidade**), cada um com uma frase do que faz ("Velocidade: quem é mais rápido joga primeiro"). Mostra o total e, quando houver, quanto vem do equipamento.
- **Magias e golpes:** a lista do que o personagem sabe, com o custo de mana e a escola (Fogo, Gelo, Luz...), usando os nomes e as cores que a batalha já usa.
- **Na loja:** ao escolher um item, mostrar a diferença com setinhas e palavras ("Ataque: 12 → 15 ▲"), contra o que o herói usa agora. A seta nunca é a única pista (texto e cor juntos).
- Fica de fora (vai para o clássico): atributos base, derivados, talentos, mochila com limite de espaços.

## Biografias (texto da Isabel, na issue #98)
- **Bento:** Ferreiro da vila, de mãos grandes e coração maior ainda. Forjou a primeira espada do herói e resolveu ir junto, porque não deixa amigo sozinho. Na batalha, fica na frente e leva as pancadas por todo mundo.
- **Lia:** Aprendiz de maga que foi estudar o fogo na floresta e se perdeu no meio dos lobos. Fala rápido e se empolga fácil, mas acende fogueira até debaixo de chuva. Suas chamas alcançam todos os inimigos de uma vez.
- **Iara:** A cantora do rio. Os pescadores dizem que a voz dela acalma a correnteza. Depois que o grupo a salvou das piranhas, ela retribui: canta para curar, protege os amigos e deixa os inimigos molhados.
- **Zeca:** Ladino ligeiro das colinas, que jura só pegar o que já estava perdido. Ficou preso entre os gnomos tentando recuperar uma panela de óleo. É sempre o primeiro a agir e volta de toda batalha com alguma coisa no bolso.
- **Tito:** Mago coruja e sobrinho da coruja sábia das ruínas. Estudou tanto que aprendeu a magia do sono, mas ainda cochila no meio das aulas. Foi preso pelas aranhas e agora ajuda o grupo fazendo os inimigos dormirem.
- **Dora:** Barda que andava de castelo em castelo contando as histórias do reino. O Rei das Sombras a trancou no pátio para que ninguém mais cantasse. Sua canção da coragem deixa os golpes de todos mais fortes.

## Pronto quando
- [x] Tocar no herói ou num amigo (grupo, taverna, batalha) abre a ficha; tocar num alvo durante a escolha de alvo continua escolhendo o alvo.
- [x] Biografias nos 10 idiomas; o herói tem a frase da classe.
- [x] A loja mostra a diferença com setinhas e palavras antes de comprar.
- [x] Nada muda no save (a ficha só lê o que já existe).
- [x] "Aprenda a jogar" da Jornada atualizado; claro, escuro, alto contraste e daltonismo; árabe (RTL); alvos de 48 dp; capturas da ficha (herói e amigo) e da loja.

## Testes esperados
- `JourneyTest`: os números da ficha (total e parte do equipamento) e a diferença da loja.
- `JourneyUiTest`: abrir e fechar a ficha no grupo e na batalha; a escolha de alvo não abre a ficha.

## Como ficou
- **Onde abre:** tocar no herói ou num amigo no grupo (embaixo do mapa e na vila), num amigo da taverna (o desenho e o nome; o botão ao lado continua levando ou deixando) e num aliado na batalha. Durante a escolha de alvo o toque só escolhe o alvo; fora dela, abre a ficha, e os turnos dos inimigos e o Automático esperam enquanto ela está aberta. Na lição da batalha a ficha não abre, para não atrapalhar os passos.
- **Janela:** um cartão no meio da tela num `AppDialog` (como os cartões da Fazenda), que rola quando o texto é grande; fecha em **Fechar** ou com um toque fora. O nome usa `DialogTitle` (letreiro se não couber).
- **Conteúdo:** retrato grande com a mesma arte do jogo; nome; a classe do herói ou um título curto do amigo (string nova `journey_<amigo>_title`, como "Ferreiro" e "Cantora do rio", para não repetir a primeira frase da biografia); nível; biografia (as da Isabel, idênticas em português e traduzidas nos outros 9 idiomas; o herói tem uma frase por classe, para a Isabel revisar); equipamento (só o herói), com um desenho novo por peça (`JourneySprites.gear`), o nome e o que acrescenta, ou "Nada ainda" com o desenho apagado; os cinco números com uma frase cada e, entre parênteses, a parte do equipamento; as magias e golpes com a mana e a escola, com os nomes e os ícones da batalha (sobre um quadradinho claro, para o ícone cinza do golpe aparecer no escuro).
- **Loja:** cada peça ganhou o desenho e, quando não está em uso, uma linha por número que muda: "Ataque: 15 → 18 ▲" em verde (cor de sucesso da paleta) ou "Defesa: 14 → 11 ▼" em vermelho (cor de perigo); no daltonismo, azul e laranja. Leitores de tela ouvem "Ataque sobe de 15 para 18". No árabe a seta é "←", porque a frase corre da direita para a esquerda.
- **Regras:** `Journey.sheet` (total e parte do equipamento), `Journey.gearChange` (antes e depois, só o que muda), `Journey.gearStats`, `Journey.wornIn` e `Journey.spellsOf`, em Kotlin puro. Nada muda no save.
- **Miniatura:** não mudou; a ficha é uma janela por cima do jogo e o visual da Jornada continua o mesmo.
