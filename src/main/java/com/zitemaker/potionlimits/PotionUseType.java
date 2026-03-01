package com.zitemaker.potionlimits;

public enum PotionUseType {
  POTION("potion"),
  SPLASH_POTION("splash_potion"),
  LINGERING_POTION("lingering_potion"),
  TIPPED_ARROW("tipped_arrow");

  private final String configKey;

  PotionUseType(String configKey) {
    this.configKey = configKey;
  }

  public String configKey() {
    return configKey;
  }
}
