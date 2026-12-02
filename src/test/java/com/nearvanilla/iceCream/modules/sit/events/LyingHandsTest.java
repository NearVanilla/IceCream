package com.nearvanilla.iceCream.modules.sit.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.nearvanilla.iceCream.modules.sit.PoseManager;
import com.nearvanilla.iceCream.modules.sit.SeatSurface;
import com.nearvanilla.iceCream.modules.sit.SitTestSupport;
import java.util.Map;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Slab;
import org.bukkit.entity.Mannequin;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockito.InOrder;

/** Tests that a lying player's own client is shown empty hands, and only their client. */
class LyingHandsTest {
  private static final Map<EquipmentSlot, ItemStack> EMPTY_HANDS =
      Map.of(EquipmentSlot.HAND, ItemStack.empty(), EquipmentSlot.OFF_HAND, ItemStack.empty());

  private SitTestSupport support;
  private PoseManager manager;
  private PoseListener listener;
  private PlayerMock steve;
  private Block slab;
  private ItemStack sword;
  private ItemStack shield;

  @BeforeEach
  void setUp() {
    support = new SitTestSupport();
    manager = support.manager;
    listener = new PoseListener(support.plugin, manager);
    // A spy, to see what Steve's client is sent.
    steve = spy(new PlayerMock(support.server, "Steve"));
    support.server.addPlayer(steve);
    steve.teleport(new Location(support.world, 0.5, 100, 2.5));
    slab = support.blocks.slab(0, 100, 0, Slab.Type.BOTTOM);
    sword = new ItemStack(Material.DIAMOND_SWORD);
    shield = new ItemStack(Material.SHIELD);
    steve.getInventory().setHeldItemSlot(0);
    steve.getInventory().setItem(0, sword);
    steve.getInventory().setItemInOffHand(shield);
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private void lay() {
    manager.lay(steve, SeatSurface.forClicked(slab, support.blocks.shapes).orElseThrow());
  }

  private Mannequin body() {
    return support.world.getEntitiesByClass(Mannequin.class).iterator().next();
  }

  private void assertRealItemsKept() {
    assertEquals(sword, steve.getInventory().getItem(0));
    assertEquals(shield, steve.getInventory().getItemInOffHand());
    assertEquals(sword, body().getEquipment().getItemInMainHand());
    assertEquals(shield, body().getEquipment().getItemInOffHand());
  }

  @Test
  void lyingDownShowsThePlayerEmptyHandsButKeepsTheRealItems() {
    lay();

    verify(steve).sendEquipmentChange(steve, EMPTY_HANDS);
    assertRealItemsKept();
  }

  @Test
  void theEmptyHandsAreSentAgainEveryCheck() {
    lay();

    manager.hideLyingHands();
    manager.hideLyingHands();

    verify(steve, times(3)).sendEquipmentChange(steve, EMPTY_HANDS);
    verify(steve, never()).updateInventory();
    assertRealItemsKept();
  }

  @Test
  void aPlayerWithNothingInTheirHandsIsSentNothing() {
    steve.getInventory().setItem(0, null);
    steve.getInventory().setItemInOffHand(null);
    lay();
    manager.hideLyingHands();

    verify(steve, never()).sendEquipmentChange(eq(steve), anyMap());
  }

  @Test
  void aCreativePlayerIsNeverShownEmptyHands() {
    steve.setGameMode(GameMode.CREATIVE);
    lay();
    manager.hideLyingHands();
    listener.onHeldSlotChange(new PlayerItemHeldEvent(steve, 0, 1));

    verify(steve, never()).sendEquipmentChange(steve, EMPTY_HANDS);
    assertRealItemsKept();
  }

  @Test
  void switchingToCreativeShowsTheRealHandsAgain() {
    lay();
    clearInvocations(steve);

    listener.onGameModeChange(
        new PlayerGameModeChangeEvent(
            steve, GameMode.CREATIVE, PlayerGameModeChangeEvent.Cause.COMMAND, null));

    InOrder order = inOrder(steve);
    order.verify(steve).updateInventory();
    order
        .verify(steve)
        .sendEquipmentChange(
            steve, Map.of(EquipmentSlot.HAND, sword, EquipmentSlot.OFF_HAND, shield));
  }

  @Test
  void switchingToAnotherModeKeepsTheHandsEmpty() {
    lay();
    clearInvocations(steve);

    listener.onGameModeChange(new PlayerGameModeChangeEvent(steve, GameMode.ADVENTURE));

    verify(steve, never()).updateInventory();
  }

  @Test
  void selectingAnotherSlotShowsTheOldSlotAndEmptiesTheNewOne() {
    steve.getInventory().setItem(1, new ItemStack(Material.TORCH));
    lay();
    clearInvocations(steve);

    listener.onHeldSlotChange(new PlayerItemHeldEvent(steve, 0, 1));

    InOrder order = inOrder(steve);
    order.verify(steve).updateInventory();
    order.verify(steve).sendEquipmentChange(steve, EMPTY_HANDS);
    assertRealItemsKept();
    assertEquals(Material.TORCH, steve.getInventory().getItem(1).getType());
  }

  @Test
  void aCancelledSlotChangeOnlyShowsTheRealInventory() {
    lay();
    clearInvocations(steve);
    PlayerItemHeldEvent event = new PlayerItemHeldEvent(steve, 0, 1);
    event.setCancelled(true);

    listener.onHeldSlotChange(event);

    verify(steve).updateInventory();
    verify(steve, never()).sendEquipmentChange(eq(steve), anyMap());
  }

  @Test
  void aSlotChangedByTheServerShowsTheOldSlotAgainOnTheNextCheck() {
    lay();
    clearInvocations(steve);
    steve.getInventory().setHeldItemSlot(1);

    manager.hideLyingHands();

    InOrder order = inOrder(steve);
    order.verify(steve).updateInventory();
    order.verify(steve).sendEquipmentChange(steve, EMPTY_HANDS);
  }

  @Test
  void standingUpShowsTheRealHandsAgain() {
    lay();
    clearInvocations(steve);

    manager.stand(steve);

    InOrder order = inOrder(steve);
    order.verify(steve).updateInventory();
    order
        .verify(steve)
        .sendEquipmentChange(
            steve, Map.of(EquipmentSlot.HAND, sword, EquipmentSlot.OFF_HAND, shield));
    manager.hideLyingHands();
    verify(steve, never()).sendEquipmentChange(steve, EMPTY_HANDS);
  }

  @Test
  void aPlayerWhoIsNotLyingIsLeftAlone() {
    manager.sit(steve, SeatSurface.forClicked(slab, support.blocks.shapes).orElseThrow());

    manager.hideLyingHands();
    listener.onHeldSlotChange(new PlayerItemHeldEvent(steve, 0, 1));
    listener.onGameModeChange(new PlayerGameModeChangeEvent(steve, GameMode.CREATIVE));

    verify(steve, never()).updateInventory();
    verify(steve, never()).sendEquipmentChange(eq(steve), anyMap());
  }
}
