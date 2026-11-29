package com.nearvanilla.iceCream.modules.growthFreeze.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nearvanilla.iceCream.modules.growthFreeze.FreezableBlocksTest;
import com.nearvanilla.iceCream.modules.growthFreeze.FrozenBlockStore;
import com.nearvanilla.iceCream.utils.ActionBarUtils;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.type.PitcherCrop;
import org.bukkit.entity.Bee;
import org.bukkit.entity.Fox;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockFertilizeEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.StructureGrowEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class GrowthFreezeListenerTest {
  private final FrozenBlockStore store = new FrozenBlockStore("icecream");
  private final GrowthFreezeListener listener =
      new GrowthFreezeListener(
          store, Component.text("frozen"), Component.text("resumed"), Component.text("blocked"));
  private ServerMock server;
  private WorldMock world;
  private PlayerMock player;
  private long now;

  @BeforeEach
  void setUp() {
    server = MockBukkit.mock();
    world = new WorldMock(Material.DIRT, -64, 320, 4);
    server.addWorld(world);
    player = server.addPlayer();
    player.setGameMode(GameMode.SURVIVAL);
    now = 0;
    ActionBarUtils.useClock(() -> now);
  }

  @AfterEach
  void tearDown() {
    ActionBarUtils.resetClock();
    MockBukkit.unmock();
  }

  private Block place(int x, int y, int z, Material type) {
    Block block = world.getBlockAt(x, y, z);
    block.setType(type);
    return block;
  }

  private ItemStack holdDandelions(int amount) {
    ItemStack dandelions = ItemStack.of(Material.GOLDEN_DANDELION, amount);
    player.getInventory().setItemInMainHand(dandelions);
    return player.getInventory().getItemInMainHand();
  }

  private ItemStack holdBoneMeal(int amount) {
    player.getInventory().setItemInMainHand(ItemStack.of(Material.BONE_MEAL, amount));
    return player.getInventory().getItemInMainHand();
  }

  private Block withAge(Block block, int age) {
    Ageable data = (Ageable) block.getBlockData();
    data.setAge(age);
    block.setBlockData(data);
    return block;
  }

  private BlockDispenseEvent dispense(Block from, BlockFace facing, Material item) {
    Directional data = (Directional) from.getBlockData();
    data.setFacing(facing);
    from.setBlockData(data);
    BlockDispenseEvent event = new BlockDispenseEvent(from, ItemStack.of(item), new Vector());
    listener.onBlockDispense(event);
    return event;
  }

  private PlayerInteractEvent click(Block block, ItemStack item, EquipmentSlot hand) {
    PlayerInteractEvent event =
        new PlayerInteractEvent(player, Action.RIGHT_CLICK_BLOCK, item, block, BlockFace.UP, hand);
    listener.onPlayerInteract(event);
    return event;
  }

  private PlayerInteractEvent click(Block block) {
    return click(block, player.getInventory().getItemInMainHand(), EquipmentSlot.HAND);
  }

  private BlockGrowEvent grow(Block block, Material into) {
    BlockState state = block.getState();
    state.setType(into);
    BlockGrowEvent event = new BlockGrowEvent(block, state);
    listener.onBlockGrow(event);
    return event;
  }

  @Test
  void clickingACropWithAGoldenDandelionFreezesItAndUsesOne() {
    Block wheat = place(0, 10, 0, Material.WHEAT);
    ItemStack dandelions = holdDandelions(3);

    PlayerInteractEvent event = click(wheat);

    assertTrue(store.isFrozen(wheat));
    assertEquals(2, dandelions.getAmount());
    assertEquals(Event.Result.DENY, event.useItemInHand());
    assertEquals(Event.Result.DENY, event.useInteractedBlock());
    assertEquals(Component.text("frozen"), player.nextActionBar());
  }

  @Test
  void clickingAFrozenCropAgainUnfreezesItAndUsesAnother() {
    Block wheat = place(0, 10, 0, Material.WHEAT);
    ItemStack dandelions = holdDandelions(3);

    click(wheat);
    click(wheat);

    assertFalse(store.isFrozen(wheat));
    assertEquals(1, dandelions.getAmount());
    player.nextActionBar();
    assertEquals(Component.text("resumed"), player.nextActionBar());
  }

  @Test
  void creativeModeKeepsTheDandelion() {
    Block wheat = place(0, 10, 0, Material.WHEAT);
    ItemStack dandelions = holdDandelions(3);
    player.setGameMode(GameMode.CREATIVE);

    click(wheat);

    assertTrue(store.isFrozen(wheat));
    assertEquals(3, dandelions.getAmount());
  }

  @Test
  void toggleMessagesHoldTheActionBarLikeOtherModules() {
    Block wheat = place(0, 10, 0, Material.WHEAT);
    holdDandelions(2);

    click(wheat);
    assertTrue(ActionBarUtils.sentWithin(player, 3000));

    ActionBarUtils.release(player);
    click(wheat);
    assertTrue(ActionBarUtils.sentWithin(player, 3000));
  }

  @Test
  void offHandIsIgnoredWhenTheMainHandAlsoHoldsADandelion() {
    Block wheat = place(0, 10, 0, Material.WHEAT);
    holdDandelions(1);
    ItemStack offHand = ItemStack.of(Material.GOLDEN_DANDELION);
    player.getInventory().setItemInOffHand(offHand);

    click(wheat, player.getInventory().getItemInOffHand(), EquipmentSlot.OFF_HAND);

    assertFalse(store.isFrozen(wheat));
  }

  @Test
  void otherItemsAndOtherBlocksAreIgnored() {
    Block wheat = place(0, 10, 0, Material.WHEAT);
    Block stone = place(1, 10, 0, Material.STONE);
    player.getInventory().setItemInMainHand(ItemStack.of(Material.DANDELION));
    click(wheat);
    assertFalse(store.isFrozen(wheat));

    holdDandelions(1);
    PlayerInteractEvent event = click(stone);
    assertFalse(store.isFrozen(stone));
    assertEquals(Event.Result.DEFAULT, event.useItemInHand());
  }

  @Test
  void frozenCropDoesNotGrowButOthersDo() {
    Block frozen = place(0, 10, 0, Material.WHEAT);
    Block free = place(1, 10, 0, Material.WHEAT);
    store.setFrozen(frozen, true);

    assertTrue(grow(frozen, Material.WHEAT).isCancelled());
    assertFalse(grow(free, Material.WHEAT).isCancelled());
  }

  @Test
  void clickingThePitcherCropTopHalfFreezesTheWholePlant() {
    Block bottom = place(0, 10, 0, Material.PITCHER_CROP);
    Block top = FreezableBlocksTest.pitcherTop(bottom);
    holdDandelions(1);

    click(top);

    assertTrue(store.isFrozen(bottom));
    assertTrue(grow(bottom, Material.PITCHER_CROP).isCancelled());
    BlockGrowEvent topGrowth = new BlockGrowEvent(top, bottom.getState());
    listener.onBlockGrow(topGrowth);
    assertTrue(topGrowth.isCancelled());
  }

  @Test
  void frozenStemDoesNotGrowFruit() {
    Block stem = place(0, 10, 0, Material.MELON_STEM);
    Block fruitSpot = place(1, 10, 0, Material.AIR);
    store.setFrozen(stem, true);

    assertTrue(grow(fruitSpot, Material.MELON).isCancelled());
  }

  @Test
  void fruitStillGrowsBesideAFrozenStemOfTheOtherKind() {
    Block stem = place(0, 10, 0, Material.PUMPKIN_STEM);
    Block fruitSpot = place(1, 10, 0, Material.AIR);
    store.setFrozen(stem, true);

    assertFalse(grow(fruitSpot, Material.MELON).isCancelled());
  }

  @Test
  void clickingAnyPartOfABambooStalkStopsItGrowingTaller() {
    Block base = place(0, 10, 0, Material.BAMBOO);
    Block middle = place(0, 11, 0, Material.BAMBOO);
    Block top = place(0, 12, 0, Material.BAMBOO);
    Block above = place(0, 13, 0, Material.AIR);
    holdDandelions(1);

    click(middle);

    assertTrue(store.isFrozen(base));
    BlockState newState = above.getState();
    newState.setType(Material.BAMBOO);
    BlockSpreadEvent event = new BlockSpreadEvent(above, top, newState);
    listener.onBlockSpread(event);
    assertTrue(event.isCancelled());
  }

  @Test
  void frozenSaplingDoesNotBecomeATree() {
    Block sapling = place(0, 10, 0, Material.OAK_SAPLING);
    store.setFrozen(sapling, true);
    BlockState log = sapling.getState();
    log.setType(Material.OAK_LOG);

    StructureGrowEvent event =
        new StructureGrowEvent(sapling.getLocation(), TreeType.TREE, false, null, List.of(log));
    listener.onStructureGrow(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void anyFrozenSaplingInATwoByTwoStopsTheTree() {
    Block corner = place(0, 10, 0, Material.SPRUCE_SAPLING);
    Block frozen = place(1, 10, 1, Material.SPRUCE_SAPLING);
    store.setFrozen(frozen, true);
    BlockState first = corner.getState();
    first.setType(Material.SPRUCE_LOG);
    BlockState second = frozen.getState();
    second.setType(Material.SPRUCE_LOG);

    StructureGrowEvent event =
        new StructureGrowEvent(
            corner.getLocation(), TreeType.MEGA_REDWOOD, false, null, List.of(first, second));
    listener.onStructureGrow(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void boneMealDoesNothingOnAFrozenBlock() {
    Block wheat = place(0, 10, 0, Material.WHEAT);
    store.setFrozen(wheat, true);

    BlockFertilizeEvent event = new BlockFertilizeEvent(wheat, player, List.of());
    listener.onBlockFertilize(event);

    assertTrue(event.isCancelled());
  }

  @Test
  void boneMealOnAFrozenCropIsRefusedBeforeItIsUsed() {
    Block wheat = place(0, 10, 0, Material.WHEAT);
    store.setFrozen(wheat, true);
    ItemStack boneMeal = holdBoneMeal(5);

    PlayerInteractEvent event = click(wheat);

    assertEquals(Event.Result.DENY, event.useItemInHand());
    assertEquals(Event.Result.DENY, event.useInteractedBlock());
    assertEquals(5, boneMeal.getAmount());
    assertEquals(Component.text("blocked"), player.nextActionBar());
    assertTrue(ActionBarUtils.sentWithin(player, 3000));
  }

  @Test
  void boneMealOnAFrozenSaplingIsRefused() {
    Block sapling = place(0, 10, 0, Material.OAK_SAPLING);
    store.setFrozen(sapling, true);
    holdBoneMeal(1);

    assertEquals(Event.Result.DENY, click(sapling).useItemInHand());
  }

  @Test
  void boneMealOnAnySaplingOfATwoByTwoWithAFrozenSaplingIsRefused() {
    Block frozen = place(0, 10, 0, Material.DARK_OAK_SAPLING);
    place(1, 10, 0, Material.DARK_OAK_SAPLING);
    place(0, 10, 1, Material.DARK_OAK_SAPLING);
    Block other = place(1, 10, 1, Material.DARK_OAK_SAPLING);
    store.setFrozen(frozen, true);
    ItemStack boneMeal = holdBoneMeal(1);

    PlayerInteractEvent event = click(other);

    assertEquals(Event.Result.DENY, event.useItemInHand());
    assertEquals(1, boneMeal.getAmount());
    assertEquals(Component.text("blocked"), player.nextActionBar());
  }

  @Test
  void boneMealOnASaplingBesideAFrozenOneButNotInASquareStillWorks() {
    Block frozen = place(0, 10, 0, Material.SPRUCE_SAPLING);
    Block other = place(1, 10, 0, Material.SPRUCE_SAPLING);
    store.setFrozen(frozen, true);
    holdBoneMeal(1);

    assertEquals(Event.Result.DEFAULT, click(other).useItemInHand());
  }

  @Test
  void dispenserKeepsItsBoneMealWhenAimedAtATwoByTwoWithAFrozenSapling() {
    Block dispenser = place(2, 10, 1, Material.DISPENSER);
    Block frozen = place(0, 10, 0, Material.JUNGLE_SAPLING);
    place(1, 10, 0, Material.JUNGLE_SAPLING);
    place(0, 10, 1, Material.JUNGLE_SAPLING);
    place(1, 10, 1, Material.JUNGLE_SAPLING);
    store.setFrozen(frozen, true);

    assertTrue(dispense(dispenser, BlockFace.WEST, Material.BONE_MEAL).isCancelled());
  }

  @Test
  void boneMealOnEitherHalfOfAFrozenPitcherCropIsRefused() {
    Block bottom = place(0, 10, 0, Material.PITCHER_CROP);
    Block top = FreezableBlocksTest.pitcherTop(bottom);
    store.setFrozen(bottom, true);
    holdBoneMeal(2);

    assertEquals(Event.Result.DENY, click(top).useItemInHand());
    assertEquals(Event.Result.DENY, click(bottom).useItemInHand());
  }

  @Test
  void boneMealOnAnyBlockOfAFrozenBambooStalkIsRefused() {
    Block base = place(0, 10, 0, Material.BAMBOO);
    Block middle = place(0, 11, 0, Material.BAMBOO);
    Block top = place(0, 12, 0, Material.BAMBOO);
    store.setFrozen(base, true);
    holdBoneMeal(3);

    assertEquals(Event.Result.DENY, click(base).useItemInHand());
    assertEquals(Event.Result.DENY, click(middle).useItemInHand());
    assertEquals(Event.Result.DENY, click(top).useItemInHand());
  }

  @Test
  void boneMealFromTheOffHandIsRefusedToo() {
    Block wheat = place(0, 10, 0, Material.WHEAT);
    store.setFrozen(wheat, true);
    player.getInventory().setItemInOffHand(ItemStack.of(Material.BONE_MEAL));

    PlayerInteractEvent event =
        click(wheat, player.getInventory().getItemInOffHand(), EquipmentSlot.OFF_HAND);

    assertEquals(Event.Result.DENY, event.useItemInHand());
  }

  @Test
  void boneMealStillWorksOnPlantsThatAreNotFrozen() {
    Block wheat = place(0, 10, 0, Material.WHEAT);
    holdBoneMeal(1);

    PlayerInteractEvent event = click(wheat);

    assertEquals(Event.Result.DEFAULT, event.useItemInHand());
    assertEquals(Event.Result.ALLOW, event.useInteractedBlock());
    assertNull(player.nextActionBar());
  }

  @Test
  void boneMealIsLeftAloneOnFrozenPlantsItCouldNotGrow() {
    Block ripeWheat = withAge(place(0, 10, 0, Material.WHEAT), 7);
    Block netherWart = place(1, 10, 0, Material.NETHER_WART);
    store.setFrozen(ripeWheat, true);
    store.setFrozen(netherWart, true);
    holdBoneMeal(2);

    assertEquals(Event.Result.DEFAULT, click(ripeWheat).useItemInHand());
    assertEquals(Event.Result.DEFAULT, click(netherWart).useItemInHand());
    assertNull(player.nextActionBar());
  }

  @Test
  void dispenserKeepsItsBoneMealWhenAimedAtAFrozenPlant() {
    Block dispenser = place(0, 10, 0, Material.DISPENSER);
    Block wheat = place(1, 10, 0, Material.WHEAT);
    store.setFrozen(wheat, true);

    assertTrue(dispense(dispenser, BlockFace.EAST, Material.BONE_MEAL).isCancelled());
  }

  @Test
  void dispenserKeepsItsBoneMealWhenAimedAtAnyBlockOfAFrozenBambooStalk() {
    Block dispenser = place(1, 11, 0, Material.DISPENSER);
    Block base = place(0, 10, 0, Material.BAMBOO);
    place(0, 11, 0, Material.BAMBOO);
    store.setFrozen(base, true);

    assertTrue(dispense(dispenser, BlockFace.WEST, Material.BONE_MEAL).isCancelled());
  }

  @Test
  void dispenserStillBoneMealsPlantsThatAreNotFrozen() {
    Block dispenser = place(0, 10, 0, Material.DISPENSER);
    place(1, 10, 0, Material.WHEAT);

    assertFalse(dispense(dispenser, BlockFace.EAST, Material.BONE_MEAL).isCancelled());
  }

  @Test
  void droppersAndOtherDispensedItemsAreLeftAlone() {
    Block dropper = place(0, 10, 0, Material.DROPPER);
    Block dispenser = place(2, 10, 0, Material.DISPENSER);
    Block wheat = place(1, 10, 0, Material.WHEAT);
    store.setFrozen(wheat, true);

    assertFalse(dispense(dropper, BlockFace.EAST, Material.BONE_MEAL).isCancelled());
    assertFalse(dispense(dispenser, BlockFace.WEST, Material.WHEAT_SEEDS).isCancelled());
  }

  @Test
  void frozenEggsDoNotHatch() {
    Block frogspawn = place(0, 10, 0, Material.FROGSPAWN);
    Block snifferEgg = place(1, 10, 0, Material.SNIFFER_EGG);
    store.setFrozen(frogspawn, true);
    store.setFrozen(snifferEgg, true);

    BlockFadeEvent frogspawnHatch =
        new BlockFadeEvent(frogspawn, place(0, 20, 0, Material.AIR).getState());
    BlockFadeEvent snifferHatch =
        new BlockFadeEvent(snifferEgg, place(1, 20, 0, Material.AIR).getState());
    listener.onBlockFade(frogspawnHatch);
    listener.onBlockFade(snifferHatch);

    assertTrue(frogspawnHatch.isCancelled());
    assertTrue(snifferHatch.isCancelled());
    assertTrue(grow(snifferEgg, Material.SNIFFER_EGG).isCancelled());
  }

  @Test
  void unfreezingFrogspawnLeavesItInPlace() {
    Block frogspawn = place(0, 10, 0, Material.FROGSPAWN);
    holdDandelions(2);

    click(frogspawn);
    click(frogspawn);

    assertFalse(store.isFrozen(frogspawn));
    assertEquals(Material.FROGSPAWN, frogspawn.getType());
  }

  @Test
  void hatchingClearsTheMarker() {
    Block frogspawn = place(0, 10, 0, Material.FROGSPAWN);
    store.setFrozen(frogspawn, true);

    listener.onBlockFaded(new BlockFadeEvent(frogspawn, place(0, 20, 0, Material.AIR).getState()));

    assertFalse(store.isFrozen(frogspawn));
  }

  @Test
  void breakingAFrozenBlockClearsItsMarker() {
    Block wheat = place(0, 10, 0, Material.WHEAT);
    store.setFrozen(wheat, true);

    listener.onBlockBreak(new BlockBreakEvent(wheat, player));

    assertFalse(store.isFrozen(wheat));
  }

  @Test
  void breakingTheTopOfAFrozenBambooStalkKeepsTheRestFrozen() {
    Block base = place(0, 10, 0, Material.BAMBOO);
    Block top = place(0, 11, 0, Material.BAMBOO);
    store.setFrozen(base, true);

    listener.onBlockBreak(new BlockBreakEvent(top, player));

    assertTrue(store.isFrozen(base));
  }

  @Test
  void plantingWhereAFrozenCropUsedToBeStartsUnfrozen() {
    Block spot = place(0, 10, 0, Material.WHEAT);
    store.setFrozen(spot, true);
    spot.setType(Material.CARROTS);
    BlockState replaced = place(0, 20, 0, Material.AIR).getState();
    Block against = world.getBlockAt(0, 9, 0);

    listener.onBlockPlace(
        new BlockPlaceEvent(
            spot,
            replaced,
            against,
            ItemStack.of(Material.CARROT),
            player,
            true,
            EquipmentSlot.HAND));

    assertFalse(store.isFrozen(spot));
  }

  @Test
  void stackingBambooOnAFrozenStalkKeepsItFrozen() {
    Block base = place(0, 10, 0, Material.BAMBOO);
    Block placed = place(0, 11, 0, Material.BAMBOO);
    store.setFrozen(base, true);

    listener.onBlockPlace(
        new BlockPlaceEvent(
            placed,
            place(0, 20, 0, Material.AIR).getState(),
            base,
            ItemStack.of(Material.BAMBOO),
            player,
            true,
            EquipmentSlot.HAND));

    assertTrue(store.isFrozen(base));
  }

  private Bee bee() {
    return world.spawn(new Location(world, 0.5, 12, 0.5), Bee.class);
  }

  private EntityChangeBlockEvent beeGrows(Block block, BlockData into) {
    EntityChangeBlockEvent event = new EntityChangeBlockEvent(bee(), block, into);
    listener.onEntityGrowBlock(event);
    return event;
  }

  private BlockData aged(Material type, int age) {
    Ageable data = (Ageable) type.createBlockData();
    data.setAge(age);
    return data;
  }

  @Test
  void beeCannotGrowAFrozenCrop() {
    for (Material type :
        new Material[] {
          Material.WHEAT,
          Material.CARROTS,
          Material.POTATOES,
          Material.BEETROOTS,
          Material.TORCHFLOWER_CROP,
          Material.MELON_STEM,
          Material.PUMPKIN_STEM,
          Material.SWEET_BERRY_BUSH
        }) {
      Block crop = place(0, 10, 0, type);
      store.setFrozen(crop, true);

      EntityChangeBlockEvent event = beeGrows(crop, aged(type, 1));

      assertTrue(event.isCancelled(), type + " should not grow");
      assertTrue(store.isFrozen(crop), type + " should stay frozen");
      store.setFrozen(crop, false);
    }
  }

  @Test
  void beeCannotTurnAFrozenTorchflowerCropIntoATorchflower() {
    Block crop = withAge(place(0, 10, 0, Material.TORCHFLOWER_CROP), 1);
    store.setFrozen(crop, true);

    assertTrue(beeGrows(crop, Material.TORCHFLOWER.createBlockData()).isCancelled());
  }

  @Test
  void beeCannotGrowEitherHalfOfAFrozenPitcherCrop() {
    Block bottom = place(0, 10, 0, Material.PITCHER_CROP);
    Block top = FreezableBlocksTest.pitcherTop(bottom);
    store.setFrozen(bottom, true);
    PitcherCrop grown = mock(PitcherCrop.class);
    when(grown.getMaterial()).thenReturn(Material.PITCHER_CROP);
    when(grown.getAge()).thenReturn(3);
    // The event hands out a clone of the new data.
    when(grown.clone()).thenReturn(grown);

    assertTrue(beeGrows(top, grown).isCancelled());
  }

  @Test
  void beeStillGrowsCropsThatAreNotFrozen() {
    Block wheat = place(0, 10, 0, Material.WHEAT);

    assertFalse(beeGrows(wheat, aged(Material.WHEAT, 1)).isCancelled());
  }

  @Test
  void aMobEatingBerriesFromAFrozenBushIsNotStopped() {
    Block bush = withAge(place(0, 10, 0, Material.SWEET_BERRY_BUSH), 3);
    store.setFrozen(bush, true);
    EntityChangeBlockEvent event =
        new EntityChangeBlockEvent(
            world.spawn(new Location(world, 0.5, 11, 0.5), Fox.class),
            bush,
            aged(Material.SWEET_BERRY_BUSH, 1));

    listener.onEntityGrowBlock(event);

    assertFalse(event.isCancelled());
  }

  @Test
  void aMobReplacingAFrozenCropIsNotStopped() {
    Block wheat = place(0, 10, 0, Material.WHEAT);
    store.setFrozen(wheat, true);
    EntityChangeBlockEvent event =
        new EntityChangeBlockEvent(player, wheat, Material.AIR.createBlockData());

    listener.onEntityGrowBlock(event);
    listener.onEntityChangeBlock(event);

    assertFalse(event.isCancelled());
    assertFalse(store.isFrozen(wheat));
  }

  @Test
  void aMobEatingBerriesKeepsTheBushFrozen() {
    Block bush = place(0, 10, 0, Material.SWEET_BERRY_BUSH);
    store.setFrozen(bush, true);

    listener.onEntityChangeBlock(
        new EntityChangeBlockEvent(player, bush, Material.SWEET_BERRY_BUSH.createBlockData()));

    assertTrue(store.isFrozen(bush));
  }

  @Test
  void aMobPlantingWhereAFrozenCropUsedToBeStartsUnfrozen() {
    Block spot = place(0, 10, 0, Material.AIR);
    store.setFrozen(spot, true);

    listener.onEntityChangeBlock(
        new EntityChangeBlockEvent(player, spot, Material.WHEAT.createBlockData()));

    assertFalse(store.isFrozen(spot));
  }
}
