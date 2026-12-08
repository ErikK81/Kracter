package me.erikk.kracter.finalization;

import java.util.List;
import java.util.UUID;
import me.erikk.kracter.api.CharacterFinalizationCommandEvent;
import me.erikk.kracter.config.ConfigurationManager;
import me.erikk.kracter.creation.CreationProgress;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** Executes configured commands only after the character was persisted. */
public final class FinalizationCommandExecutor {

    private final JavaPlugin plugin;
    private final ConfigurationManager configuration;

    public FinalizationCommandExecutor(JavaPlugin plugin, ConfigurationManager configuration) {
        this.plugin = plugin;
        this.configuration = configuration;
    }

    public void execute(Player player, UUID playerId, CreationProgress progress, boolean editing) {
        ConfigurationManager.FinalizationCommands commands = configuration.finalizationCommands();
        List<String> playerCommands = editing ? commands.editAsPlayer() : commands.createAsPlayer();
        List<String> consoleCommands = editing ? commands.editAsConsole() : commands.createAsConsole();
        playerCommands.forEach(command -> dispatch(player, playerId, progress, command, true));
        consoleCommands.forEach(command -> dispatch(player, playerId, progress, command, false));
    }

    private void dispatch(
            Player player,
            UUID playerId,
            CreationProgress progress,
            String configuredCommand,
            boolean asPlayer
    ) {
        if (configuredCommand == null || configuredCommand.isBlank()) {
            return;
        }
        String command = replacePlaceholders(player, playerId, progress, configuredCommand.trim());
        command = stripLeadingSlash(command);
        if (command.isBlank()) {
            return;
        }

        CharacterFinalizationCommandEvent event = new CharacterFinalizationCommandEvent(
                player,
                command,
                asPlayer
                        ? CharacterFinalizationCommandEvent.CommandExecutor.PLAYER
                        : CharacterFinalizationCommandEvent.CommandExecutor.CONSOLE
        );
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        command = stripLeadingSlash(event.getCommand());
        if (command.isBlank()) {
            return;
        }
        try {
            boolean accepted = asPlayer
                    ? player.performCommand(command)
                    : Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            if (!accepted) {
                plugin.getLogger().warning("Comando de finalizacao nao encontrado ou recusado: " + command);
            }
        } catch (RuntimeException exception) {
            plugin.getLogger().log(java.util.logging.Level.WARNING,
                    "Falha ao executar comando de finalizacao: " + command, exception);
        }
    }

    private String replacePlaceholders(
            Player player,
            UUID playerId,
            CreationProgress progress,
            String command
    ) {
        return command
                .replace("{player}", player.getName())
                .replace("{uuid}", playerId.toString())
                .replace("{name}", progress.characterName() == null ? "" : progress.characterName())
                .replace("{race}", progress.raceId() == null ? "" : progress.raceId())
                .replace("{height}", progress.hasHeight() ? Double.toString(progress.height()) : "");
    }

    private String stripLeadingSlash(String command) {
        if (command == null) {
            return "";
        }
        String normalized = command.trim();
        return normalized.startsWith("/") ? normalized.substring(1).trim() : normalized;
    }
}
