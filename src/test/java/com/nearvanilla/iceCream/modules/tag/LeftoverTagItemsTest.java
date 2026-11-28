package com.nearvanilla.iceCream.modules.tag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class LeftoverTagItemsTest {
  private final LeftoverTagItems leftovers = new LeftoverTagItems("icecream");
  private ServerMock server;
  private PlayerMock player;

  @BeforeEach
  void setUp() {
    server = MockBukkit.mock();
    server.addSimpleWorld("world");
    player = server.addPlayer();
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private static ItemStack nameTag(Component name) {
    ItemStack item = new ItemStack(Material.NAME_TAG);
    item.editMeta(meta -> meta.displayName(name));
    return item;
  }

  /** The name tag PaperTweaks handed out: named "Tag!" in yellow, and nothing else. */
  static ItemStack paperTweaksTagItem() {
    return nameTag(
        Component.text("Tag!", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false));
  }

  /** The name tag earlier builds of this module handed out: PaperTweaks' item plus a marker. */
  static ItemStack iceCreamTagItem() {
    ItemStack item = paperTweaksTagItem();
    item.editMeta(
        meta ->
            meta.getPersistentDataContainer()
                .set(new NamespacedKey("icecream", "tag.item"), PersistentDataType.BOOLEAN, true));
    return item;
  }

  @Test
  void recognisesIceCreamTagItems() {
    assertTrue(leftovers.isLeftover(iceCreamTagItem()));
  }

  @Test
  void recognisesARenamedIceCreamTagItemByItsMarker() {
    ItemStack renamed = iceCreamTagItem();
    renamed.editMeta(meta -> meta.displayName(Component.text("Bob")));

    assertTrue(leftovers.isLeftover(renamed));
  }

  @Test
  void recognisesPaperTweaksTagItems() {
    assertTrue(leftovers.isLeftover(paperTweaksTagItem()));
  }

  @Test
  void ignoresOtherItems() {
    assertFalse(leftovers.isLeftover(null));
    assertFalse(leftovers.isLeftover(new ItemStack(Material.NAME_TAG)));
    // What an anvil gives a name tag renamed to "Tag!".
    assertFalse(leftovers.isLeftover(nameTag(Component.text("Tag!"))));
    ItemStack paper = new ItemStack(Material.PAPER);
    paper.editMeta(
        meta ->
            meta.displayName(
                Component.text("Tag!", NamedTextColor.YELLOW)
                    .decoration(TextDecoration.ITALIC, false)));
    assertFalse(leftovers.isLeftover(paper));
  }

  @Test
  void removeFromClearsEveryLeftoverAndKeepsOtherItems() {
    player.getInventory().setItem(0, iceCreamTagItem());
    player.getInventory().setItem(3, paperTweaksTagItem());
    player.getInventory().setItem(5, new ItemStack(Material.DIRT));
    player.getInventory().setItem(6, nameTag(Component.text("Tag!")));
    player.getInventory().setItemInOffHand(iceCreamTagItem());

    assertEquals(3, leftovers.removeFrom(player));

    assertNull(player.getInventory().getItem(0));
    assertNull(player.getInventory().getItem(3));
    assertEquals(Material.AIR, player.getInventory().getItemInOffHand().getType());
    assertEquals(Material.DIRT, player.getInventory().getItem(5).getType());
    assertEquals(Material.NAME_TAG, player.getInventory().getItem(6).getType());
  }

  @Test
  void removeFromWithNothingToRemove() {
    player.getInventory().setItem(5, new ItemStack(Material.DIRT));

    assertEquals(0, leftovers.removeFrom(player));

    assertEquals(Material.DIRT, player.getInventory().getItem(5).getType());
  }
}
