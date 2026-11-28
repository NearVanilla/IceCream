package com.nearvanilla.iceCream.modules.tag;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

/*
 * Adapted from PaperTweaks by Machine_Maker (GPL-3.0).
 * Source: https://github.com/MC-Machinations/PaperTweaks
 * Original file: me.machinemaker.papertweaks.modules.hermitcraft.tag.Tag
 * Adaptations: the game no longer uses an item, so this only recognises the "Tag!" name tags handed
 *   out before, to clear them from inventories.
 */
/**
 * The "Tag!" name tags that were handed to whoever was "it" before the game stopped using an item:
 * PaperTweaks' own, and those earlier builds of this module marked in their persistent data. They
 * no longer do anything, so they are removed from a player's inventory when they log in.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-11-28
 */
public final class LeftoverTagItems {
  private static final Component NAME =
      Component.text("Tag!", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false);

  private final NamespacedKey markerKey;

  /**
   * Creates the checker.
   *
   * @param namespace the namespace earlier builds marked the item with, normally the plugin's
   */
  public LeftoverTagItems(String namespace) {
    this.markerKey = new NamespacedKey(namespace, "tag.item");
  }

  /**
   * Checks whether an item is a leftover tag item. A name tag renamed "Tag!" in an anvil is not
   * one.
   *
   * @param item the item, may be null
   * @return true if it is a tag item handed out by this module or by PaperTweaks
   */
  public boolean isLeftover(ItemStack item) {
    if (item == null || item.getType() != Material.NAME_TAG) return false;
    ItemMeta meta = item.getItemMeta();
    if (meta != null && meta.getPersistentDataContainer().has(markerKey)) return true;
    return paperTweaksItem().isSimilar(item);
  }

  /**
   * Removes every leftover tag item from a player's inventory, including armor and off hand slots.
   *
   * @param player the player
   * @return how many stacks were removed
   */
  public int removeFrom(Player player) {
    PlayerInventory inventory = player.getInventory();
    ItemStack[] contents = inventory.getContents();
    int removed = 0;
    for (int slot = 0; slot < contents.length; slot++) {
      if (!isLeftover(contents[slot])) continue;
      inventory.setItem(slot, null);
      removed++;
    }
    return removed;
  }

  /** The item PaperTweaks used: a name tag named "Tag!" and nothing else. */
  private static ItemStack paperTweaksItem() {
    ItemStack item = new ItemStack(Material.NAME_TAG);
    item.editMeta(meta -> meta.displayName(NAME));
    return item;
  }
}
