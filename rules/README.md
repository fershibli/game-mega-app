# Regras

Cada regra existe porque algo deu errado (ou quase) na história do projeto. O "porquê" vem junto, para que a regra seja entendida e não só seguida. O contexto geral do projeto e quem decide o quê estão no [`AGENTS.md`](../AGENTS.md).

| Arquivo | Assunto |
|---|---|
| [01-git-e-prs.md](01-git-e-prs.md) | Branches, commits, PRs e merge |
| [02-produto.md](02-produto.md) | O público (pessoas idosas) e o que o app nunca faz |
| [03-codigo.md](03-codigo.md) | Arquitetura, salvamento, desempenho, dependências |
| [04-textos-e-idiomas.md](04-textos-e-idiomas.md) | Os 10 idiomas, "Aprenda a jogar", dicionários |
| [05-testes-e-ci.md](05-testes-e-ci.md) | Testes, CI e como diagnosticar falhas |
| [06-visual-e-acessibilidade.md](06-visual-e-acessibilidade.md) | Desenho, cores, toque, modos de exibição |
| [07-pronto.md](07-pronto.md) | Checklist de "pronto" antes de pedir o merge |

**Prioridade em caso de conflito:** pedido explícito de quem decide o produto > `rules/` > `backlog/HANDOFF.md` > costume do código existente.

**Palavras:** "deve" e "nunca" são obrigatórios; "prefira" é o padrão, que pode ter exceção justificada no PR.

## Termos usados nas regras

- **Quem decide o produto:** as pessoas indicadas no [`AGENTS.md`](../AGENTS.md#quem-decide).
- **`stag`:** a branch de integração. Todo PR entra nela; a `main` só recebe a `stag` quando sai uma versão estável.
- **Listas comuns:** os lugares onde todo jogo novo acrescenta uma linha (`GameId`, os `when` de `GameContent.kt` e `Thumbnails.kt`, `ScreenshotTest.kt`, `CHANGELOG.md`). Veja [`03-codigo.md`](03-codigo.md#listas-comuns).
- **Mundo duradouro:** jogo sem nível e sem fim (Pet, Fazenda, Jornada), guardado no `WorldStore`. "Novo jogo" nunca apaga um mundo.
- **Ritmo e Animações:** configurações do app (`currentPace`, `currentMotion`) que controlam toda pausa e toda animação.
