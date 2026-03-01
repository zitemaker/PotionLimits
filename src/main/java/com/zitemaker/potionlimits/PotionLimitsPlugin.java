package com.zitemaker.potionlimits;

import com.zitemaker.potionlimits.command.PotionLimitsCommand;
import com.zitemaker.potionlimits.listener.PotionConsumeListener;
import com.zitemaker.potionlimits.listener.PotionThrowListener;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class PotionLimitsPlugin extends JavaPlugin {
  private final PotionDurationCapService capService = new PotionDurationCapService();
  private final PvpCombatGate combatGate = new PvpCombatGate();

  @Override
  public void onEnable() {
    saveDefaultConfig();
    reloadCaps();
    if (!getServer().getPluginManager().isPluginEnabled("PvPManager")) {
      getLogger().warning("PvPManager not found. Potion limits are inactive until it is enabled.");
    }
    getServer()
        .getPluginManager()
        .registerEvents(new PotionConsumeListener(capService, combatGate), this);
    getServer()
        .getPluginManager()
        .registerEvents(new PotionThrowListener(capService, combatGate), this);
    registerCommands();
  }

  public void reloadCaps() {
    reloadConfig();
    capService.load(getConfig(), getLogger());
  }

  private void registerCommands() {
    PluginCommand command = getCommand("potionlimits");
    if (command == null) {
      getLogger().severe("command missing from plugin.yml");
      return;
    }
    PotionLimitsCommand executor = new PotionLimitsCommand(this);
    command.setExecutor(executor);
    command.setTabCompleter(executor);
  }
}
