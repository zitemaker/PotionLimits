package com.zitemaker.potionlimits;

import me.chancesd.pvpmanager.player.CombatPlayer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class PvpCombatGate {
  private static final String PVP_MANAGER_PLUGIN_NAME = "PvPManager";

  public boolean isInCombat(Player player) {
    if (!Bukkit.getPluginManager().isPluginEnabled(PVP_MANAGER_PLUGIN_NAME)) {
      return false;
    }

    CombatPlayer combatPlayer = CombatPlayer.get(player);
    return combatPlayer != null && combatPlayer.isInCombat();
  }
}
