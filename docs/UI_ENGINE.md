# Kracter UI Engine

## Seleção e confirmação em Dialog

O clique em uma opção de um Dialog apenas atualiza a seleção no mesmo Dialog.
Ele não abre automaticamente a próxima etapa. A confirmação é feita pelo
botão `Confirmar` ou pela ação configurada para `CONFIRM` — por padrão, Space —
mantendo a navegação independente do renderizador.

O Kracter UI Engine é uma camada de apresentação para as etapas do criador de personagens. Ele controla renderizadores, layouts, componentes, ações e o ciclo de vida da interface sem duplicar o estado mantido por `CharacterCreationSession`.

## Arquitetura

- `UIManager`: carrega `interfaces.yml`, registra extensões e encaminha sessões.
- `UIEngine`: mantém renderizadores, layouts e uma sessão ativa por jogador.
- `UISession`: ciclo de vida individual, seleção, input, animações e limpeza.
- `UIContext`: acesso controlado ao jogador, etapa, rascunho e variáveis permitidas.
- `UIRenderer`: contrato para `INVENTORY`, `HOLOGRAM`, `ANVIL`, `DIALOG` e `CANVAS`; a etapa de identidade também mantém sua validação legada da bigorna.
- `UILayout`: contrato para `GRID`, `VERTICAL`, `CAROUSEL` e `ATTRIBUTE_BARS`.
- `StageUIAdapter`: conecta as opções existentes de raça, altura, equipamentos e individualidades ao motor.

O estado de criação continua em `CreationProgress`. O motor apenas apresenta e encaminha ações; a validação de negócio continua nas GUIs e gerenciadores existentes.

## Ciclo de vida

1. A sessão cria um `UIContext`.
2. `UIManager.open` fecha qualquer interface anterior do jogador.
3. O renderer cria e atualiza seus recursos.
4. Inputs são convertidos para `UIInputAction`.
5. O fechamento interrompe animações e remove inventários ou entidades Display.

As entidades holográficas são criadas uma vez por sessão e removidas em `close`. Cada entidade é ocultada dos demais jogadores.

`SLIDE` usa a duração de teleporte nativa do Display, `SCALE` usa `Transformation` e `FADE` usa `TextDisplay#setTextOpacity`; essas propriedades são alteradas somente quando a seleção muda, sem recriar entidades a cada tick.

## Integração com etapas

Por compatibilidade, os tipos `INVENTORY` e `ANVIL` permanecem encaminhados às GUIs legadas quando a etapa é aberta. Isso preserva os arquivos atuais e regras de atributos, equipamentos, individualidades e identidade. Ao configurar `HOLOGRAM` nas etapas suportadas, ou `DIALOG` nas etapas de raça e atributos, o `StageUIAdapter` usa o motor novo sem alterar as regras.

As etapas holográficas suportadas atualmente são `race`, `equipment` e `individualities`. A etapa de raça pode usar `DIALOG`, que envia o diálogo nativo do Minecraft com uma ação por raça e um botão `Confirmar`. A etapa de atributos também pode usar `DIALOG`: os sliders nativos ficam disponíveis em conjunto, com controles de pontos, largura configurável e botão `Confirmar` para aplicar os valores. O `CANVAS` compõe camadas configuráveis em um Dialog nativo e pode ser escolhido por etapa; a interação permanece nos callbacks nativos. Nas GUIs de inventário, o botão `Confirmar` fica na linha inferior. Identidade continua usando a bigorna nativa corrigida. O `AnvilRenderer` também está disponível para extensões que precisem de uma superfície de bigorna genérica.

## Limitações do Paper

`PlayerInputEvent` expõe os estados de movimento, laterais, jump e sneak. O mapeamento disponível é:

- `W`: `forward`;
- `S`: `backward`;
- `A`: `left`;
- `D`: `right`;
- `SPACE`: `jump`;
- `SHIFT`: `sneak`.

As ações direcionais (`PREVIOUS`, `NEXT`, `LEFT` e `RIGHT`) possuem repetição ao segurar a tecla: há um atraso inicial curto e, depois, a seleção avança em intervalos regulares. Confirmação e retorno continuam sendo ações de pressionamento único.

O plugin ainda não controla a orientação do mouse de forma absoluta. O fallback para APIs Paper mais antigas é usar W/S/Space ou a GUI de inventário.
