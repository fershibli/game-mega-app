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
