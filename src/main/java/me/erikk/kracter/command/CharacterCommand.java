package me.erikk.kracter.command;

import java.util.List;
import java.util.Optional;
import me.erikk.kracter.Kracter;
import me.erikk.kracter.creation.CreationStage;
import me.erikk.kracter.persistence.CharacterRecord;
import me.erikk.kracter.persistence.CharacterSlot;
import me.erikk.kracter.session.CharacterCreationSession;
import me.erikk.kracter.session.SessionManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Exposes only the public character lifecycle commands. */
public final class CharacterCommand implements CommandExecutor, TabCompleter {

    private final Kracter plugin;
    private final SessionManager sessions;

    public CharacterCommand(Kracter plugin, SessionManager sessions) {
        this.plugin = plugin;
        this.sessions = sessions;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("kracter.admin")) {
                sender.sendMessage(Component.text("Voce nao tem permissao para isso.", NamedTextColor.RED));
                return true;
            }
            plugin.reloadPluginConfiguration();
            sender.sendMessage(Component.text("Configuracao recarregada.", NamedTextColor.GREEN));
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("get")) {
            getCharacterInfo(sender, args);
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("admin")) {
            adminCommand(sender, args);
            return true;
        }

        if (args.length > 0 && (args[0].equalsIgnoreCase("gui")
                || args[0].equalsIgnoreCase("canvas")
                || args[0].equalsIgnoreCase("resourcepack"))) {
            uiAdminCommand(sender, args);
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Este comando precisa ser executado por um jogador.");
            return true;
        }
        if (args.length == 0) {
            sendUsage(player);
            return true;
        }

        String subcommand = args[0].toLowerCase(java.util.Locale.ROOT);
        switch (subcommand) {
            case "create" -> create(player, args.length > 1 ? args[1] : CharacterSlot.DEFAULT);
            case "edit" -> edit(player, args);
            case "delete" -> delete(player, args.length > 1
                    ? args[1] : sessions.activeCharacterSlot(player.getUniqueId()));
            case "select" -> select(player, args);
            case "exit" -> exit(player);
            case "equipment" -> equipment(player, args);
            default -> sendUsage(player);
        }
        return true;
    }

    private void create(Player player, String requestedSlot) {
        String slot = normalizeSlot(player, requestedSlot);
        if (slot == null) {
            return;
        }
        if (sessions.hasConfirmedCharacter(player.getUniqueId(), slot)) {
            player.sendMessage(Component.text(
                    "Voce ja possui um personagem no slot '" + slot + "'. Use /character edit " + slot + ".",
                    NamedTextColor.YELLOW
            ));
            return;
        }
        if (!sessions.start(player, slot)) {
            player.sendMessage(Component.text(
                    "Voce ja esta em uma sessao de criacao.", NamedTextColor.YELLOW));
            return;
        }
        player.sendMessage(Component.text("Sessao de criacao iniciada no slot '" + slot + "'.", NamedTextColor.GREEN));
    }

    private void edit(Player player, String[] args) {
        if (sessions.get(player.getUniqueId()) != null) {
            player.sendMessage(Component.text(
                    "Voce ja esta em uma sessao de criacao.", NamedTextColor.YELLOW));
            return;
        }
        String slot = sessions.activeCharacterSlot(player.getUniqueId());
        String requestedStage = null;
        if (args.length > 1) {
            if (args.length == 2 && parseStage(args[1]) != null) {
                requestedStage = args[1];
            } else {
                slot = normalizeSlot(player, args[1]);
                if (slot == null) return;
                requestedStage = args.length > 2 ? args[2] : null;
            }
        }
        CreationStage stage = parseStage(requestedStage);
        if (requestedStage != null && stage == null) {
            sendUsage(player);
            return;
        }
        if (!sessions.edit(player, slot)) {
            player.sendMessage(Component.text(
                    "Nenhum personagem confirmado no slot '" + slot + "' para editar.", NamedTextColor.YELLOW));
            return;
        }
        if (stage != null) {
            CharacterCreationSession session = sessions.get(player.getUniqueId());
            if (session != null) {
                session.openStage(stage);
            }
            player.sendMessage(Component.text(
                    "Editando a etapa: " + stage.displayName() + ".", NamedTextColor.GREEN));
            return;
        }
        player.sendMessage(Component.text(
                "Edicao do slot '" + slot + "' iniciada. Use W/S para escolher uma etapa.", NamedTextColor.GREEN));
    }

    private void exit(Player player) {
        if (!sessions.end(player.getUniqueId())) {
            player.sendMessage(Component.text(
                    "Voce nao esta em uma sessao de criacao.", NamedTextColor.YELLOW));
            return;
        }
        player.sendMessage(Component.text("Sessao de criacao encerrada.", NamedTextColor.GREEN));
    }

    private void delete(Player player, String requestedSlot) {
        String slot = normalizeSlot(player, requestedSlot);
        if (slot != null) {
            sessions.delete(player, slot);
        }
    }

    private void select(Player player, String[] args) {
        if (args.length != 2 || args[1].isBlank()) {
            player.sendMessage(Component.text("Use /kracter select <personagem>.", NamedTextColor.GRAY));
            return;
        }
        String slot = normalizeSlot(player, args[1]);
        if (slot == null) {
            return;
        }
        if (sessions.get(player.getUniqueId()) != null) {
            player.sendMessage(Component.text(
                    "Saia da sessao de criacao antes de selecionar outro personagem.", NamedTextColor.YELLOW));
            return;
        }
        if (!sessions.selectCharacter(player, slot)) {
            player.sendMessage(Component.text(
                    "Nenhum personagem confirmado encontrado no slot '" + slot + "'.", NamedTextColor.YELLOW));
            return;
        }
        player.sendMessage(Component.text(
                "Personagem '" + slot + "' selecionado.", NamedTextColor.GREEN));
    }

    private void adminCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("kracter.admin")) {
            sender.sendMessage(Component.text("Voce nao tem permissao para isso.", NamedTextColor.RED));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(Component.text(
                    "Use /kracter admin <create|edit|delete|get> <player> <slot> [etapa].",
                    NamedTextColor.GRAY));
            return;
        }

        switch (args[1].toLowerCase(java.util.Locale.ROOT)) {
            case "edit", "access" -> adminEdit(sender, args);
            case "create" -> adminCreate(sender, args);
            case "delete" -> adminDelete(sender, args);
            case "get" -> adminGet(sender, args);
            default -> sender.sendMessage(Component.text(
                    "Use /kracter admin <create|edit|delete|get> <player> <slot> [etapa].",
                    NamedTextColor.GRAY));
        }
    }

    private void uiAdminCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("kracter.admin")) {
            sender.sendMessage(Component.text("Voce nao tem permissao para isso.", NamedTextColor.RED));
            return;
        }
        if (args[0].equalsIgnoreCase("gui")) {
            if (args.length < 2 || args[1].equalsIgnoreCase("list")) {
                plugin.ui().configuration().stages().forEach((stage, config) -> sender.sendMessage(Component.text(
                        stage.name().toLowerCase(java.util.Locale.ROOT) + " -> " + config.type().name(), NamedTextColor.GRAY)));
                return;
            }
            if (args[1].equalsIgnoreCase("reload")) {
                plugin.ui().reload();
                sender.sendMessage(Component.text("Interfaces recarregadas.", NamedTextColor.GREEN));
                return;
            }
            if (args[1].equalsIgnoreCase("preview") && args.length >= 3) {
                CreationStage stage = parseStage(args[2]);
                if (stage == null) {
                    sender.sendMessage(Component.text("GUI desconhecida: " + args[2], NamedTextColor.RED));
                    return;
                }
                sender.sendMessage(Component.text("GUI " + args[2] + " usa "
                        + plugin.ui().stage(stage).type().name() + ". Para abrir a interface real, use uma sessao de criacao.", NamedTextColor.YELLOW));
                return;
            }
            sender.sendMessage(Component.text("Use /kracter gui <list|preview <id>|reload>.", NamedTextColor.GRAY));
            return;
        }
        if (args[0].equalsIgnoreCase("canvas")) {
            if (args.length < 2 || args[1].equalsIgnoreCase("list")) {
                plugin.ui().canvases().keySet().forEach(id -> sender.sendMessage(Component.text(id, NamedTextColor.GRAY)));
                return;
            }
            if (args[1].equalsIgnoreCase("validate")) {
                var validation = plugin.ui().validateResourcePack();
                validation.errors().forEach(error -> sender.sendMessage(Component.text("ERRO: " + error, NamedTextColor.RED)));
                validation.warnings().forEach(warning -> sender.sendMessage(Component.text("AVISO: " + warning, NamedTextColor.YELLOW)));
                sender.sendMessage(Component.text(validation.valid() ? "Canvas/Resource Pack validos." : "Validacao falhou.",
                        validation.valid() ? NamedTextColor.GREEN : NamedTextColor.RED));
                return;
            }
            if (args[1].equalsIgnoreCase("preview") && args.length >= 3) {
                var canvas = plugin.ui().canvases().get(args[2].toLowerCase(java.util.Locale.ROOT));
                if (canvas == null) sender.sendMessage(Component.text("Canvas desconhecido: " + args[2], NamedTextColor.RED));
                else sender.sendMessage(Component.text("Canvas " + canvas.id() + ": " + canvas.width() + "x" + canvas.height()
                        + ", estrategia " + canvas.strategy() + ". Preview grafico depende do cliente vanilla e do pack carregado.", NamedTextColor.YELLOW));
                return;
            }
            sender.sendMessage(Component.text("Use /kracter canvas <list|preview <id>|validate>.", NamedTextColor.GRAY));
            return;
        }
        if (args.length >= 2 && args[1].equalsIgnoreCase("validate")) {
            var validation = plugin.ui().validateResourcePack();
            validation.errors().forEach(error -> sender.sendMessage(Component.text("ERRO: " + error, NamedTextColor.RED)));
            validation.warnings().forEach(warning -> sender.sendMessage(Component.text("AVISO: " + warning, NamedTextColor.YELLOW)));
            sender.sendMessage(Component.text(validation.valid() ? "Resource Pack valido." : "Resource Pack invalido.",
                    validation.valid() ? NamedTextColor.GREEN : NamedTextColor.RED));
            return;
        }
        if (args.length >= 2 && args[1].equalsIgnoreCase("export")) {
            try {
                sender.sendMessage(Component.text("Resource Pack exportado em " + plugin.ui().exportResourcePack(), NamedTextColor.GREEN));
            } catch (java.io.IOException exception) {
                sender.sendMessage(Component.text("Falha ao exportar Resource Pack: " + exception.getMessage(), NamedTextColor.RED));
            }
            return;
        }
        sender.sendMessage(Component.text("Use /kracter resourcepack <export|validate>.", NamedTextColor.GRAY));
    }

    private void adminEdit(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(Component.text(
                    "Use /kracter admin edit <player> <slot> [etapa].", NamedTextColor.GRAY));
            return;
        }

        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            sender.sendMessage(Component.text(
                    "O jogador precisa estar online para abrir a interface de edicao.", NamedTextColor.YELLOW));
            return;
        }
        if (sessions.get(target.getUniqueId()) != null) {
            sender.sendMessage(Component.text(
                    "O jogador ja esta em uma sessao de criacao.", NamedTextColor.YELLOW));
            return;
        }

        if (args.length < 4) {
            sender.sendMessage(Component.text(
                    "Informe o nome do personagem: /kracter admin edit <player> <slot> [etapa].",
                    NamedTextColor.GRAY));
            return;
        }

        String slot;
        String requestedStage = null;
        try {
            slot = CharacterSlot.normalize(args[3]);
        } catch (IllegalArgumentException exception) {
            sender.sendMessage(Component.text(exception.getMessage(), NamedTextColor.RED));
            return;
        }
        requestedStage = args.length >= 5 ? args[4] : null;
        CreationStage stage = parseStage(requestedStage);
        if (requestedStage != null && stage == null) {
            sender.sendMessage(Component.text(
                    "Etapa invalida. Use name, race, height, attributes, equipment ou individualities.",
                    NamedTextColor.RED));
            return;
        }
        if (!sessions.edit(target, slot)) {
            sender.sendMessage(Component.text(
                    "Nenhum personagem confirmado no slot '" + slot + "' para editar.", NamedTextColor.YELLOW));
            return;
        }
        if (stage != null) {
            CharacterCreationSession session = sessions.get(target.getUniqueId());
            if (session != null) {
                session.openStage(stage);
            }
        }
        sender.sendMessage(Component.text(
                "Edicao administrativa aberta para " + target.getName() + " no slot '" + slot + "'.",
                NamedTextColor.GREEN));
        target.sendMessage(Component.text(
                "Um administrador abriu a edicao do seu personagem ('" + slot + "').",
                NamedTextColor.YELLOW));
    }

    private void adminCreate(CommandSender sender, String[] args) {
        if (args.length != 4) {
            sender.sendMessage(Component.text(
                    "Use /kracter admin create <player> <slot>.", NamedTextColor.GRAY));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            sender.sendMessage(Component.text("O jogador precisa estar online para criar o personagem.",
                    NamedTextColor.YELLOW));
            return;
        }
        String slot;
        try {
            slot = CharacterSlot.normalize(args[3]);
        } catch (IllegalArgumentException exception) {
            sender.sendMessage(Component.text(exception.getMessage(), NamedTextColor.RED));
            return;
        }
        if (sessions.hasConfirmedCharacter(target.getUniqueId(), slot)) {
            sender.sendMessage(Component.text(
                    "O jogador ja possui um personagem no slot '" + slot + "'.", NamedTextColor.YELLOW));
            return;
        }
        if (!sessions.start(target, slot)) {
            sender.sendMessage(Component.text(
                    "Nao foi possivel iniciar a criacao; o jogador pode ja estar em uma sessao.",
                    NamedTextColor.YELLOW));
            return;
        }
        sender.sendMessage(Component.text(
                "Criacao aberta para " + target.getName() + " no slot '" + slot + "'.", NamedTextColor.GREEN));
        target.sendMessage(Component.text(
                "Um administrador iniciou a criacao do slot '" + slot + "'.", NamedTextColor.YELLOW));
    }

    private void adminDelete(CommandSender sender, String[] args) {
        if (args.length != 4) {
            sender.sendMessage(Component.text(
                    "Use /kracter admin delete <player> <slot>.", NamedTextColor.GRAY));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            sender.sendMessage(Component.text("O jogador precisa estar online para excluir o personagem.",
                    NamedTextColor.YELLOW));
            return;
        }
        String slot;
        try {
            slot = CharacterSlot.normalize(args[3]);
        } catch (IllegalArgumentException exception) {
            sender.sendMessage(Component.text(exception.getMessage(), NamedTextColor.RED));
            return;
        }
        if (!sessions.hasConfirmedCharacter(target.getUniqueId(), slot)) {
            sender.sendMessage(Component.text(
                    "Nenhum personagem confirmado no slot '" + slot + "'.", NamedTextColor.YELLOW));
            return;
        }
        sessions.delete(target, slot);
        sender.sendMessage(Component.text(
                "Solicitacao de exclusao do slot '" + slot + "' enviada para " + target.getName() + ".",
                NamedTextColor.GREEN));
    }

    private void adminGet(CommandSender sender, String[] args) {
        if (args.length != 4) {
            sender.sendMessage(Component.text(
                    "Use /kracter admin get <player> <slot>.", NamedTextColor.GRAY));
            return;
        }
        getCharacterInfo(sender, new String[]{"get", args[2], args[3]});
    }

    private void equipment(Player player, String[] args) {
        if (!player.hasPermission("kracter.admin")) {
            player.sendMessage(Component.text("Voce nao tem permissao para isso.", NamedTextColor.RED));
            return;
        }
        if (args.length < 3) {
            player.sendMessage(Component.text(
                    "Use /kracter equipment add <id> ou /kracter equipment remove <id>.",
                    NamedTextColor.GRAY));
            return;
        }
        String id = args[2].toLowerCase(java.util.Locale.ROOT);
        if (!id.matches("[a-z0-9_-]{1,64}")) {
            player.sendMessage(Component.text(
                    "O ID deve conter apenas letras minusculas, numeros, _ ou -.", NamedTextColor.RED));
            return;
        }
        switch (args[1].toLowerCase(java.util.Locale.ROOT)) {
            case "add", "set" -> {
                ItemStack hand = player.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    player.sendMessage(Component.text(
                            "Segure o item na mao principal para configura-lo.", NamedTextColor.YELLOW));
                    return;
                }
                plugin.configuration().saveEquipmentFromHand(id, hand);
                player.sendMessage(Component.text(
                        "Equipamento '" + id + "' salvo a partir do item da sua mao.", NamedTextColor.GREEN));
            }
            case "remove", "delete" -> {
                if (!plugin.configuration().removeEquipment(id)) {
                    player.sendMessage(Component.text(
                            "Nenhum equipamento configurado com o ID '" + id + "'.", NamedTextColor.YELLOW));
                    return;
                }
                player.sendMessage(Component.text("Equipamento '" + id + "' removido.", NamedTextColor.GREEN));
            }
            default -> player.sendMessage(Component.text(
                    "Use /kracter equipment add <id> ou /kracter equipment remove <id>.", NamedTextColor.GRAY));
        }
    }

    private void sendUsage(CommandSender sender) {
                sender.sendMessage(Component.text(
                        "Use /kracter create [slot], /kracter edit [slot] [etapa], "
                        + "/kracter select <slot>, /kracter equipment <add|remove> <id>, "
                        + "/kracter admin <create|edit|delete|get> <player> <slot> [etapa], "
                        + "/kracter delete [slot], /kracter exit, "
                        + "/kracter reload ou /kracter get <player> [slot].",
                NamedTextColor.GRAY
        ));
        sender.sendMessage(Component.text(
                "Admin UI: /kracter gui <list|preview|reload>, /kracter canvas <list|preview|validate>, "
                        + "/kracter resourcepack <export|validate>.", NamedTextColor.GRAY));
    }

    private void getCharacterInfo(CommandSender sender, String[] args) {
        if (!sender.hasPermission("kracter.admin")) {
            sender.sendMessage(Component.text("Voce nao tem permissao para isso.", NamedTextColor.RED));
            return;
        }
        if (args.length < 2 || args.length > 3 || args[1].isBlank()) {
            sender.sendMessage(Component.text("Use /kracter get <player> [slot].", NamedTextColor.GRAY));
            return;
        }

        org.bukkit.OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        String slot;
        try {
            slot = CharacterSlot.normalize(args.length == 3 ? args[2] : CharacterSlot.DEFAULT);
        } catch (IllegalArgumentException exception) {
            sender.sendMessage(Component.text(exception.getMessage(), NamedTextColor.RED));
            return;
        }
        if (args.length == 2) {
            slot = sessions.activeCharacterSlot(target.getUniqueId());
        }
        Optional<CharacterRecord> record = sessions.loadCharacter(target.getUniqueId(), slot);
        if (record.isEmpty()) {
            sender.sendMessage(Component.text(
                    "Nenhum personagem confirmado encontrado para " + args[1] + " no slot '" + slot + "'.",
                    NamedTextColor.YELLOW));
            return;
        }

        CharacterRecord character = record.get();
        sender.sendMessage(Component.text("--- Informacoes de " + target.getName() + " [" + slot + "] ---", NamedTextColor.AQUA));
        sender.sendMessage(Component.text("UUID: " + target.getUniqueId(), NamedTextColor.GRAY));
        sender.sendMessage(Component.text("Nome: " + character.name(), NamedTextColor.WHITE));
        sender.sendMessage(Component.text("Raca: " + character.race(), NamedTextColor.WHITE));
        sender.sendMessage(Component.text("Altura: " + character.height() + " blocos", NamedTextColor.WHITE));
        sender.sendMessage(Component.text("Atributos: " + character.attributes(), NamedTextColor.WHITE));
        sender.sendMessage(Component.text("Equipamentos iniciais: " + character.initialEquipment(), NamedTextColor.WHITE));
        sender.sendMessage(Component.text("Individualidades: " + character.individualities(), NamedTextColor.WHITE));
        sender.sendMessage(Component.text("Atributos MMOCore aplicados: " + character.mmocoreAfter(), NamedTextColor.WHITE));
        sender.sendMessage(Component.text("Permissoes/grupos aplicados: " + character.luckPermsNodes(), NamedTextColor.WHITE));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 2 && args[0].equalsIgnoreCase("equipment")) {
            String prefix = args[1].toLowerCase(java.util.Locale.ROOT);
            return List.of("add", "set", "remove", "delete").stream()
                    .filter(option -> option.startsWith(prefix))
                    .toList();
        }
        if (args.length == 2 && List.of("gui", "canvas", "resourcepack").contains(args[0].toLowerCase(java.util.Locale.ROOT))) {
            String root = args[0].toLowerCase(java.util.Locale.ROOT);
            List<String> options = root.equals("gui") ? List.of("list", "preview", "reload")
                    : root.equals("canvas") ? List.of("list", "preview", "validate") : List.of("export", "validate");
            return options.stream().filter(option -> option.startsWith(args[1].toLowerCase(java.util.Locale.ROOT))).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("canvas") && args[1].equalsIgnoreCase("preview")) {
            return plugin.ui().canvases().keySet().stream()
                    .filter(id -> id.startsWith(args[2].toLowerCase(java.util.Locale.ROOT))).sorted().toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("select")) {
            if (!(sender instanceof Player player)) {
                return List.of();
            }
            String prefix = args[1].toLowerCase(java.util.Locale.ROOT);
            return sessions.characterSlots(player.getUniqueId()).stream()
                    .filter(slot -> sessions.hasConfirmedCharacter(player.getUniqueId(), slot))
                    .filter(slot -> slot.startsWith(prefix))
                    .sorted()
                    .toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("admin")) {
            return List.of("create", "edit", "access", "delete", "get").stream()
                    .filter(option -> option.startsWith(args[1].toLowerCase(java.util.Locale.ROOT)))
                    .toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("admin")) {
            String prefix = args[2].toLowerCase(java.util.Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(java.util.Locale.ROOT).startsWith(prefix))
                    .sorted()
                    .toList();
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("admin")) {
            Player target = Bukkit.getPlayerExact(args[2]);
            if (target == null) {
                return List.of();
            }
            String prefix = args[3].toLowerCase(java.util.Locale.ROOT);
            List<String> options = new java.util.ArrayList<>();
            options.addAll(sessions.characterSlots(target.getUniqueId()).stream()
                    .filter(slot -> sessions.hasConfirmedCharacter(target.getUniqueId(), slot))
                    .toList());
            options.addAll(List.of("name", "race", "height", "attributes", "equipment", "individualities"));
            return options.stream().distinct()
                    .filter(option -> option.startsWith(prefix))
                    .sorted()
                    .toList();
        }
        if (args.length == 5 && args[0].equalsIgnoreCase("admin")) {
            String prefix = args[4].toLowerCase(java.util.Locale.ROOT);
            return List.of("name", "race", "height", "attributes", "equipment", "individualities").stream()
                    .filter(option -> option.startsWith(prefix))
                    .toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("edit")) {
            String prefix = args[1].toLowerCase(java.util.Locale.ROOT);
            return List.of(
                            "name", "race", "height", "attributes", "equipment", "individualities"
                    ).stream()
                    .filter(option -> option.startsWith(prefix))
                    .toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("edit")) {
            String prefix = args[2].toLowerCase(java.util.Locale.ROOT);
            return List.of("name", "race", "height", "attributes", "equipment", "individualities").stream()
                    .filter(option -> option.startsWith(prefix))
                    .toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("get")) {
            String prefix = args[1].toLowerCase(java.util.Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(java.util.Locale.ROOT).startsWith(prefix))
                    .sorted()
                    .toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("get")) {
            return List.of(CharacterSlot.DEFAULT).stream()
                    .filter(option -> option.startsWith(args[2].toLowerCase(java.util.Locale.ROOT)))
                    .toList();
        }
        if (args.length != 1) {
            return List.of();
        }
        String prefix = args[0].toLowerCase(java.util.Locale.ROOT);
        return List.of("create", "edit", "select", "admin", "equipment", "delete", "exit", "reload", "get").stream()
                .filter(option -> option.startsWith(prefix))
                .toList();
    }

    private CreationStage parseStage(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return switch (value.toLowerCase(java.util.Locale.ROOT)) {
            case "name", "identity", "identidade" -> CreationStage.IDENTITY;
            case "race", "races", "raça", "raca" -> CreationStage.RACE;
            case "height", "altura" -> CreationStage.HEIGHT;
            case "attributes", "attribute", "stats", "atributos", "atributo" -> CreationStage.ATTRIBUTES;
            case "equipment", "equip", "equipamentos" -> CreationStage.EQUIPMENT;
            case "individualities", "individuality", "individual", "individualidades" ->
                    CreationStage.INDIVIDUALITIES;
            default -> null;
        };
    }

    private String normalizeSlot(Player player, String requestedSlot) {
        try {
            return CharacterSlot.normalize(requestedSlot);
        } catch (IllegalArgumentException exception) {
            player.sendMessage(Component.text(exception.getMessage(), NamedTextColor.RED));
            return null;
        }
    }
}
