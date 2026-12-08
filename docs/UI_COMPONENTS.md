# Componentes

Componentes implementam `UIComponent` e fornecem identidade, slot, visibilidade e um `ItemStack` calculado a partir de `UIContext`.

Componentes disponíveis:

- `ButtonComponent`: item clicável que dispara uma `UIInputAction`.
- `TextComponent`: texto apresentado como item informativo.
- `ItemComponent`: item configurável para representar uma opção.
- `ProgressBarComponent`: barra textual de um valor controlado.
- `SelectorComponent`: opção selecionável com destaque.
- `AttributeComponent`: valor atual e limite de um atributo.

`UIContext.resolve` suporta somente variáveis explícitas e seguras: `{player}`, `{uuid}`, `{stage}`, `{race}`, `{name}` e `{remaining_points}`. O YAML não executa expressões, métodos ou código arbitrário.

Renderizadores externos podem consumir os mesmos componentes ou usar `UIContext.options()` para renderizar opções dinâmicas.
