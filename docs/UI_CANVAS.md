# Canvas do Karacter

## Canvas Engine 2.0

O compilador calcula um plano de layout antes de converter camadas para texto
Adventure. Os layouts suportados sao `ABSOLUTE`, `GRID`, `VERTICAL`,
`HORIZONTAL`, `ANCHOR`, `SPLIT_PANEL`, `CARD_GRID`, `TABBED`, `DETAIL_VIEW`,
`COMPARISON`, `STAT_SLIDERS` e `COMPOSITE`. As coordenadas sao relativas ao
Canvas; a Dialog API nao fornece coordenadas livres de mouse.

Canvas pode herdar outro Canvas e substituir variaveis. Herancas circulares sao
rejeitadas no carregamento. Os temas `medieval`, `dark-fantasy` e `oriental`
ficam em `themes.yml`.

O registro persistente de glifos fica em `resource-pack/glyphs.yml`. A faixa
Unicode privada e alocada de forma estavel e colisoes sao rejeitadas. A
exportacao e administrativa e nao ocorre durante interacoes:

```text
/kracter resourcepack validate
/kracter resourcepack export
```

O exportador cria `pack.mcmeta`, fontes bitmap e manifesto, copiando apenas
texturas configuradas de diretorios externos. Sem pack ou textura disponivel,
o Canvas usa o fallback textual/Dialog.

Comandos de inspeção: `/kracter gui list`, `/kracter gui preview <id>`,
`/kracter gui reload`, `/kracter canvas list`, `/kracter canvas preview <id>` e
`/kracter canvas validate`.

## Sliders nativos de atributos

Na etapa `attributes`, cada atributo registrado gera um
`DialogInput.numberRange` nativo. O valor inicial vem do rascunho, o limite vem
das regras existentes de atributos, o passo padrao e `1.0` e a largura e
`300`. O botao `Confirmar atributos` le os valores pelo
`DialogResponseView.getFloat`, valida custo, pontos e limites no servidor e so
entao conclui a etapa.

O renderizador `CANVAS` é uma camada visual compilada para o corpo de um Dialog nativo do Paper. Ele não cria uma tela independente no cliente e não captura coordenadas livres do mouse: a interação continua usando botões e inputs nativos do Dialog.

## Ativação por etapa

```yaml
stages:
  race:
    interface:
      type: CANVAS
      canvas:
        id: race-selection
        width: 320
        height: 180
        strategy: DYNAMIC
        fallback-renderer: DIALOG
```

As definições ficam em `plugins/Karacter/canvas.yml`, preservando `interfaces.yml` e os arquivos de dados existentes:

```yaml
canvases:
  race-selection:
    width: 320
    height: 180
    strategy: DYNAMIC
    theme: default
    layout:
      type: ABSOLUTE
      padding: 8
    layers:
      - id: title
        type: TEXT
        x: 12
        y: 10
        text: "<gold>Escolha sua raça"
      - id: points
        type: TEXT
        x: 12
        y: 30
        text: "Pontos: %karacter_available_points%"
```

## Camadas disponíveis

`TEXT`, `TEXTURE`, `PANEL`, `ICON`, `PROGRESS_BAR`, `SEPARATOR`, `GROUP`, `CONDITIONAL`, `REPEAT`, `SPACER` e `STAT` são aceitos pelo compilador. `TEXT` usa MiniMessage. `REPEAT` com `source: attributes` cria uma linha para cada atributo registrado em `attributes.yml`, sem fixar nomes no código.

Uma camada `TEXTURE` pode receber `font` e `glyph` para usar uma fonte bitmap fornecida pelo Resource Pack. Sem o pack, `fallback` é mostrado:

```yaml
- id: race-icon
  type: TEXTURE
  x: 12
  y: 52
  texture: karacter:gui/races/human
  font: karacter:canvas
  glyph: "\uE000"
  fallback: "[human]"
```

As coordenadas são relativas ao Canvas e são convertidas para linhas/colunas de texto, porque a Dialog API não oferece posicionamento absoluto de pixels. Largura e altura controlam o corpo lógico e não a escala da interface do jogador.

## Fallback

`fallback-renderer: DIALOG` mantém a interface funcional quando a definição não existe ou quando o Resource Pack não está carregado. O servidor não gera Resource Packs durante alterações de atributos; o Canvas recompõe apenas os componentes textuais e os callbacks nativos.

`CanvasRegistry` também expõe validação de referências de fontes e texturas em um diretório externo. A validação é somente leitura e exige o namespace configurado em `assets/<namespace>/`, portanto não sobrescreve recursos de outros plugins.

O arquivo `canvas.yml` incluído contém os exemplos `race-selection` e `attribute-distribution`.
