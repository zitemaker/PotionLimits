package com.zitemaker.potionlimits;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Arrow;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

public final class PotionDurationCapService {
  private static final int ARROW_DURATION_MULTIPLIER = 8;

  private final EnumMap<PotionUseType, Map<PotionEffectType, Integer>> capsByType =
      new EnumMap<>(PotionUseType.class);

  public void load(FileConfiguration config, Logger logger) {
    EnumMap<PotionUseType, Map<PotionEffectType, Integer>> loaded =
        new EnumMap<>(PotionUseType.class);
    ConfigurationSection root = config.getConfigurationSection("duration-caps");
    for (PotionUseType useType : PotionUseType.values()) {
      Map<PotionEffectType, Integer> caps = new HashMap<>();
      if (root != null) {
        ConfigurationSection typeSection = root.getConfigurationSection(useType.configKey());
        if (typeSection != null) {
          readCaps(typeSection, caps, logger, useType);
        }
      }
      loaded.put(useType, Collections.unmodifiableMap(caps));
    }

    capsByType.clear();
    capsByType.putAll(loaded);
  }

  public ItemStack capPotionItem(ItemStack input, PotionUseType useType) {
    if (!isHandledMaterial(input.getType(), useType)) {
      return input;
    }

    Map<PotionEffectType, Integer> limits = capsByType.get(useType);
    if (limits == null || limits.isEmpty()) {
      return input;
    }

    ItemMeta rawMeta = input.getItemMeta();
    if (!(rawMeta instanceof PotionMeta potionMeta)) {
      return input;
    }

    PotionType basePotionType = potionMeta.getBasePotionType();
    List<PotionEffect> baseEffects =
        basePotionType == null ? List.of() : basePotionType.getPotionEffects();
    List<PotionEffect> customEffects = potionMeta.getCustomEffects();
    if (baseEffects.isEmpty() && customEffects.isEmpty()) {
      return input;
    }

    boolean rewriteBase = hasCappedEffect(baseEffects, limits, 1);
    boolean rewriteCustom = hasCappedEffect(customEffects, limits, 1);
    if (!rewriteBase && !rewriteCustom) {
      return input;
    }

    ItemStack updated = input.clone();
    PotionMeta updatedMeta = (PotionMeta) updated.getItemMeta();
    if (updatedMeta == null) {
      return input;
    }

    if (rewriteBase) {
      Map<PotionEffectType, PotionEffect> merged = new HashMap<>();
      copyCapped(baseEffects, limits, merged, 1);
      copyCapped(customEffects, limits, merged, 1);
      updatedMeta.setBasePotionType(PotionType.WATER);
      updatedMeta.clearCustomEffects();
      for (PotionEffect effect : merged.values()) {
        updatedMeta.addCustomEffect(effect, true);
      }
    } else {
      updatedMeta.clearCustomEffects();
      for (PotionEffect effect : customEffects) {
        updatedMeta.addCustomEffect(cap(effect, limits, 1), true);
      }
    }

    updated.setItemMeta(updatedMeta);
    return updated;
  }

  public void capArrow(Arrow arrow) {
    Map<PotionEffectType, Integer> limits = capsByType.get(PotionUseType.TIPPED_ARROW);
    if (limits == null || limits.isEmpty()) {
      return;
    }

    PotionType basePotionType = arrow.getBasePotionType();
    List<PotionEffect> baseEffects =
        basePotionType == null ? List.of() : basePotionType.getPotionEffects();
    List<PotionEffect> customEffects = arrow.getCustomEffects();
    if (baseEffects.isEmpty() && customEffects.isEmpty()) {
      return;
    }

    boolean rewriteBase = hasCappedEffect(baseEffects, limits, ARROW_DURATION_MULTIPLIER);
    boolean rewriteCustom = hasCappedEffect(customEffects, limits, ARROW_DURATION_MULTIPLIER);
    if (!rewriteBase && !rewriteCustom) {
      return;
    }

    if (rewriteBase) {
      Map<PotionEffectType, PotionEffect> merged = new HashMap<>();
      copyCapped(baseEffects, limits, merged, ARROW_DURATION_MULTIPLIER);
      copyCapped(customEffects, limits, merged, ARROW_DURATION_MULTIPLIER);
      arrow.setBasePotionType(PotionType.WATER);
      arrow.clearCustomEffects();
      for (PotionEffect effect : merged.values()) {
        arrow.addCustomEffect(effect, true);
      }
      return;
    }

    arrow.clearCustomEffects();
    for (PotionEffect effect : customEffects) {
      arrow.addCustomEffect(cap(effect, limits, ARROW_DURATION_MULTIPLIER), true);
    }
  }

  private static void readCaps(
      ConfigurationSection section,
      Map<PotionEffectType, Integer> caps,
      Logger logger,
      PotionUseType useType) {
    for (String key : section.getKeys(false)) {
      PotionEffectType effectType = resolveEffectType(key);
      if (effectType == null) {
        logger.warning("Unknown potion effect in " + useType.configKey() + ": " + key);
        continue;
      }

      int seconds = section.getInt(key, -1);
      if (seconds < 0) {
        logger.warning("Ignoring negative cap in " + useType.configKey() + " for " + key);
        continue;
      }

      caps.put(effectType, toTicks(seconds));
    }
  }

  private static boolean hasCappedEffect(
      Collection<PotionEffect> effects,
      Map<PotionEffectType, Integer> limits,
      int durationMultiplier) {
    for (PotionEffect effect : effects) {
      Integer maxTicks = scaledMaxTicks(limits.get(effect.getType()), durationMultiplier);
      if (maxTicks != null && effect.getDuration() > maxTicks) {
        return true;
      }
    }
    return false;
  }

  private static void copyCapped(
      Collection<PotionEffect> source,
      Map<PotionEffectType, Integer> limits,
      Map<PotionEffectType, PotionEffect> destination,
      int durationMultiplier) {
    for (PotionEffect effect : source) {
      destination.put(effect.getType(), cap(effect, limits, durationMultiplier));
    }
  }

  private static PotionEffect cap(
      PotionEffect effect, Map<PotionEffectType, Integer> limits, int durationMultiplier) {
    Integer maxTicks = scaledMaxTicks(limits.get(effect.getType()), durationMultiplier);
    if (maxTicks == null || effect.getDuration() <= maxTicks) {
      return effect;
    }

    return new PotionEffect(
        effect.getType(),
        maxTicks,
        effect.getAmplifier(),
        effect.isAmbient(),
        effect.hasParticles(),
        effect.hasIcon());
  }

  private static Integer scaledMaxTicks(Integer configuredMaxTicks, int durationMultiplier) {
    if (configuredMaxTicks == null) {
      return null;
    }
    long scaled = configuredMaxTicks.longValue() * durationMultiplier;
    if (scaled > Integer.MAX_VALUE) {
      return Integer.MAX_VALUE;
    }
    return (int) scaled;
  }

  private static boolean isHandledMaterial(Material material, PotionUseType useType) {
    return switch (useType) {
      case POTION -> material == Material.POTION;
      case SPLASH_POTION -> material == Material.SPLASH_POTION;
      case LINGERING_POTION -> material == Material.LINGERING_POTION;
      case TIPPED_ARROW -> false;
    };
  }

  private static PotionEffectType resolveEffectType(String raw) {
    String normalized = raw.toLowerCase(Locale.ROOT);
    NamespacedKey key = normalized.contains(":")
        ? NamespacedKey.fromString(normalized)
        : NamespacedKey.minecraft(normalized);
    if (key == null) {
      return null;
    }
    PotionEffectType fromKey = PotionEffectType.getByKey(key);
    if (fromKey != null) {
      return fromKey;
    }
    return PotionEffectType.getByName(raw.toUpperCase(Locale.ROOT));
  }

  private static int toTicks(int seconds) {
    long ticks = seconds * 20L;
    if (ticks > Integer.MAX_VALUE) {
      return Integer.MAX_VALUE;
    }
    return (int) ticks;
  }
}
