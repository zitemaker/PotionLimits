package com.zitemaker.potionlimits.listener;

import com.zitemaker.potionlimits.PotionDurationCapService;
import com.zitemaker.potionlimits.PotionUseType;
import com.zitemaker.potionlimits.PvpCombatGate;
import org.bukkit.Material;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.projectiles.ProjectileSource;

public final class PotionThrowListener implements Listener {
  private final PotionDurationCapService capService;
  private final PvpCombatGate combatGate;

  public PotionThrowListener(PotionDurationCapService capService, PvpCombatGate combatGate) {
    this.capService = capService;
    this.combatGate = combatGate;
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onProjectileLaunch(ProjectileLaunchEvent event) {
    Projectile projectile = event.getEntity();
    ProjectileSource shooter = projectile.getShooter();
    if (!(shooter instanceof Player player) || !combatGate.isInCombat(player)) {
      return;
    }

    if (projectile instanceof Arrow arrow) {
      capService.capArrow(arrow);
      return;
    }

    if (!(projectile instanceof ThrownPotion thrownPotion)) {
      return;
    }

    ItemStack original = thrownPotion.getItem();
    Material type = original.getType();
    if (type == Material.SPLASH_POTION) {
      ItemStack capped = capService.capPotionItem(original, PotionUseType.SPLASH_POTION);
      if (capped != original) {
        thrownPotion.setItem(capped);
      }
      return;
    }

    if (type == Material.LINGERING_POTION) {
      ItemStack capped = capService.capPotionItem(original, PotionUseType.LINGERING_POTION);
      if (capped != original) {
        thrownPotion.setItem(capped);
      }
    }
  }
}
