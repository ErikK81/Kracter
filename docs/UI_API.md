# API pública

Obtenha `KracterAPI` pelo serviço Bukkit ou por `Kracter#getAPI()`.

## Interfaces e layouts

```java
KracterAPI api = ...;
api.registerRenderer(new MeuRenderer());
api.registerLayout(new MeuLayout());

UISession ativa = api.activeInterface(player);
api.closeInterface(player);
```

Um renderer implementa `UIRenderer` e deve liberar todos os recursos em `close`. Um layout implementa `UILayout` e não deve armazenar referências persistentes a jogadores.

Para abrir uma interface personalizada, monte um `UIContext` com a etapa e configuração desejadas e use:

```java
UISession session = api.openInterface(context);
```

As interfaces registradas externamente compartilham o registro do motor e respeitam a regra de uma interface ativa por jogador.

## Dados do personagem

A API existente mantém getters para nome, raça, altura, atributos, equipamentos iniciais, individualidades, efeitos MMOCore, nós LuckPerms e estado de criação. O UI Engine não cria uma segunda fonte de dados.
