# Layouts

Os layouts são registrados pelo `UIManager` e recebem o `UIContext` e os componentes atuais.

## GRID

Distribui componentes por slots de inventário. É o layout padrão das GUIs legadas e adequado para componentes de item e botões.

## VERTICAL

Posiciona opções em uma coluna vertical no renderer holográfico. O espaçamento é controlado em `hologram.carousel.spacing` para manter um único formato de configuração entre layouts espaciais.

## CAROUSEL

Mostra uma janela central de opções. A opção selecionada fica no centro; as opções vizinhas são reduzidas e posicionadas lateralmente. A quantidade de entidades é limitada por `visible-items` e reutilizada durante a navegação.

## ATTRIBUTE_BARS

Distribui componentes de atributo em linhas de inventário. A GUI de atributos existente usa a mesma configuração para barras, contador, presets, custo progressivo, Shift e botões de adicionar/remover.

## Criando um layout

Implemente `UILayout` e registre-o:

```java
plugin.ui().registerLayout(new MeuLayout());
```

O identificador retornado por `id()` deve ser o mesmo valor usado em `interfaces.yml`.
