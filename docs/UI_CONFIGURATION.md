# Configuração

O arquivo é `plugins/Kracter/interfaces.yml` e é recarregado por `/character reload` (também aceito pelo alias `/kracter reload`). O arquivo controla apresentação; os dados de cada etapa continuam nos arquivos antigos.

## Estrutura mínima

```yaml
stages:
  race:
    interface:
      type: HOLOGRAM
      layout: CAROUSEL
      animation: CAROUSEL
      show-preview: true
      controls:
        previous: W
        next: S
        left: A
        right: D
        confirm: SPACE
      hologram:
        position:
          anchor: CAMERA
          offset-x: 1.8
          offset-y: 0.4
          offset-z: 2.5
        carousel:
          visible-items: 3
          spacing: 0.8
          selected-scale: 1.2
          unselected-scale: 0.75
        selected:
          color: "#55FFFF"
        unselected:
          color: "#AAAAAA"
        animation:
          duration-ticks: 8
```

A etapa de altura também pode usar o renderer holográfico:

```yaml
stages:
  height:
    interface:
      type: HOLOGRAM
      layout: CAROUSEL
      controls:
        previous: A
        next: D
        confirm: SPACE
```

Nesse modo, o Kracter cria uma opção para cada centésimo entre o mínimo e o máximo configurados em `height.yml`. A GUI de inventário continua sendo o fallback padrão.

Valores válidos de `type`: `INVENTORY`, `HOLOGRAM`, `ANVIL`, `DIALOG`, `CANVAS`. `DIALOG` está disponível atualmente para as etapas `race` e `attributes` e usa o diálogo nativo do Minecraft. Em `interface.dialog`, `width` controla a largura do canvas de texto, `columns` a grade de ações, `button-width` a largura dos botões, `mode` aceita `MULTI_ACTION`, `NOTICE` ou `CONFIRMATION`, e `canvas` seleciona a composição visual (`DEFAULT`, `ATTRIBUTE_SLIDE` ou `COMPACT`).

`CANVAS` também está disponível para as etapas de criação, exceto identidade. Ele compõe as camadas declaradas em `canvas.yml` dentro de um Dialog nativo. Consulte [UI_CANVAS.md](UI_CANVAS.md) para os componentes, placeholders, fontes bitmap e fallback.

Valores válidos de `layout`: `GRID`, `VERTICAL`, `CAROUSEL`, `ATTRIBUTE_BARS`.

Valores válidos de `animation`: `NONE`, `FADE`, `SLIDE`, `SCALE`, `CAROUSEL`.

## Atributos

O bloco `attribute-ui` pode ficar em `stages.attributes.interface` ou na raiz para servir como padrão:

```yaml
attribute-ui:
  rows: 6
  show-remaining-points: true
  show-preview: true
  show-progress-bars: true
  progress:
    character: "|"
    length: 10
  controls:
    shift-multiplier: 5
  presets:
    enabled: true
    options:
      balanced:
        name: Equilibrado
        attributes:
          strength: 3
          dexterity: 3
          intelligence: 3
  progressive-costs:
    enabled: false
    ranges:
      - min: 0
        max: 5
        cost: 1
```

Presets são validados contra os IDs, limites e orçamento de `attributes.yml`. No diálogo, o botão `Confirmar` valida e conclui a distribuição; o MMOCore só recebe os valores depois dessa validação.

## Fallbacks

Etapa ausente usa a implementação anterior. Enum inválido, quantidade fora do limite ou layout sem suporte registra a propriedade e a etapa no console e retorna ao valor seguro padrão. Um erro isolado não impede o plugin de iniciar.
