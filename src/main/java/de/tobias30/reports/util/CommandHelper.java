package de.tobias30.reports.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class CommandHelper {

    private CommandHelper() {
    }

    public static boolean hasPermission(CommandSender sender, String permission) {
        if (!(sender instanceof Player player)) {
            return true;
        }
        return player.isOp() || player.hasPermission(permission);
    }

    public static void sendNoPermission(CommandSender sender) {
        sender.sendMessage(Component.text("[Reports] ", NamedTextColor.GOLD)
                .append(Component.text("Keine Berechtigung.", NamedTextColor.RED)));
    }

    public static String joinArguments(String[] args, int startIndex) {
        if (startIndex >= args.length) {
            return "Kein Grund angegeben";
        }

        StringBuilder builder = new StringBuilder();
        for (int i = startIndex; i < args.length; i++) {
            if (i > startIndex) {
                builder.append(' ');
            }
            builder.append(args[i]);
        }
        return builder.toString();
    }

    public static OfflinePlayer resolveOfflinePlayer(String inputName) {
        Player online = Bukkit.getPlayerExact(inputName);
        if (online != null) {
            return online;
        }

        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(inputName);
        if (cached != null) {
            return cached;
        }

        return Bukkit.getOfflinePlayer(inputName);
    }

    public static String senderName(CommandSender sender) {
        if (sender instanceof Player player) {
            return player.getName();
        }
        return "CONSOLE";
    }
}
