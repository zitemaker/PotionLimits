package com.zitemaker.potionlimits.command;

import com.zitemaker.potionlimits.PotionLimitsPlugin;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

public final class PotionLimitsCommand implements CommandExecutor, TabCompleter {
  private final PotionLimitsPlugin plugin;

  public PotionLimitsCommand(PotionLimitsPlugin plugin) {
    this.plugin = plugin;
  }

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
      plugin.reloadCaps();
      sender.sendMessage("PotionLimits configuration reloaded.");
      return true;
    }

    sender.sendMessage("Usage: /" + label + " reload");
    return true;
  }

  @Override
  public List<String> onTabComplete(
      CommandSender sender, Command command, String alias, String[] args) {
    if (args.length == 1 && "reload".startsWith(args[0].toLowerCase(Locale.ROOT))) {
      return List.of("reload");
    }
    return Collections.emptyList();
  }
}
