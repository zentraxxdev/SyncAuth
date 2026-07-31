package com.syncauth;

import com.syncauth.commands.LinkCommand;
import com.syncauth.commands.SyncAuthAdminCommand;
import com.syncauth.commands.TwoFactorCommand;
import com.syncauth.config.ConfigManager;
import com.syncauth.database.DatabaseManager;
import com.syncauth.discord.DiscordBotManager;
import com.syncauth.gui.GuiManager;
import com.syncauth.listeners.GuiListener;
import com.syncauth.listeners.PlayerFreezeListener;
import com.syncauth.listeners.PlayerJoinQuitListener;
import com.syncauth.luckperms.RoleSyncManager;
import com.syncauth.managers.AuthManager;
import com.syncauth.managers.CodeManager;
import org.bukkit.plugin.java.JavaPlugin;

public class SyncAuthPlugin extends JavaPlugin {

    private static SyncAuthPlugin instance;
    private ConfigManager configManager;
    private DatabaseManager databaseManager;
    private CodeManager codeManager;
    private AuthManager authManager;
    private RoleSyncManager roleSyncManager;
    private DiscordBotManager discordBotManager;
    private GuiManager guiManager;

    @Override
    public void onEnable() {
        instance = this;

        // 1. Load Configurations
        this.configManager = new ConfigManager(this);

        // 2. Initialize Database
        this.databaseManager = new DatabaseManager(this);

        // 3. Initialize Logic Managers & GUI
        this.codeManager = new CodeManager(this);
        this.authManager = new AuthManager(this);
        this.guiManager = new GuiManager(this);

        // 4. Initialize LuckPerms Entegrasyonu
        this.roleSyncManager = new RoleSyncManager(this);

        // 5. Initialize Discord Bot (Async ready)
        this.discordBotManager = new DiscordBotManager(this);

        // 6. Register Event Listeners
        getServer().getPluginManager().registerEvents(new PlayerFreezeListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerJoinQuitListener(this), this);
        getServer().getPluginManager().registerEvents(new GuiListener(this), this);

        // 7. Register Command Executors & TabCompleters
        if (getCommand("link") != null) {
            getCommand("link").setExecutor(new LinkCommand(this));
        }
        if (getCommand("2fa") != null) {
            TwoFactorCommand twoFactorCmd = new TwoFactorCommand(this);
            getCommand("2fa").setExecutor(twoFactorCmd);
            getCommand("2fa").setTabCompleter(twoFactorCmd);
        }
        if (getCommand("syncauth") != null) {
            SyncAuthAdminCommand adminCmd = new SyncAuthAdminCommand(this);
            getCommand("syncauth").setExecutor(adminCmd);
            getCommand("syncauth").setTabCompleter(adminCmd);
        }

        getLogger().info("SyncAuth Plugin v" + getDescription().getVersion() + " successfully enabled!");
    }

    @Override
    public void onDisable() {
        if (discordBotManager != null) {
            discordBotManager.shutdown();
        }
        if (databaseManager != null) {
            databaseManager.closeConnection();
        }
        getLogger().info("SyncAuth Plugin disabled.");
    }

    public static SyncAuthPlugin getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public CodeManager getCodeManager() {
        return codeManager;
    }

    public AuthManager getAuthManager() {
        return authManager;
    }

    public RoleSyncManager getRoleSyncManager() {
        return roleSyncManager;
    }

    public DiscordBotManager getDiscordBotManager() {
        return discordBotManager;
    }

    public GuiManager getGuiManager() {
        return guiManager;
    }
}
