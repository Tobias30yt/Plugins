package de.tobias30.reports;

import de.tobias30.reports.commands.AdminBMenuCommand;
import de.tobias30.reports.commands.AdminCommandsCommand;
import de.tobias30.reports.commands.BanCommand;
import de.tobias30.reports.commands.ChatLogCommand;
import de.tobias30.reports.commands.HistoryCommand;
import de.tobias30.reports.commands.KickCommand;
import de.tobias30.reports.commands.MuteCommand;
import de.tobias30.reports.commands.ReportCommand;
import de.tobias30.reports.commands.ReportsAdminCommand;
import de.tobias30.reports.commands.TempBanCommand;
import de.tobias30.reports.commands.TempMuteCommand;
import de.tobias30.reports.commands.UnbanCommand;
import de.tobias30.reports.commands.UnmuteCommand;
import de.tobias30.reports.commands.WarnCommand;
import de.tobias30.reports.commands.WarningsCommand;
import de.tobias30.reports.commands.TeamCommand;
import de.tobias30.reports.commands.TeamsCommand;
import de.tobias30.reports.commands.TeamInvitationsCommand;
import de.tobias30.reports.listeners.EventListener;
import de.tobias30.reports.managers.AdminGuiManager;
import de.tobias30.reports.managers.ChatLogManager;import de.tobias30.reports.managers.AnvilSearchManager;import de.tobias30.reports.managers.DataManager;
import de.tobias30.reports.managers.GUIManager;
import de.tobias30.reports.managers.PunishmentManager;
import de.tobias30.reports.managers.ReportManager;
import de.tobias30.reports.managers.TeamManager;
import de.tobias30.reports.managers.TeamGuiManager;
import org.bukkit.command.PluginCommand;
import de.tobias30.reports.managers.TablistManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class Reports extends JavaPlugin {

    private DataManager dataManager;
    private ReportManager reportManager;
    private ChatLogManager chatLogManager;
    private PunishmentManager punishmentManager;
    private AdminGuiManager adminGuiManager;
    private TablistManager tablistManager;
    private TeamManager teamManager;
    private TeamGuiManager teamGuiManager;
    private AnvilSearchManager anvilSearchManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.dataManager = new DataManager(this);
        this.reportManager = new ReportManager(dataManager);
        this.chatLogManager = new ChatLogManager(this);
        this.punishmentManager = new PunishmentManager(this);
        this.adminGuiManager = new AdminGuiManager(this, punishmentManager);
        this.teamManager = new TeamManager(this);
        this.anvilSearchManager = new AnvilSearchManager(this, teamManager, null);
        this.teamGuiManager = new TeamGuiManager(this, teamManager, anvilSearchManager);
        this.anvilSearchManager.setTeamGuiManager(teamGuiManager);
        GUIManager guiManager = new GUIManager(this, reportManager, chatLogManager);

        this.tablistManager = new TablistManager(this);
        this.tablistManager.start();

        PluginCommand reportCommand = Objects.requireNonNull(getCommand("report"), "Command /report fehlt in plugin.yml");
        PluginCommand reportsCommand = Objects.requireNonNull(getCommand("reports"), "Command /reports fehlt in plugin.yml");
        PluginCommand chatlogsCommand = Objects.requireNonNull(getCommand("chatlogs"), "Command /chatlogs fehlt in plugin.yml");
        PluginCommand banCommand = Objects.requireNonNull(getCommand("ban"), "Command /ban fehlt in plugin.yml");
        PluginCommand tempBanCommand = Objects.requireNonNull(getCommand("tempban"), "Command /tempban fehlt in plugin.yml");
        PluginCommand muteCommand = Objects.requireNonNull(getCommand("mute"), "Command /mute fehlt in plugin.yml");
        PluginCommand tempMuteCommand = Objects.requireNonNull(getCommand("tempmute"), "Command /tempmute fehlt in plugin.yml");
        PluginCommand unbanCommand = Objects.requireNonNull(getCommand("unban"), "Command /unban fehlt in plugin.yml");
        PluginCommand unmuteCommand = Objects.requireNonNull(getCommand("unmute"), "Command /unmute fehlt in plugin.yml");
        PluginCommand kickCommand = Objects.requireNonNull(getCommand("kick"), "Command /kick fehlt in plugin.yml");
        PluginCommand warnCommand = Objects.requireNonNull(getCommand("warn"), "Command /warn fehlt in plugin.yml");
        PluginCommand warningsCommand = Objects.requireNonNull(getCommand("warnings"), "Command /warnings fehlt in plugin.yml");
        PluginCommand historyCommand = Objects.requireNonNull(getCommand("history"), "Command /history fehlt in plugin.yml");
        PluginCommand adminBMenuCommand = Objects.requireNonNull(getCommand("adminbmenu"), "Command /adminbmenu fehlt in plugin.yml");
        PluginCommand adminCommandsCommand = Objects.requireNonNull(getCommand("admincommands"), "Command /admincommands fehlt in plugin.yml");
        PluginCommand teamCommand = Objects.requireNonNull(getCommand("team"), "Command /team fehlt in plugin.yml");
        PluginCommand teamsCommand = Objects.requireNonNull(getCommand("teams"), "Command /teams fehlt in plugin.yml");
        PluginCommand teamcallsCommand = Objects.requireNonNull(getCommand("teamcalls"), "Command /teamcalls fehlt in plugin.yml");

        reportCommand.setExecutor(new ReportCommand(guiManager));
        reportsCommand.setExecutor(new ReportsAdminCommand(guiManager));
        chatlogsCommand.setExecutor(new ChatLogCommand(guiManager));
        banCommand.setExecutor(new BanCommand(punishmentManager));
        tempBanCommand.setExecutor(new TempBanCommand(punishmentManager));
        muteCommand.setExecutor(new MuteCommand(punishmentManager));
        tempMuteCommand.setExecutor(new TempMuteCommand(punishmentManager));
        unbanCommand.setExecutor(new UnbanCommand(punishmentManager));
        unmuteCommand.setExecutor(new UnmuteCommand(punishmentManager));
        kickCommand.setExecutor(new KickCommand(punishmentManager));
        warnCommand.setExecutor(new WarnCommand(punishmentManager));
        warningsCommand.setExecutor(new WarningsCommand(punishmentManager));
        historyCommand.setExecutor(new HistoryCommand(punishmentManager));
        adminBMenuCommand.setExecutor(new AdminBMenuCommand(adminGuiManager));
        adminCommandsCommand.setExecutor(new AdminCommandsCommand(adminGuiManager));
        teamCommand.setExecutor(new TeamCommand(teamManager, teamGuiManager, anvilSearchManager));
        teamsCommand.setExecutor(new TeamsCommand(teamGuiManager));
        teamcallsCommand.setExecutor(new TeamInvitationsCommand(teamGuiManager));

        getServer().getPluginManager().registerEvents(new EventListener(this, reportManager, chatLogManager, punishmentManager, guiManager, adminGuiManager, teamGuiManager, anvilSearchManager), this);
    }

    @Override
    public void onDisable() {
        if (reportManager != null) {
            reportManager.saveNow();
        }

        if (chatLogManager != null) {
            chatLogManager.shutdown();
        }

        if (punishmentManager != null) {
            punishmentManager.saveNow();
        }

        if (teamManager != null) {
            teamManager.saveNow();
        }

        if (tablistManager != null) {
            tablistManager.stop();
        }
    }
}
