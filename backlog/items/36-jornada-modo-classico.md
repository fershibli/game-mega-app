# 36 — Jornada: modo clássico

**Issue:** [#98](https://github.com/fershibli/game-mega-app/issues/98). **Área:** jogo (Jornada). **Depende de:** [35](35-jornada-ficha-do-personagem.md) (a ficha). **Status:** livre depois do 35.

## A ideia (decisão 17.12)
Os três modos contam **a mesma aventura**, nas mesmas cinco regiões, com os mesmos amigos e chefes; o clássico só acrescenta camadas por cima do simplificado.

## O que fazer
- **Escolha do modo ao criar o herói,** que pode ser trocada depois **na estalagem**, como a dificuldade. Um save antigo começa no simplificado (regra de adaptar saves antigos).
- **Atributos:** os cinco que o jogo já usa (**Vida, Mana, Ataque, Defesa e Velocidade**). **Carisma fica de fora** (talvez no avançado).
- **Derivados**, calculados a partir deles e do equipamento: chance e dano de crítico, ataque mágico e **resistências por elemento** (as armaduras e amuletos podem dar resistência a Fogo, Gelo etc.; os inimigos já têm fraquezas).
- **Evolução:** pontos para distribuir nos atributos e uma **árvore de talentos** no lugar do "escolha um extra" a cada nível.
- **Mochila com limite de espaços** (em vez de peso de carga).
- A ficha (item 35) ganha as seções do clássico: atributos com os pontos livres, derivados e talentos.

## Pontos em aberto (propor tabela no PR)
- Quantos pontos por nível, a forma da árvore de talentos (sugestão: 3 ramos por classe, poucos nós, todos com texto simples) e o tamanho da mochila.
- Como os derivados aparecem sem virar "conta" (sugestão: frase + número pequeno).

## Pronto quando
- [ ] Escolha do modo ao criar o herói e troca na estalagem; save antigo vira simplificado.
- [ ] Pontos, talentos, derivados e mochila funcionando só no clássico; o simplificado continua igual.
- [ ] Textos nos 10 idiomas, "Aprenda a jogar", capturas e testes de regras (`JourneyTest`) e de tela.
