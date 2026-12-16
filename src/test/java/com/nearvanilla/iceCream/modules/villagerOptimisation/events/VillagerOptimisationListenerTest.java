package com.nearvanilla.iceCream.modules.villagerOptimisation.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nearvanilla.iceCream.modules.villagerOptimisation.Confinement;
import com.nearvanilla.iceCream.modules.villagerOptimisation.FreezeReason;
import com.nearvanilla.iceCream.modules.villagerOptimisation.FreezeStore;
import com.nearvanilla.iceCream.modules.villagerOptimisation.Restocker;
import com.nearvanilla.iceCream.modules.villagerOptimisation.TestVillagers;
import com.nearvanilla.iceCream.modules.villagerOptimisation.VillagerFreezer;
import com.nearvanilla.iceCream.modules.villagerOptimisation.VillagerOptimisationConfig;
import com.nearvanilla.iceCream.modules.villagerOptimisation.VillagerOptimisationModule;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Villager;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class VillagerOptimisationListenerTest {
  private static final VillagerOptimisationConfig CONFIG =
      new VillagerOptimisationConfig(
          true,
          30,
          Set.of("nobrain"),
          new com.nearvanilla.iceCream.modules.villagerOptimisation.Exemptions(
              true, true, true, true),
          new VillagerOptimisationConfig.Restock(true, 2.0, true),
          new VillagerOptimisationConfig.Messages("frozen", "unfrozen", "stats"));

  private final FreezeStore store = new FreezeStore("icecream");
  private final List<Runnable> nextTick = new ArrayList<>();
  private ServerMock server;
  private PlayerMock player;
  private Confinement confinement;
  private Restocker restocker;
  private VillagerFreezer freezer;
  private VillagerOptimisationListener listener;
  private Villager villager;

  @BeforeEach
  void setUp() {
    server = MockBukkit.mock();
    VillagerOptimisationModule.registerPermission();
    player = server.addPlayer();
    confinement = mock(Confinement.class);
    when(confinement.canCheck(any())).thenReturn(true);
    restocker = mock(Restocker.class);
    freezer = new VillagerFreezer(CONFIG, store, confinement);
    listener = new VillagerOptimisationListener(CONFIG, store, freezer, restocker, nextTick::add);
    villager = TestVillagers.villager();
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private static ItemStack nameTag(String name) {
    ItemStack item = new ItemStack(Material.NAME_TAG);
    item.editMeta(meta -> meta.customName(Component.text(name)));
    return item;
  }

  /** Uses the item on the villager, then lets vanilla name the villager. */
  private void name(ItemStack item, String appliedName) {
    player.getInventory().setItemInMainHand(item);
    listener.onNameTag(new PlayerInteractEntityEvent(player, villager, EquipmentSlot.HAND));
    villager.customName(appliedName == null ? null : Component.text(appliedName));
    nextTick.forEach(Runnable::run);
    nextTick.clear();
  }

  private String actionBar() {
    Component message = player.nextActionBar();
    return message == null ? null : PlainTextComponentSerializer.plainText().serialize(message);
  }

  private void freezeConfined() {
    when(confinement.isConfined(villager)).thenReturn(true);
    freezer.evaluate(villager);
  }

  @Test
  void loadedVillagersAreChecked() {
    when(confinement.isConfined(villager)).thenReturn(true);
    Entity other = mock(Entity.class);

    listener.onEntitiesLoad(new EntitiesLoadEvent(mock(Chunk.class), List.of(other, villager)));

    assertFalse(villager.isAware());
    assertEquals(FreezeReason.CONFINED, store.reason(villager));
  }

  @Test
  void triggerNameTagFreezesAfterATick() {
    player.getInventory().setItemInMainHand(nameTag("nobrain"));
    listener.onNameTag(new PlayerInteractEntityEvent(player, villager, EquipmentSlot.HAND));

    assertTrue(villager.isAware());
    assertEquals(1, nextTick.size());

    villager.customName(Component.text("nobrain"));
    nextTick.forEach(Runnable::run);

    assertFalse(villager.isAware());
    assertEquals(FreezeReason.NAME_TAG, store.reason(villager));
    assertEquals("frozen", actionBar());
  }

  @Test
  void otherNameTagsAndItemsAreIgnored() {
    name(nameTag("Bob"), "Bob");
    assertTrue(nextTick.isEmpty());

    ItemStack paper = new ItemStack(Material.PAPER);
    paper.editMeta(meta -> meta.customName(Component.text("nobrain")));
    name(paper, null);

    assertTrue(villager.isAware());
    assertNull(store.reason(villager));
    assertNull(actionBar());
  }

  @Test
  void nameTagThatDidNotNameTheVillagerIsIgnored() {
    name(nameTag("nobrain"), null);

    assertTrue(villager.isAware());
    assertNull(actionBar());
  }

  @Test
  void playersWithoutPermissionCannotFreeze() {
    player.addAttachment(
        MockBukkit.createMockPlugin(), VillagerOptimisationModule.NAME_TAG_PERMISSION, false);

    name(nameTag("nobrain"), "nobrain");

    assertTrue(villager.isAware());
    assertNull(store.reason(villager));
  }

  @Test
  void permissionIsGrantedToEveryoneByDefault() {
    assertTrue(
        !player.isOp() && player.hasPermission(VillagerOptimisationModule.NAME_TAG_PERMISSION));
  }

  @Test
  void renamingANameTaggedVillagerUnfreezesIt() {
    name(nameTag("nobrain"), "nobrain");
    actionBar();

    name(nameTag("Bob"), "Bob");

    assertTrue(villager.isAware());
    assertNull(store.reason(villager));
    assertEquals("unfrozen", actionBar());
  }

  @Test
  void renamingAConfinedNameTaggedVillagerKeepsItFrozenQuietly() {
    name(nameTag("nobrain"), "nobrain");
    actionBar();
    when(confinement.isConfined(villager)).thenReturn(true);

    name(nameTag("Bob"), "Bob");

    assertFalse(villager.isAware());
    assertEquals(FreezeReason.CONFINED, store.reason(villager));
    assertNull(actionBar());
  }

  @Test
  void frozenVillagersTryToRestockWhenUsed() {
    freezeConfined();

    listener.onInteractRestock(new PlayerInteractEntityEvent(player, villager));

    verify(restocker).tryRestock(villager);
  }

  @Test
  void villagersWeDidNotFreezeAreNotRestocked() {
    listener.onInteractRestock(new PlayerInteractEntityEvent(player, villager));

    verify(restocker, never()).tryRestock(any());
  }
}
