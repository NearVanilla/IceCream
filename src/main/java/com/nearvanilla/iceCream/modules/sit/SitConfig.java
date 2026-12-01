package com.nearvanilla.iceCream.modules.sit;

import com.nearvanilla.iceCream.IceCream;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;

/**
 * Settings for the sit module, read from {@code modules.sit}.
 *
 * @param clickToSit whether players can sit by right-clicking a sittable block
 * @param sittableBlocks the blocks players can sit on by right-clicking them
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 */
public record SitConfig(boolean clickToSit, Set<Material> sittableBlocks) {
  private static final String CONFIG = "modules.sit.";

  /** The blocks players can sit on by clicking, used when the config does not list any. */
  public static final List<String> DEFAULT_SITTABLE_BLOCKS =
      List.of(
          "#minecraft:stairs",
          "#minecraft:slabs",
          "#minecraft:wool_carpets",
          "minecraft:moss_carpet",
          "minecraft:snow");

  /**
   * Creates the settings, copying the block set.
   *
   * @param clickToSit whether players can sit by right-clicking a sittable block
   * @param sittableBlocks the blocks players can sit on by right-clicking them
   */
  public SitConfig {
    sittableBlocks = Set.copyOf(sittableBlocks);
  }

  /**
   * Reads the settings from the plugin config.
   *
   * @return the settings
   */
  public static SitConfig load() {
    List<String> blocks =
        IceCream.config.contains(CONFIG + "sittable-blocks")
            ? IceCream.config.getStringList(CONFIG + "sittable-blocks")
            : DEFAULT_SITTABLE_BLOCKS;
    return new SitConfig(
        IceCream.config.getBoolean(CONFIG + "click-to-sit", true),
        parseBlocks(blocks, IceCream.logger));
  }

  /**
   * Turns config entries into blocks. An entry starting with {@code #} is a block tag, such as
   * {@code #minecraft:stairs}, and any other entry is a block, such as {@code minecraft:snow}. The
   * {@code minecraft:} namespace can be left out. Entries that are not a block or a block tag are
   * skipped with a warning.
   *
   * @param entries the config entries
   * @param logger where to warn about entries that are skipped
   * @return the blocks the entries name
   */
  public static Set<Material> parseBlocks(List<String> entries, Logger logger) {
    Set<Material> blocks = EnumSet.noneOf(Material.class);
    for (String entry : entries) {
      if (entry.startsWith("#")) {
        NamespacedKey key = NamespacedKey.fromString(entry.substring(1));
        Tag<Material> tag =
            key == null ? null : Bukkit.getTag(Tag.REGISTRY_BLOCKS, key, Material.class);
        if (tag == null) {
          logger.warning(
              "modules.sit.sittable-blocks: '" + entry + "' is not a block tag; skipping it.");
          continue;
        }
        blocks.addAll(tag.getValues());
        continue;
      }
      Material material = Material.matchMaterial(entry);
      if (material == null || !material.isBlock()) {
        logger.warning("modules.sit.sittable-blocks: '" + entry + "' is not a block; skipping it.");
        continue;
      }
      blocks.add(material);
    }
    return blocks;
  }
}
