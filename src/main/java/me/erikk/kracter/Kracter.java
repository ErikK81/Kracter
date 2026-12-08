package me.erikk.kracter;

import me.erikk.kracter.command.CharacterCommand;
import me.erikk.kracter.api.KracterAPI;
import me.erikk.kracter.config.ConfigurationManager;
import me.erikk.kracter.individuality.IndividualityConfigLoader;
import me.erikk.kracter.individuality.IndividualityEffectService;
import me.erikk.kracter.individuality.IndividualityManager;
import me.erikk.kracter.integration.luckperms.LuckPermsIntegration;
import me.erikk.kracter.integration.mmocore.MMOCoreIntegration;
import me.erikk.kracter.listener.SessionListener;
import me.erikk.kracter.persistence.CharacterPersistence;
import me.erikk.kracter.placeholder.KracterPlaceholderExpansion;
import me.erikk.kracter.session.SessionManager;
import me.erikk.kracter.ui.engine.UIManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.ServicePriority;

public final class Kracter extends JavaPlugin {

    private ConfigurationManager configurationManager;
    private SessionManager sessionManager;
    private IndividualityManager individualityManager;
    private KracterAPI api;
    private UIManager uiManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveStageResource("race.yml");
        saveStageResource("height.yml");
        saveStageResource("attributes.yml");
        saveStageResource("equipment.yml");
        saveStageResource("identity.yml");
        saveStageResource("commands.yml");
        saveStageResource("interfaces.yml");
        saveStageResource("canvas.yml");
        saveStageResource("themes.yml");
        saveStageResource("resource-pack.yml");
        saveStageResource("lang.yml");
        saveResource("individualities.yml", false);

        configurationManager = new ConfigurationManager(this);
        uiManager = new UIManager(this);
        LuckPermsIntegration luckPerms = new LuckPermsIntegration();
        MMOCoreIntegration mmocore = new MMOCoreIntegration();
        individualityManager = new IndividualityManager(luckPerms);
        reloadIndividualities();
        CharacterPersistence persistence = new CharacterPersistence(this);
        IndividualityEffectService effects = new IndividualityEffectService(individualityManager, mmocore, luckPerms);
        sessionManager = new SessionManager(this, configurationManager, uiManager,
                individualityManager, persistence, effects);
        api = new KracterAPI(sessionManager, uiManager);
        getServer().getServicesManager().register(KracterAPI.class, api, this, ServicePriority.Normal);

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new KracterPlaceholderExpansion(this).register();
            getLogger().info("PlaceholderAPI expansion registered.");
        }

        CharacterCommand characterCommand = new CharacterCommand(this, sessionManager);
        if (getCommand("character") == null) {
            getLogger().severe("The character command is missing from plugin.yml.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        getCommand("character").setExecutor(characterCommand);
        getCommand("character").setTabCompleter(characterCommand);

        getServer().getPluginManager().registerEvents(new SessionListener(this, sessionManager), this);
        getServer().getScheduler().runTaskTimer(this, sessionManager::tick, 1L, 1L);
        getServer().getScheduler().runTask(this,
                () -> getServer().getOnlinePlayers().forEach(sessionManager::recover));

        getLogger().info("Character Creator enabled. Individualities: " + individualityManager.all().size());
        getLogger().info("MMOCore integration: " + (mmocore.isAvailable() ? "available" : "optional/unavailable"));
        getLogger().info("LuckPerms integration: " + (luckPerms.isAvailable() ? "available" : "optional/unavailable"));
    }

    @Override
    public void onDisable() {
        if (api != null) {
            getServer().getServicesManager().unregister(KracterAPI.class, api);
        }
        if (sessionManager != null) {
            sessionManager.closeAll();
        }
        if (uiManager != null) {
            uiManager.closeAll();
        }
    }

    public void reloadPluginConfiguration() {
        reloadConfig();
        configurationManager.reload();
        uiManager.reload();
        reloadIndividualities();
    }

    public ConfigurationManager configuration() {
        return configurationManager;
    }

    public KracterAPI getAPI() {
        return api;
    }

    public KracterAPI api() {
        return api;
    }

    public UIManager ui() {
        return uiManager;
    }

    private void reloadIndividualities() {
        IndividualityConfigLoader loader = new IndividualityConfigLoader(this);
        individualityManager.reload(loader.load(new java.io.File(getDataFolder(), "individualities.yml")));
    }

    private void saveStageResource(String fileName) {
        saveResource(fileName, false);
    }

}
