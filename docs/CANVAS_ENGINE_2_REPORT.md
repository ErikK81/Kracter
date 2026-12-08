# Canvas Engine 2.0 — status tecnico

## Implementado

- `GlyphRegistry` persistente em faixa Unicode privada, com deteccao de
  colisoes, largura, altura, ascent, fonte e textura.
- `ResourcePackEngine` com configuracao de namespace, packs externos somente
  para leitura, validacao, exportacao de `pack.mcmeta`, fontes bitmap,
  manifesto e fallback Dialog.
- `CanvasLayoutEngine` com ABSOLUTE, GRID, VERTICAL, HORIZONTAL, ANCHOR,
  SPLIT_PANEL, CARD_GRID, TABBED, DETAIL_VIEW, COMPARISON, STAT_SLIDERS e
  COMPOSITE.
- Templates com variaveis, heranca e rejeicao de referencias circulares.
- Temas globais reutilizaveis com exemplos medieval, dark fantasy e oriental.
- Compilador grafico separado dos componentes interativos nativos do Dialog;
  suporte a glyph-id registrado e fallback textual.
- Sliders nativos `DialogInput.numberRange` para todos os atributos, com
  valores iniciais do rascunho e leitura server-side por `DialogResponseView`.
- Comandos administrativos `gui`, `canvas` e `resourcepack` com listagem,
  preview informativo, validacao e exportacao.
- Configuracoes demonstrativas para raca, atributos e individualidades.

## Verificacao

Testes unitarios adicionados para estabilidade/colisao de glifos, layouts e
templates. A compilacao direta dos fontes Java foi concluida. `mvn -o test`
continua bloqueado antes da compilacao porque o ambiente nao possui em cache
`maven-resources-plugin:3.3.1`.

## Ainda depende de Minecraft

Nao foi possivel validar nesta sessao a aparencia real dos PNGs, ascent por
cliente, escala da GUI, sobreposicao de glifos, carregamento efetivo do pack,
callbacks de Dialog, PlayerInputEvent, Space e reconexao. Use
`docs/CANVAS_MANUAL_TESTS.md`.

## Limites reais

Canvas continua sendo uma camada grafica compilada no corpo de um Dialog. Nao
ha superficie independente, clique por coordenada, captura livre de mouse ou
posicionamento pixel-perfect. Botoes e inputs interativos permanecem nativos.
