package com.nearvanilla.iceCream.modules.tag.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nearvanilla.iceCream.modules.tag.TagConfig;
import com.nearvanilla.iceCream.modules.tag.TagGame;
import com.nearvanilla.iceCream.modules.tag.TagItem;
import com.nearvanilla.iceCream.modules.tag.TagStore;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.Allay;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Zombie;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.InventoryType.SlotType;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class TagItemProtectionListenerTest {
  /** Raw slot of the first hotbar slot when a chest is open, after the chest's 27 slots. */
  private static final int CHEST_HOTBAR_0 = 27 + 27;

  private final TagStore store = new TagStore("icecream");
  private final TagItem item = new TagItem("icecream");
  private ServerMock server;
  private PlayerMock alex;

  @BeforeEach
  void setUp() {
    server = MockBukkit.mock();
    server.addSimpleWorld("world");
    alex = server.addPlayer("Alex");
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  /** Makes Alex "it", with the tag item in the first hotbar slot, held. */
  private TagItemProtectionListener alexIsIt(boolean preventTagDestruction) {
    TagGame game =
        new TagGame(
            new TagConfig(false, 0, preventTagDestruction),
            store,
            item,
            server.getScoreboardManager().getMainScoreboard(),
            mock(Audience.class),
            System::currentTimeMillis);
    game.give(alex, alex);
    alex.getInventory().setHeldItemSlot(0);
    assertTrue(item.isTagItem(alex.getInventory().getItem(0)));
    return new TagItemProtectionListener(game);
  }

  private ItemStack tagItem() {
    return alex.getInventory().getItem(0);
  }

  // Entities

  @Test
  void theTagItemCannotBeUsedOnMobs() {
    TagItemProtectionListener listener = alexIsIt(true);
    PlayerInteractEntityEvent event = interact(mock(Zombie.class), EquipmentSlot.HAND);

    listener.onPlayerInteractEntity(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void theTagItemCannotGoInAnItemFrame() {
    TagItemProtectionListener listener = alexIsIt(true);
    PlayerInteractEntityEvent event = interact(mock(ItemFrame.class), EquipmentSlot.HAND);

    listener.onPlayerInteractEntity(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void theTagItemCannotGoOnAnArmorStand() {
    TagItemProtectionListener listener = alexIsIt(true);
    PlayerInteractAtEntityEvent event =
        new PlayerInteractAtEntityEvent(
            alex, mock(ArmorStand.class), new Vector(0, 1, 0), EquipmentSlot.HAND);

    listener.onPlayerInteractEntity(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void theTagItemCannotBeUsedFromTheOffHand() {
    TagItemProtectionListener listener = alexIsIt(true);
    alex.getInventory().setItemInOffHand(tagItem());
    alex.getInventory().setItem(0, null);
    PlayerInteractEntityEvent event = interact(mock(Allay.class), EquipmentSlot.OFF_HAND);

    listener.onPlayerInteractEntity(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void theTagItemCanBeUsedOnMobsWhenProtectionIsOff() {
    TagItemProtectionListener listener = alexIsIt(false);
    PlayerInteractEntityEvent event = interact(mock(Zombie.class), EquipmentSlot.HAND);

    listener.onPlayerInteractEntity(event);

    assertFalse(event.isCancelled());
  }

  @Test
  void otherNameTagsCanBeUsedOnMobs() {
    TagItemProtectionListener listener = alexIsIt(true);
    alex.getInventory().setItemInMainHand(new ItemStack(Material.NAME_TAG));
    PlayerInteractEntityEvent event = interact(mock(Zombie.class), EquipmentSlot.HAND);

    listener.onPlayerInteractEntity(event);

    assertFalse(event.isCancelled());
  }

  // Dropping

  @Test
  void theTagItemCannotBeDropped() {
    TagItemProtectionListener listener = alexIsIt(true);
    PlayerDropItemEvent event = drop(tagItem());

    listener.onPlayerDropItem(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void theTagItemFallsForItsHolderWhenThereIsNoRoomToPutItBack() {
    TagItemProtectionListener listener = alexIsIt(true);
    ItemStack tag = tagItem();
    fillStorage();
    PlayerDropItemEvent event = drop(tag);

    listener.onPlayerDropItem(event);

    assertFalse(event.isCancelled());
    Item dropped = event.getItemDrop();
    verify(dropped).setOwner(alex.getUniqueId());
    verify(dropped).setPickupDelay(0);
    verify(dropped).setInvulnerable(true);
    verify(dropped).setUnlimitedLifetime(true);
  }

  @Test
  void theTagItemCanBeDroppedWhenProtectionIsOff() {
    TagItemProtectionListener listener = alexIsIt(false);
    PlayerDropItemEvent event = drop(tagItem());

    listener.onPlayerDropItem(event);

    assertFalse(event.isCancelled());
  }

  @Test
  void otherItemsCanBeDropped() {
    TagItemProtectionListener listener = alexIsIt(true);
    PlayerDropItemEvent event = drop(new ItemStack(Material.NAME_TAG));

    listener.onPlayerDropItem(event);

    assertFalse(event.isCancelled());
  }

  // Clicks into other inventories

  @Test
  void theTagItemCannotBePlacedInAChest() {
    TagItemProtectionListener listener = alexIsIt(true);
    InventoryView view = alex.openInventory(chest());
    alex.setItemOnCursor(tagItem());

    InventoryClickEvent event = click(view, 0, ClickType.LEFT, InventoryAction.PLACE_ALL);
    listener.onInventoryClick(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void theTagItemCannotBeShiftClickedIntoAChest() {
    TagItemProtectionListener listener = alexIsIt(true);
    InventoryView view = alex.openInventory(chest());

    InventoryClickEvent event =
        click(view, CHEST_HOTBAR_0, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY);
    event.setCurrentItem(tagItem());
    listener.onInventoryClick(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void theTagItemCannotBeMovedIntoAChestWithANumberKey() {
    TagItemProtectionListener listener = alexIsIt(true);
    InventoryView view = alex.openInventory(chest());

    InventoryClickEvent event =
        new InventoryClickEvent(
            view, SlotType.CONTAINER, 0, ClickType.NUMBER_KEY, InventoryAction.HOTBAR_SWAP, 0);
    listener.onInventoryClick(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void theTagItemCannotBeMovedIntoAChestWithTheOffhandKey() {
    TagItemProtectionListener listener = alexIsIt(true);
    alex.getInventory().setItemInOffHand(tagItem());
    alex.getInventory().setItem(0, null);
    InventoryView view = alex.openInventory(chest());

    InventoryClickEvent event = click(view, 0, ClickType.SWAP_OFFHAND, InventoryAction.HOTBAR_SWAP);
    listener.onInventoryClick(event);

    assertTrue(event.isCancelled());
  }

  @ParameterizedTest
  @EnumSource(
      value = InventoryType.class,
      names = {
        "ANVIL",
        "GRINDSTONE",
        "SMITHING",
        "WORKBENCH",
        "BARREL",
        "SHULKER_BOX",
        "ENDER_CHEST",
        "HOPPER",
        "DISPENSER",
        "DROPPER"
      })
  void theTagItemCannotBePlacedInOtherInventories(InventoryType type) {
    TagItemProtectionListener listener = alexIsIt(true);
    InventoryView view = alex.openInventory(server.createInventory(null, type));
    alex.setItemOnCursor(tagItem());

    InventoryClickEvent event = click(view, 0, ClickType.LEFT, InventoryAction.PLACE_ALL);
    listener.onInventoryClick(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void theTagItemCannotBePlacedInTheCraftingGrid() {
    TagItemProtectionListener listener = alexIsIt(true);
    InventoryView view = ownScreen();
    alex.setItemOnCursor(tagItem());

    InventoryClickEvent event = click(view, 1, ClickType.LEFT, InventoryAction.PLACE_ALL);
    listener.onInventoryClick(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void theTagItemCanBeMovedAroundTheOwnInventory() {
    TagItemProtectionListener listener = alexIsIt(true);
    InventoryView view = ownScreen();
    alex.setItemOnCursor(tagItem());

    InventoryClickEvent place = click(view, 15, ClickType.LEFT, InventoryAction.PLACE_ALL);
    listener.onInventoryClick(place);
    alex.setItemOnCursor(null);
    InventoryClickEvent shift =
        click(view, 36, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY);
    shift.setCurrentItem(tagItem());
    listener.onInventoryClick(shift);

    assertFalse(place.isCancelled());
    assertFalse(shift.isCancelled());
  }

  @Test
  void theTagItemCanBeMovedAroundTheOwnSlotsWhileAChestIsOpen() {
    TagItemProtectionListener listener = alexIsIt(true);
    InventoryView view = alex.openInventory(chest());
    alex.setItemOnCursor(tagItem());

    InventoryClickEvent event =
        click(view, CHEST_HOTBAR_0 + 3, ClickType.LEFT, InventoryAction.PLACE_ALL);
    listener.onInventoryClick(event);

    assertFalse(event.isCancelled());
  }

  @Test
  void theTagItemCannotBePutInABundle() {
    TagItemProtectionListener listener = alexIsIt(true);
    InventoryView view = ownScreen();
    alex.setItemOnCursor(tagItem());

    InventoryClickEvent event =
        click(view, 9, ClickType.RIGHT, InventoryAction.PLACE_ALL_INTO_BUNDLE);
    event.setCurrentItem(new ItemStack(Material.BUNDLE));
    listener.onInventoryClick(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void aBundleCannotPickUpTheTagItem() {
    TagItemProtectionListener listener = alexIsIt(true);
    InventoryView view = ownScreen();
    alex.setItemOnCursor(new ItemStack(Material.BUNDLE));

    InventoryClickEvent event =
        click(view, 36, ClickType.RIGHT, InventoryAction.PICKUP_ALL_INTO_BUNDLE);
    event.setCurrentItem(tagItem());
    listener.onInventoryClick(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void otherItemsCanBePutInChestsAndBundles() {
    TagItemProtectionListener listener = alexIsIt(true);
    InventoryView view = alex.openInventory(chest());
    alex.setItemOnCursor(new ItemStack(Material.NAME_TAG));

    InventoryClickEvent chestSlot = click(view, 0, ClickType.LEFT, InventoryAction.PLACE_ALL);
    listener.onInventoryClick(chestSlot);
    InventoryClickEvent bundle =
        click(view, CHEST_HOTBAR_0 + 1, ClickType.RIGHT, InventoryAction.PLACE_ALL_INTO_BUNDLE);
    bundle.setCurrentItem(new ItemStack(Material.BUNDLE));
    listener.onInventoryClick(bundle);

    assertFalse(chestSlot.isCancelled());
    assertFalse(bundle.isCancelled());
  }

  @Test
  void theTagItemCanBePlacedInAChestWhenProtectionIsOff() {
    TagItemProtectionListener listener = alexIsIt(false);
    InventoryView view = alex.openInventory(chest());
    alex.setItemOnCursor(tagItem());

    InventoryClickEvent event = click(view, 0, ClickType.LEFT, InventoryAction.PLACE_ALL);
    listener.onInventoryClick(event);

    assertFalse(event.isCancelled());
  }

  // Dragging

  @Test
  void theTagItemCannotBeDraggedIntoAChest() {
    TagItemProtectionListener listener = alexIsIt(true);
    InventoryView view = alex.openInventory(chest());
    ItemStack tag = tagItem();

    InventoryDragEvent event = new InventoryDragEvent(view, null, tag, false, Map.of(3, tag));
    listener.onInventoryDrag(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void theTagItemCanBeDraggedWithinTheOwnSlots() {
    TagItemProtectionListener listener = alexIsIt(true);
    InventoryView view = alex.openInventory(chest());
    ItemStack tag = tagItem();

    InventoryDragEvent event =
        new InventoryDragEvent(view, null, tag, false, Map.of(CHEST_HOTBAR_0 + 2, tag));
    listener.onInventoryDrag(event);

    assertFalse(event.isCancelled());
  }

  // Crafting

  @Test
  void nothingCanBeCraftedWithTheTagItem() {
    TagItemProtectionListener listener = alexIsIt(true);
    CraftingInventory grid = mock(CraftingInventory.class);
    when(grid.getMatrix()).thenReturn(new ItemStack[] {new ItemStack(Material.PAPER), tagItem()});
    PrepareItemCraftEvent event = mock(PrepareItemCraftEvent.class);
    when(event.getInventory()).thenReturn(grid);

    listener.onPrepareItemCraft(event);

    verify(grid).setResult(null);
  }

  @Test
  void otherItemsCanBeCrafted() {
    TagItemProtectionListener listener = alexIsIt(true);
    CraftingInventory grid = mock(CraftingInventory.class);
    when(grid.getMatrix()).thenReturn(new ItemStack[] {new ItemStack(Material.PAPER), null});
    PrepareItemCraftEvent event = mock(PrepareItemCraftEvent.class);
    when(event.getInventory()).thenReturn(grid);

    listener.onPrepareItemCraft(event);

    verify(grid, never()).setResult(null);
  }

  // Blocks that hold any item

  @Test
  void theTagItemCannotGoInADecoratedPotOrOnAShelf() {
    TagItemProtectionListener listener = alexIsIt(true);

    PlayerInteractEvent pot = useOn(Material.DECORATED_POT, tagItem());
    listener.onPlayerInteract(pot);
    PlayerInteractEvent shelf = useOn(Material.OAK_SHELF, tagItem());
    listener.onPlayerInteract(shelf);

    assertEquals(Event.Result.DENY, pot.useInteractedBlock());
    assertEquals(Event.Result.DENY, shelf.useInteractedBlock());
  }

  @Test
  void otherBlocksCanBeUsedWhileHoldingTheTagItem() {
    TagItemProtectionListener listener = alexIsIt(true);
    PlayerInteractEvent event = useOn(Material.CHEST, tagItem());

    listener.onPlayerInteract(event);

    assertEquals(Event.Result.ALLOW, event.useInteractedBlock());
  }

  // Death

  @Test
  void theTagItemIsKeptOnDeath() {
    TagItemProtectionListener listener = alexIsIt(true);
    ItemStack tag = tagItem();
    ItemStack dirt = new ItemStack(Material.DIRT);
    PlayerDeathEvent event = death(tag, dirt);

    listener.onPlayerDeath(event);

    assertEquals(List.of(dirt), event.getDrops());
    assertEquals(List.of(tag), event.getItemsToKeep());
  }

  @Test
  void theTagItemDropsOnDeathWhenProtectionIsOff() {
    TagItemProtectionListener listener = alexIsIt(false);
    ItemStack tag = tagItem();
    PlayerDeathEvent event = death(tag);

    listener.onPlayerDeath(event);

    assertEquals(List.of(tag), event.getDrops());
    assertTrue(event.getItemsToKeep().isEmpty());
  }

  // On the ground

  @Test
  void aTagItemOnTheGroundCannotBeDestroyedOrDespawn() {
    TagItemProtectionListener listener = alexIsIt(true);
    Item dropped = itemEntity(tagItem());

    listener.onItemSpawn(new ItemSpawnEvent(dropped));

    verify(dropped).setInvulnerable(true);
    verify(dropped).setUnlimitedLifetime(true);
  }

  @Test
  void otherItemsOnTheGroundAreLeftAlone() {
    TagItemProtectionListener listener = alexIsIt(true);
    Item dropped = itemEntity(new ItemStack(Material.NAME_TAG));

    listener.onItemSpawn(new ItemSpawnEvent(dropped));

    verify(dropped, never()).setInvulnerable(true);
    verify(dropped, never()).setUnlimitedLifetime(true);
  }

  @Test
  void hoppersCannotPickUpTheTagItem() {
    TagItemProtectionListener listener = alexIsIt(true);
    InventoryPickupItemEvent event =
        new InventoryPickupItemEvent(mock(Inventory.class), itemEntity(tagItem()));

    listener.onInventoryPickupItem(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void mobsCannotPickUpTheTagItemButPlayersCan() {
    TagItemProtectionListener listener = alexIsIt(true);
    EntityPickupItemEvent byAllay =
        new EntityPickupItemEvent(mock(Allay.class), itemEntity(tagItem()), 0);
    EntityPickupItemEvent byAlex = new EntityPickupItemEvent(alex, itemEntity(tagItem()), 0);

    listener.onEntityPickupItem(byAllay);
    listener.onEntityPickupItem(byAlex);

    assertTrue(byAllay.isCancelled());
    assertFalse(byAlex.isCancelled());
  }

  @Test
  void handlersOfCancellableEventsRunFirst() {
    for (Method method : TagItemProtectionListener.class.getDeclaredMethods()) {
      EventHandler handler = method.getAnnotation(EventHandler.class);
      if (handler == null) continue;
      EventPriority expected =
          Cancellable.class.isAssignableFrom(method.getParameterTypes()[0])
              ? EventPriority.LOWEST
              : EventPriority.HIGHEST;
      assertEquals(expected, handler.priority(), method.getName());
    }
  }

  private PlayerInteractEntityEvent interact(Entity entity, EquipmentSlot hand) {
    return new PlayerInteractEntityEvent(alex, entity, hand);
  }

  private PlayerDropItemEvent drop(ItemStack stack) {
    return new PlayerDropItemEvent(alex, itemEntity(stack));
  }

  private static Item itemEntity(ItemStack stack) {
    Item entity = mock(Item.class);
    when(entity.getItemStack()).thenReturn(stack);
    return entity;
  }

  /**
   * The player's own inventory screen, with the crafting grid and its result on top (raw slots 0 to
   * 4). MockBukkit's version of it has no top inventory.
   */
  private InventoryView ownScreen() {
    Inventory grid = mock(Inventory.class);
    when(grid.getType()).thenReturn(InventoryType.CRAFTING);
    when(grid.getSize()).thenReturn(5);
    Map<Integer, ItemStack> slots = new HashMap<>();
    InventoryView view = mock(InventoryView.class);
    when(view.getTopInventory()).thenReturn(grid);
    when(view.getBottomInventory()).thenReturn(alex.getInventory());
    when(view.getPlayer()).thenReturn(alex);
    when(view.getCursor()).thenAnswer(invocation -> alex.getItemOnCursor());
    when(view.getItem(anyInt()))
        .thenAnswer(invocation -> slots.get(invocation.<Integer>getArgument(0)));
    doAnswer(invocation -> slots.put(invocation.getArgument(0), invocation.getArgument(1)))
        .when(view)
        .setItem(anyInt(), any());
    return view;
  }

  private Inventory chest() {
    return server.createInventory(null, InventoryType.CHEST);
  }

  private void fillStorage() {
    for (int slot = 0; slot < 36; slot++) {
      alex.getInventory().setItem(slot, new ItemStack(Material.DIRT, 64));
    }
  }

  private static InventoryClickEvent click(
      InventoryView view, int rawSlot, ClickType click, InventoryAction action) {
    SlotType type =
        rawSlot < view.getTopInventory().getSize() ? SlotType.CONTAINER : SlotType.QUICKBAR;
    return new InventoryClickEvent(view, type, rawSlot, click, action);
  }

  private PlayerInteractEvent useOn(Material type, ItemStack held) {
    Block block = mock(Block.class);
    when(block.getType()).thenReturn(type);
    return new PlayerInteractEvent(
        alex, Action.RIGHT_CLICK_BLOCK, held, block, BlockFace.UP, EquipmentSlot.HAND);
  }

  private PlayerDeathEvent death(ItemStack... drops) {
    return new PlayerDeathEvent(
        alex,
        mock(DamageSource.class),
        new ArrayList<>(List.of(drops)),
        0,
        Component.empty(),
        false);
  }
}
