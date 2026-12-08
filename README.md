# Kracter — Character Creator

Plugin de criação cinematográfica de personagens para Paper, com câmera fixa, mannequin de apresentação, fluxo obrigatório de criação, integração opcional com MMOCore e LuckPerms e persistência por UUID.

## Tecnologias

- Java 21
- Maven
- Paper API `1.21.10-R0.1-SNAPSHOT`
- Adventure API
- MMOCore opcional
- LuckPerms opcional

O servidor utilizado atualmente apresenta ShreddedPaper API 26.3. A versão da API de compilação é configurada em [`pom.xml`](pom.xml).

## Build

```bash
mvn clean package
```

O Maven precisa ter acesso aos repositórios configurados. A compilação offline pode falhar se algum plugin Maven ainda não estiver disponível no cache local.

## Fluxo de criação

As etapas são obrigatórias e devem ser concluídas nesta ordem:

1. Raça
2. Altura
3. Atributos
4. Equipamentos iniciais
5. Individualidades
6. Identidade e confirmação

Durante a sessão:

- `W` seleciona a etapa anterior;
- `S` seleciona a próxima etapa liberada;
- `Espaço` abre a etapa selecionada;
- manter `W` ou `S` pressionado repete a navegação automaticamente;
- nas interfaces com controles `A/D`, manter a tecla pressionada repete a seleção após um pequeno atraso;
- o mouse não controla a câmera pela lógica do plugin;
- as teclas de navegação são ignoradas enquanto uma GUI está aberta.

Nas GUIs de inventário, use o botão `Confirmar` na linha inferior depois de selecionar. Nas interfaces `CAROUSEL`/`VERTICAL`, pressione `Espaço` para selecionar e pressione `Espaço` novamente para confirmar. Na identidade, confirme clicando no resultado da bigorna.

## Raça e altura

Raça e altura são etapas obrigatórias. O fluxo agora é:

1. Raça (`race.yml`)
2. Altura (`height.yml`)
3. Atributos
4. Equipamentos iniciais
5. Individualidades
6. Identidade e confirmação

## Comandos

```text
/character create [slot]
/character edit [slot] [stage]
/character select <slot>
/character admin edit <player> [slot] [stage]
/character admin create <player> <slot>
/character admin delete <player> <slot>
/character admin get <player> <slot>
/character delete [slot]
/character exit
/character reload
/kracter get <player> [slot]
```

Cada jogador pode manter vários personagens usando slots nomeados. O slot
`default` preserva o formato antigo e é usado quando nenhum slot é informado.
Exemplos:

```text
/character create guerreiro
/character select guerreiro
/character edit guerreiro race
/character get Notch guerreiro
/character delete guerreiro
```

Os comandos administrativos exigem `kracter.admin`. O jogador alvo precisa
estar online para `admin create`, `admin edit` e `admin delete`; `admin get`
também pode consultar personagens offline. O alias `admin access` funciona
como `admin edit`. O tab completer sugere jogadores, slots existentes e etapas.

Os dados ficam no arquivo `plugins/Kracter/characters/<uuid>.yml`, em
`character` para o slot `default` e em `characters.<slot>` para os demais.
Rascunhos, finalização após crash, equipamentos e efeitos de cada slot são
mantidos separadamente.

Também é possível abrir uma etapa diretamente:

```text
/kracter edit name
/kracter edit race
/kracter edit attributes
/kracter edit equipment
/kracter edit individualities
```

Permissão: `kracter.character`, permitida por padrão.

`create` inicia um personagem novo no slot informado, `edit` abre um personagem confirmado para editar qualquer uma das seis etapas e `delete` remove somente o slot informado e os efeitos controlados por ele.

No modo `edit`, todas as etapas ficam disponíveis desde o início. A navegação começa em Raça; ao alterar uma etapa, as etapas seguintes são invalidadas e precisam ser confirmadas novamente na ordem normal antes da confirmação final.

`/kracter get <player>` exibe os dados persistidos do personagem e exige a permissão `kracter.admin`. O alias `/kcaracter` também está disponível.

## Câmera e apresentação

A câmera usa um mannequin invisível como alvo do modo espectador. Um segundo mannequin visível representa o jogador usando seu perfil, armadura e itens das mãos.

Características:

- enquadramento frontal levemente lateral;
- distância e altura configuráveis;
- posição calculada com coordenadas esféricas;
- interpolação suave;
- jogador imóvel no local original;
- outros jogadores podem ser ocultados somente para o participante;
- entidades temporárias são removidas ao encerrar a sessão.

O plugin não garante bloqueio absoluto da orientação do mouse no modo espectador vanilla. Esse comportamento exigiria mod cliente ou controle adicional por protocolo.

## Configuração principal

Arquivo: `src/main/resources/config.yml`

O projeto usa um arquivo separado para cada etapa:

- `race.yml`: raças;
- `attributes.yml`: atributos, pontos e limites;
- `equipment.yml`: equipamentos iniciais;
- `individualities.yml`: individualidades e seus efeitos;
- `identity.yml`: tamanho e padrão permitido para o nome.
- `lang.yml`: nomes, títulos, botões e textos dos HUDs e GUIs.
- `commands.yml`: comandos executados após confirmar a criação ou uma edição.
- `PlaceholderAPI`: expansão opcional com placeholders de personagem e sessão.

Todos esses arquivos são copiados para a pasta de dados do plugin na primeira inicialização e recarregados por `/kracter reload`.

### Equipamentos configurados pelo administrador

Segure o item na mão principal e execute:

```text
/kracter equipment add espada_inicial
/kracter equipment remove espada_inicial
```

O item é salvo como `ItemStack`, preservando quantidade, nome, lore, encantamentos e dados customizados. Isso permite usar itens do MMOItems e ItemsAdder entregues pelo próprio plugin. Também é possível declarar os provedores manualmente em `equipment.yml` usando `provider: MMOITEMS` ou `provider: ITEMSADDER`.

### Comandos após a finalização

`commands.yml` permite executar comandos após a persistência bem-sucedida do personagem. Use `create` para a criação inicial e `edit` para edições confirmadas. Em cada bloco, `player` executa como o jogador e `console` executa como console.

Placeholders disponíveis: `{player}`, `{uuid}`, `{name}`, `{race}` e `{height}`.

### PlaceholderAPI

Com o PlaceholderAPI instalado, o Kracter registra a expansão `kracter`. Alguns placeholders disponíveis são:

```text
%kracter_has_character%
%kracter_character_name%
%kracter_race%
%kracter_in_creation%
%kracter_attribute_strength%
%kracter_individualities%
%kracter_individuality_count%
%kracter_has_individuality_nome%
%kracter_equipment%
%kracter_has_equipment_espada_inicial%
%kracter_mmocore_after_strength%
%kracter_has_node_grupo.exemplo%
```

Também existem aliases como `%kracter_name%`, `%kracter_attribute_<id>%`, `%kracter_attr_<id>%` e `%kracter_mmocore_<id>%`. A expansão é opcional: sem PlaceholderAPI, o Kracter continua iniciando normalmente.

### API para outros plugins

Outros plugins podem obter a API pelo plugin principal:

```java
Kracter kracter = (Kracter) Bukkit.getPluginManager().getPlugin("Kracter");
KracterAPI api = kracter.getAPI();
api.getCharacter(player.getUniqueId()).ifPresent(character -> {
    String race = character.race();
    String name = character.name();
});
```

A API também oferece `hasCharacter`, `isInCreation`, `activeSessions`, `startCreation`, `editCharacter` e `exitCreation`. Os eventos públicos são `CharacterCreationStartEvent`, `CharacterStageChangeEvent`, `CharacterStageCompleteEvent`, `CharacterCreationConfirmEvent`, `CharacterSavedEvent`, `CharacterFinalizationCommandEvent`, `CharacterCreationEndEvent` e `CharacterDeletedEvent`.

`CharacterCreationStartEvent`, `CharacterStageChangeEvent` e `CharacterCreationConfirmEvent` são canceláveis. `CharacterFinalizationCommandEvent` também permite cancelar ou alterar cada comando antes da execução. O encerramento informa o motivo por `SessionEndReason` (`MANUAL`, `COMPLETED`, `DISCONNECT`, `WORLD_CHANGE`, `DEATH` ou `PLUGIN_DISABLE`).

Para consultas diretas, use os getters da API: `getCharacterName`, `getRace`, `getAttributes`, `getAttribute`, `getIndividualities`, `hasIndividuality`, `getInitialEquipment`, `hasInitialEquipment`, `getMMOCoreBefore`, `getMMOCoreAfter` e `getLuckPermsNodes`. Todos possuem versões que recebem UUID e, quando aplicável, `Player`; coleções retornadas são imutáveis e retornam vazias quando não há personagem.

```yaml
camera:
  distance: 3.5
  initial-yaw: 22.5
  initial-pitch: 0.0
  smoothing: 0.15
  min-height: -0.8
  max-height: 2.8
  focus-height: 1.4

creation:
  freeze-player: true
  hide-other-players: true
  restore-location: true
  races: [human]
  attributes: [strength, agility, intelligence, vitality]
  attribute-points: 0
  attribute-limits: {}
  initial-equipment: [WOODEN_SWORD, BREAD, TORCH]

interface:
  sounds: true
```

## Atributos

A GUI de atributos suporta:

- clique esquerdo para adicionar um ponto;
- clique direito para remover um ponto;
- Shift para alterar cinco pontos;
- limpeza da distribuição;
- paginação;
- validação de pontos totais e limites.

Após a confirmação, os pontos são aplicados ao valor atual do atributo no MMOCore, sem substituir o valor-base existente.

## Equipamentos iniciais

Os materiais disponíveis são definidos em `creation.initial-equipment`. O jogador pode selecionar ou remover itens em uma GUI paginada.

Os equipamentos só são entregues após a confirmação final. Cada material selecionado gera uma unidade do item correspondente.

## Individualidades

Arquivo: `individualities.yml`

O arquivo permite configurar:

- título e tamanho da GUI;
- quantidade mínima e máxima;
- individualidades ilimitadas;
- nome, material, slot e descrição;
- requisitos de raça;
- requisitos de permissão e grupo;
- incompatibilidades;
- bônus de atributos MMOCore;
- permissões e grupos LuckPerms;
- estado habilitado/desabilitado.

A GUI possui paginação, seleção, remoção, indicação de bloqueios e validação dos requisitos.

## Integrações

MMOCore e LuckPerms são integrações opcionais carregadas por reflexão, permitindo que o plugin inicialize sem esses plugins instalados.

O Character Creator:

- aplica atributos e bônus usando a API pública disponível;
- adiciona somente nodes LuckPerms que ainda não existem;
- registra os efeitos aplicados pelo próprio plugin;
- reverte atributos e permissões quando necessário;
- informa falhas quando uma integração obrigatória não está disponível.

## Persistência

Cada jogador possui um arquivo próprio:

```text
plugins/Kracter/characters/<UUID>.yml
```

O arquivo armazena:

- raça e altura;
- nome;
- etapa concluída;
- atributos;
- equipamentos iniciais;
- individualidades;
- valores MMOCore anteriores e posteriores;
- nodes LuckPerms aplicados;
- estado de confirmação.

Rascunhos são salvos durante a criação e podem ser retomados. O formato antigo `characters.yml` ainda é lido como compatibilidade.

## Limitações atuais

- O mouse não pode ser bloqueado absolutamente usando apenas a API vanilla.
- Equipamentos suportam apenas materiais e uma unidade por seleção.
- Ainda não há classes, customização de aparência, antecedentes ou integração de progressão adicional.
- A cobertura de testes automatizados ainda é parcial.

Consulte [`Relatorio.md`](Relatorio.md) para o relatório técnico completo.

## Holograma de navegacao

O painel principal pode ser escolhido no `config.yml` entre `scoreboard` e `hologram`. Quando `hologram` estiver ativo, ele sera uma entidade `TextDisplay` individual por jogador e mostrara as etapas, a selecao atual, as etapas bloqueadas e os controles `W/S` e `Espaco`.

O holograma pode ficar em `top`, `left` ou `right` em relacao ao enquadramento da camera. Ele e ocultado dos demais jogadores e removido ao encerrar a sessao. A navegacao continua sendo feita por teclado.

```yaml
interface:
  sounds: true
  navigation: hologram # hologram ou scoreboard
  hologram:
    position: top # top, left ou right
```

Implementacao: [`CharacterCreationHologram.java`](src/main/java/me/erikk/kracter/hologram/CharacterCreationHologram.java).

## Comandos finais

```text
/character create
/character edit
/character delete
/character exit
/character reload
```

- `create`: inicia ou retoma a criação;
- `edit`: abre um personagem confirmado para edição;
- `delete`: remove o personagem e seus efeitos controlados pelo plugin;
- `exit`: encerra a sessão sem apagar os dados;
- `reload`: recarrega configurações e exige `kracter.admin`.

`kracter.character` é a permissão de uso e é permitida por padrão. `kracter.admin` é permitida para operadores.

## Kracter UI Engine

As interfaces das etapas podem ser configuradas em `interfaces.yml`, sem substituir os arquivos de dados existentes. O motor inclui renderizadores `INVENTORY`, `HOLOGRAM`, `DIALOG` e `CANVAS`, enquanto a identidade continua usando `ANVIL`; os layouts disponíveis são `GRID`, `VERTICAL`, `CAROUSEL` e `ATTRIBUTE_BARS`. Nos dialogs de seleção, o botão `Confirmar` confirma a opção escolhida. No diálogo de atributos, os sliders nativos ficam disponíveis em conjunto, o tamanho/canvas pode ser ajustado em `interface.dialog` e o botão `Confirmar` aplica os valores. O Canvas é configurado separadamente em `canvas.yml` e possui fallback para Dialog.

A etapa de altura aceita a GUI de inventário padrão ou o UI Engine holográfico. Para ativar o holograma, altere `stages.height.interface.type` para `HOLOGRAM`; os valores permitidos da raça serão exibidos com os controles configurados nessa etapa.

Exemplo para ativar o carrossel holográfico da etapa de raça:

```yaml
stages:
  race:
    interface:
      type: HOLOGRAM
      layout: CAROUSEL
      animation: CAROUSEL
      controls:
        previous: W
        next: S
        confirm: SPACE
```

O layout de atributos oferece barras, contador de pontos, Shift, presets, limites e custos progressivos. As alterações ficam no rascunho e só são aplicadas ao MMOCore na confirmação final.

Documentação: [`docs/UI_ENGINE.md`](docs/UI_ENGINE.md), [`docs/UI_LAYOUTS.md`](docs/UI_LAYOUTS.md), [`docs/UI_COMPONENTS.md`](docs/UI_COMPONENTS.md), [`docs/UI_CONFIGURATION.md`](docs/UI_CONFIGURATION.md) e [`docs/UI_API.md`](docs/UI_API.md).

### Dados de exemplo adicionados

`race.yml` inclui as raças `human`, `elf`, `dwarf`, `orc`, `tiefling` e `merfolk`. `height.yml` define os limites de altura por raça. `individualities.yml` também inclui `swift`, `scholar`, `survivor`, `arcane` e `iron-will`, com requisitos, incompatibilidades, bônus MMOCore e permissões LuckPerms.
