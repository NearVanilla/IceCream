package com.nearvanilla.iceCream.modules.tag.events;

import com.nearvanilla.iceCream.modules.tag.TagGame;
import java.util.Iterator;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/*
 * Adapted from PaperTweaks by Machine_Maker (GPL-3.0).
 * Source: https://github.com/MC-Machinations/PaperTweaks
 * Original file: me.machinemaker.papertweaks.modules.hermitcraft.tag.PlayerListener
 * Adaptations: besides dropping it and using it on mobs, the tag item cannot be put into any other
 *   inventory, a bundle, an item frame, an armor stand, a pot or a shelf, is kept on death, and
 *   cannot be lost when it has to fall to the ground.
 */
/**
 * Keeps the tag item in the inventory of whoever holds it while {@code prevent-tag-destruction} is
 * on. Only the marked tag item is protected; other name tags, including ones renamed "Tag!", are
 * not.
 *
 * <p>The tag item cannot be dropped, moved into any inventory other than the player's own storage
 * (containers, workstations such as the anvil, grindstone and smithing table, the crafting grid,
 * mount and villager inventories) by clicking, shift-clicking, dragging or the hotbar and offhand
 * keys, put into a bundle, used on any entity (mobs, allays, item frames, armor stands), placed in
 * a decorated pot or on a shelf, or crafted with. A player who dies keeps it. When it has to fall,
 * because an inventory screen closed with it on the cursor and there is no room to put it back, it
 * can only be picked up by that player, and on the ground it does not despawn, cannot be destroyed
 * and cannot be picked up by mobs or hoppers.
 *
 * <p>Every handler of an event that can be cancelled runs first, at {@link EventPriority#LOWEST},
 * so other plugins see the event already cancelled. A plugin that acts on events it sees cancelled
 * can still change the tag item: ArmorStandEditor renames an armor stand with any name tag, using
 * it up, unless players are denied its {@code asedit.rename} permission.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-11-29
 */
public class TagItemProtectionListener implements Listener {
  private final TagGame game;

  /**
   * Creates the listener.
   *
   * @param game the tag game, which knows the tag item and whether it is protected
   */
  public TagItemProtectionListener(TagGame game) {
    this.game = game;
  }

  /**
   * Stops the tag item being used on any entity: naming mobs, giving it to an allay, or putting it
   * in an item frame or on an armor stand. Clicks on an exact spot of an entity, as on armor
   * stands, come through here too.
   *
   * @param event the interact event
   */
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
    if (isProtected(event.getPlayer().getInventory().getItem(event.getHand()))) {
      event.setCancelled(true);
    }
  }

  /**
   * Stops the tag item being dropped. When there is no room to put it back, which happens when an
   * inventory screen closes with the tag item on the cursor and the inventory full, cancelling the
   * drop would delete it, so it falls to the ground for only that player to pick up instead.
   *
   * @param event the drop event
   */
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onPlayerDropItem(PlayerDropItemEvent event) {
    Item drop = event.getItemDrop();
    if (!isProtected(drop.getItemStack())) return;
    Player player = event.getPlayer();
    if (hasRoom(player.getInventory())) {
      event.setCancelled(true);
      return;
    }
    drop.setOwner(player.getUniqueId());
    drop.setPickupDelay(0);
    keepOnTheGround(drop);
  }

  /**
   * Stops the tag item being moved into another inventory or a bundle by a click. Creative mode
   * clicks are left alone, as the client decides those.
   *
   * @param event the click event
   */
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onInventoryClick(InventoryClickEvent event) {
    if (event instanceof InventoryCreativeEvent) return;
    if (movesTheTagItemAway(event)) event.setCancelled(true);
  }

  /**
   * Stops the tag item being dragged into another inventory.
   *
   * @param event the drag event
   */
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onInventoryDrag(InventoryDragEvent event) {
    if (!isProtected(event.getOldCursor())) return;
    int topSize = event.getView().getTopInventory().getSize();
    if (event.getRawSlots().stream().anyMatch(slot -> slot < topSize)) {
      event.setCancelled(true);
    }
  }

  /**
   * Stops anything being crafted with the tag item, in case it reaches a crafting grid without a
   * click, such as through the recipe book. Runs last, so no other plugin sets a result after it.
   *
   * @param event the craft preview event
   */
  @EventHandler(priority = EventPriority.HIGHEST)
  public void onPrepareItemCraft(PrepareItemCraftEvent event) {
    CraftingInventory inventory = event.getInventory();
    for (ItemStack stack : inventory.getMatrix()) {
      if (isProtected(stack)) {
        inventory.setResult(null);
        return;
      }
    }
  }

  /**
   * Stops the tag item being placed in a decorated pot or on a shelf, which take any item.
   *
   * @param event the interact event
   */
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onPlayerInteract(PlayerInteractEvent event) {
    if (event.getAction() != Action.RIGHT_CLICK_BLOCK || !isProtected(event.getItem())) return;
    Block block = event.getClickedBlock();
    if (block != null && holdsAnyItem(block.getType())) {
      event.setUseInteractedBlock(Event.Result.DENY);
    }
  }

  /**
   * Keeps the tag item in the inventory of a player who dies, instead of dropping it, so plugins
   * that collect the drops do not get it.
   *
   * @param event the death event
   */
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onPlayerDeath(PlayerDeathEvent event) {
    if (event.getKeepInventory()) return;
    Iterator<ItemStack> drops = event.getDrops().iterator();
    while (drops.hasNext()) {
      ItemStack stack = drops.next();
      if (!isProtected(stack)) continue;
      drops.remove();
      event.getItemsToKeep().add(stack);
    }
  }

  /**
   * Keeps a tag item that falls to the ground, such as one given to a player with a full inventory,
   * from despawning or being destroyed.
   *
   * @param event the spawn event
   */
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onItemSpawn(ItemSpawnEvent event) {
    if (isProtected(event.getEntity().getItemStack())) keepOnTheGround(event.getEntity());
  }

  /**
   * Stops hoppers and hopper minecarts picking up the tag item.
   *
   * @param event the pickup event
   */
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onInventoryPickupItem(InventoryPickupItemEvent event) {
    if (isProtected(event.getItem().getItemStack())) event.setCancelled(true);
  }

  /**
   * Stops mobs, such as allays, foxes and piglins, picking up the tag item. Players can, as long as
   * the item is theirs.
   *
   * @param event the pickup event
   */
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onEntityPickupItem(EntityPickupItemEvent event) {
    if (event.getEntity() instanceof Player) return;
    if (isProtected(event.getItem().getItemStack())) event.setCancelled(true);
  }

  private boolean isProtected(ItemStack stack) {
    return game.config().preventTagDestruction() && game.isTagItem(stack);
  }

  /**
   * Whether a click would move the tag item out of the player's own storage: into a slot of the
   * other inventory or of the crafting grid, by shift-click into the other inventory, or into or
   * out of a bundle.
   */
  private boolean movesTheTagItemAway(InventoryClickEvent event) {
    ItemStack cursor = event.getCursor();
    ItemStack current = event.getCurrentItem();
    if (isProtected(cursor) && isBundle(current) || isProtected(current) && isBundle(cursor)) {
      return true;
    }
    Inventory top = event.getView().getTopInventory();
    int rawSlot = event.getRawSlot();
    if (rawSlot >= 0 && rawSlot < top.getSize()) {
      return isProtected(cursor) || isProtected(keyedItem(event));
    }
    // Shift-clicking in the player's own inventory screen only moves items within it.
    return event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY
        && top.getType() != InventoryType.CRAFTING
        && isProtected(current);
  }

  /** The item a number key or the offhand key would move into the clicked slot, if any. */
  private static ItemStack keyedItem(InventoryClickEvent event) {
    PlayerInventory inventory = event.getWhoClicked().getInventory();
    return switch (event.getClick()) {
      case NUMBER_KEY -> inventory.getItem(event.getHotbarButton());
      case SWAP_OFFHAND -> inventory.getItemInOffHand();
      default -> null;
    };
  }

  /** Whether a cancelled drop can be put back: the server tries the 36 storage slots. */
  private static boolean hasRoom(PlayerInventory inventory) {
    for (ItemStack stack : inventory.getStorageContents()) {
      if (stack == null || stack.getType().isAir()) return true;
    }
    return false;
  }

  private static boolean isBundle(ItemStack stack) {
    return stack != null && Tag.ITEMS_BUNDLES.isTagged(stack.getType());
  }

  private static boolean holdsAnyItem(Material type) {
    return type == Material.DECORATED_POT || Tag.WOODEN_SHELVES.isTagged(type);
  }

  private static void keepOnTheGround(Item item) {
    item.setInvulnerable(true);
    item.setUnlimitedLifetime(true);
  }
}
