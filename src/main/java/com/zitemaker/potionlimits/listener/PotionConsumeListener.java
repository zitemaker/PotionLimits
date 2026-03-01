package com.zitemaker.potionlimits.listener;

import com.zitemaker.potionlimits.PotionDurationCapService;
import com.zitemaker.potionlimits.PotionUseType;
import com.zitemaker.potionlimits.PvpCombatGate;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;

public final class PotionConsumeListener implements Listener {
  private final PotionDurationCapService capService;
  private final PvpCombatGate combatGate;

  public PotionConsumeListener(PotionDurationCapService capService, PvpCombatGate combatGate) {
    this.capService = capService;
    this.combatGate = combatGate;
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onItemConsume(PlayerItemConsumeEvent event) {
    if (!combatGate.isInCombat(event.getPlayer())) {
      return;
    }

    ItemStack original = event.getItem();
    ItemStack capped = capService.capPotionItem(original, PotionUseType.POTION);
    if (capped != original) {
      event.setItem(capped);
    }
  }
}
