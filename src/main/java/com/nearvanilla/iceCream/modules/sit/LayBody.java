package com.nearvanilla.iceCream.modules.sit;

import com.destroystokyo.paper.ClientOption;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * The figure shown in a lying player's place: a {@link Mannequin} with their skin, in the sleeping
 * pose, while the player themselves is made invisible.
 *
 * <p>The mannequin wears copies of the player's armor and held items so it looks like them. Those
 * copies must never reach a player, so the mannequin is invulnerable, never saved with the world,
 * and the module cancels damage to it, clicks on it and dispensers equipping it, and clears its
 * drops if it dies anyway. The player's own equipment is hidden from other players by sending them
 * empty slots, which changes nothing on the server.
 *
 * <p>The lying player would otherwise see their held items twice, once in their own first person
 * hand and once in the mannequin's hands. So their own client is shown empty hands: the game lets a
 * player be sent equipment for themselves, which their client writes into its selected hotbar slot
 * and off hand slot. Only their client changes, while the server keeps the real items and decides
 * every use, drop and inventory click with them, so nothing can be duplicated or lost. The one
 * exception is creative mode, where the server takes the client's word for what a slot holds, so
 * creative players are never shown empty hands. The real slots are sent again when the player gets
 * up.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 */
public final class LayBody {
  /** How far above the surface the body lies, so it rests on top of it rather than in it. */
  static final double BODY_OFFSET = 0.125;

  /** How far the body's head is from its feet, for a player model. */
  static final double BODY_LENGTH = 1.45;

  /** Stands for no hotbar slot having been emptied on the lying player's client. */
  private static final int NO_SLOT = -1;

  private static final EquipmentSlot[] SLOTS = {
    EquipmentSlot.HEAD,
    EquipmentSlot.CHEST,
    EquipmentSlot.LEGS,
    EquipmentSlot.FEET,
    EquipmentSlot.HAND,
    EquipmentSlot.OFF_HAND
  };

  /** Gives a mannequin a player's skin, skin layers and main hand. */
  public static final BiConsumer<Mannequin, Player> COPY_SKIN =
      (body, player) -> {
        body.setProfile(ResolvableProfile.resolvableProfile(player.getPlayerProfile()));
        body.setSkinParts(player.getClientOption(ClientOption.SKIN_PARTS));
        body.setMainHand(player.getMainHand());
      };

  private final Mannequin mannequin;
  private final Location place;
  private final boolean wasInvisible;

  /** The hotbar slot the lying player's client was last shown empty, or {@link #NO_SLOT}. */
  private int hiddenSlot = NO_SLOT;

  private LayBody(Mannequin mannequin, Location place, boolean wasInvisible) {
    this.mannequin = mannequin;
    this.place = place;
    this.wasInvisible = wasInvisible;
  }

  /**
   * Lays a mannequin of a player down on a seat surface, with its head on the seat block and its
   * feet towards where the player was looking, and hides the player.
   *
   * @param store marks the mannequin as the module's
   * @param skin gives the mannequin the player's skin, normally {@link #COPY_SKIN}
   * @param player the player lying down
   * @param surface where they lie
   * @return the body
   */
  static LayBody spawn(
      SitStore store, BiConsumer<Mannequin, Player> skin, Player player, SeatSurface surface) {
    // Lying down backwards: the head goes the opposite way to where the player looks, and the
    // mannequin's feet, which is where it is placed, go towards where they look.
    float headYaw = player.getLocation().getYaw() + 180;
    Location place = surface.seatLocation(BODY_OFFSET);
    place.subtract(directionOf(headYaw).multiply(BODY_LENGTH));
    float bodyYaw = bodyYawForHead(headYaw);
    place.setYaw(bodyYaw);
    place.setPitch(0);

    Mannequin mannequin =
        player
            .getWorld()
            .spawn(
                place,
                Mannequin.class,
                body -> {
                  body.setPersistent(false);
                  body.setInvulnerable(true);
                  body.setSilent(true);
                  body.setGravity(false);
                  body.setCollidable(false);
                  body.setImmovable(true);
                  skin.accept(body, player);
                  body.setDescription(null);
                  body.customName(player.name());
                  body.setCustomNameVisible(false);
                  body.setRotation(bodyYaw, 0);
                  body.setPose(Pose.SLEEPING, true);
                  store.markPoseEntity(body);
                });
    LayBody layBody = new LayBody(mannequin, place, player.isInvisible());
    layBody.copyEquipment(player);
    player.setInvisible(true);
    layBody.hideEquipment(player);
    layBody.hideOwnHands(player);
    return layBody;
  }

  /**
   * Gets the body yaw that makes a model lying without a bed point its head along a yaw. The game
   * draws such a model with its head towards west at a body yaw of 0 and turns it the other way to
   * the usual yaw, so the head points along {@code 90 - bodyYaw}.
   *
   * @param headYaw the yaw the head should point along
   * @return the body yaw, between -180 and 180
   */
  static float bodyYawForHead(float headYaw) {
    float yaw = (90 - headYaw) % 360;
    if (yaw > 180) yaw -= 360;
    if (yaw <= -180) yaw += 360;
    return yaw;
  }

  /** Gets the horizontal unit vector a yaw points along. */
  static Vector directionOf(float yaw) {
    double radians = Math.toRadians(yaw);
    return new Vector(-Math.sin(radians), 0, Math.cos(radians));
  }

  /**
   * Checks whether an entity is this body's mannequin.
   *
   * @param entity the entity
   * @return true if it is
   */
  public boolean is(Entity entity) {
    return mannequin.equals(entity);
  }

  /**
   * Checks whether the mannequin still exists.
   *
   * @return true if it does
   */
  public boolean isValid() {
    return mannequin.isValid();
  }

  /** Puts the mannequin back if anything moved it. */
  void keepInPlace() {
    if (mannequin.getLocation().distanceSquared(place) > 0.0001) mannequin.teleport(place);
  }

  /**
   * Makes the mannequin wear copies of a player's armor and held items.
   *
   * @param player the player
   */
  public void copyEquipment(Player player) {
    EntityEquipment from = player.getEquipment();
    EntityEquipment to = mannequin.getEquipment();
    for (EquipmentSlot slot : SLOTS) {
      to.setItem(slot, from.getItem(slot).clone(), true);
    }
  }

  /**
   * Shows every other player in the world empty equipment slots on the lying player, so only the
   * mannequin appears to wear anything.
   *
   * @param player the lying player
   */
  public void hideEquipment(Player player) {
    for (Player viewer : viewers(player)) hideEquipmentFrom(viewer, player);
  }

  /**
   * Shows one player empty equipment slots on the lying player.
   *
   * @param viewer who sees the lying player
   * @param player the lying player
   */
  public void hideEquipmentFrom(Player viewer, Player player) {
    Map<EquipmentSlot, ItemStack> empty = new EnumMap<>(EquipmentSlot.class);
    for (EquipmentSlot slot : SLOTS) empty.put(slot, ItemStack.empty());
    viewer.sendEquipmentChange(player, empty);
  }

  /**
   * Shows the lying player empty hands in first person, so they see their held items only on the
   * mannequin. If their selected hotbar slot changed since they were last shown empty hands, their
   * real inventory is sent first so the slot they left shows its item again. Creative players are
   * left alone, see the class description.
   *
   * @param player the lying player
   */
  public void hideOwnHands(Player player) {
    int slot = player.getInventory().getHeldItemSlot();
    if (hiddenSlot != NO_SLOT && hiddenSlot != slot) player.updateInventory();
    hiddenSlot = slot;
    if (player.getGameMode() == GameMode.CREATIVE) return;
    EntityEquipment equipment = player.getEquipment();
    if (equipment.getItemInMainHand().isEmpty() && equipment.getItemInOffHand().isEmpty()) return;
    sendEmptyHands(player);
  }

  /**
   * Handles the lying player selecting another hotbar slot. Their client has already switched, so
   * their real inventory is sent to show the slot they left again, and the new one is emptied.
   *
   * @param player the lying player
   * @param newSlot the slot they selected
   * @param allowed false if the change was cancelled, in which case the game puts them back on the
   *     old slot after this and the old slot is emptied again on the next check instead
   */
  public void heldSlotChanged(Player player, int newSlot, boolean allowed) {
    player.updateInventory();
    if (!allowed) {
      hiddenSlot = NO_SLOT;
      return;
    }
    hiddenSlot = newSlot;
    if (player.getGameMode() == GameMode.CREATIVE) return;
    ItemStack held = player.getInventory().getItem(newSlot);
    boolean emptyHands =
        (held == null || held.isEmpty()) && player.getEquipment().getItemInOffHand().isEmpty();
    if (!emptyHands) sendEmptyHands(player);
  }

  /**
   * Sends the lying player their real inventory and held items again, undoing {@link
   * #hideOwnHands(Player)}.
   *
   * @param player the lying player
   */
  public void showOwnHands(Player player) {
    hiddenSlot = NO_SLOT;
    player.updateInventory();
    // Updating the inventory of a player with another menu open, such as a chest, leaves out the
    // off hand, so both hands are sent as well.
    EntityEquipment equipment = player.getEquipment();
    Map<EquipmentSlot, ItemStack> real = new EnumMap<>(EquipmentSlot.class);
    real.put(EquipmentSlot.HAND, equipment.getItemInMainHand());
    real.put(EquipmentSlot.OFF_HAND, equipment.getItemInOffHand());
    player.sendEquipmentChange(player, real);
  }

  private static void sendEmptyHands(Player player) {
    Map<EquipmentSlot, ItemStack> empty = new EnumMap<>(EquipmentSlot.class);
    empty.put(EquipmentSlot.HAND, ItemStack.empty());
    empty.put(EquipmentSlot.OFF_HAND, ItemStack.empty());
    player.sendEquipmentChange(player, empty);
  }

  /**
   * Removes the mannequin and shows the player and their equipment again.
   *
   * @param player the player getting up
   */
  void remove(Player player) {
    removeEntity();
    player.setInvisible(wasInvisible);
    PotionEffect invisibility = player.getPotionEffect(PotionEffectType.INVISIBILITY);
    if (invisibility != null) {
      // Applying the effect again makes the game work out whether the player is invisible.
      player.removePotionEffect(PotionEffectType.INVISIBILITY);
      player.addPotionEffect(invisibility);
    }
    if (!player.isOnline()) return;
    showOwnHands(player);
    Map<EquipmentSlot, ItemStack> real = new EnumMap<>(EquipmentSlot.class);
    EntityEquipment equipment = player.getEquipment();
    for (EquipmentSlot slot : SLOTS) real.put(slot, equipment.getItem(slot));
    for (Player viewer : viewers(player)) viewer.sendEquipmentChange(player, real);
  }

  /**
   * Gets the other players in a player's world. Players who cannot see the player yet ignore the
   * equipment they are sent, and are sent it again when they start seeing them.
   */
  private static List<Player> viewers(Player player) {
    return player.getWorld().getPlayers().stream().filter(other -> !other.equals(player)).toList();
  }

  /** Removes the mannequin, emptying it first so nothing it wore can drop. */
  void removeEntity() {
    mannequin.getEquipment().clear();
    mannequin.remove();
  }
}
