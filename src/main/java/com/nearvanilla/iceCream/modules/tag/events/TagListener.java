package com.nearvanilla.iceCream.modules.tag.events;

import com.nearvanilla.iceCream.modules.tag.TagGame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerJoinEvent;

/*
 * Adapted from PaperTweaks by Machine_Maker (GPL-3.0).
 * Source: https://github.com/MC-Machinations/PaperTweaks
 * Original file: me.machinemaker.papertweaks.modules.hermitcraft.tag.PlayerListener
 * Adaptations: any melee hit tags, not only one with the tag item, sweeps do not tag, and "it" is
 *   shown again when a player logs in.
 */
/**
 * Tags players hit in melee by whoever is "it", and restores a player's tag state when they log in.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-11-24
 */
public class TagListener implements Listener {
  private final TagGame game;

  /**
   * Creates the listener.
   *
   * @param game the tag game
   */
  public TagListener(TagGame game) {
    this.game = game;
  }

  /**
   * Passes "it" on when a player hits another player in melee, with anything or an empty hand.
   * Projectiles, thorns and the sweep of a sword onto players next to the one hit do not count.
   * Runs last and skips cancelled hits, so hits that protection or PvP rules stop do not tag
   * anyone.
   *
   * @param event the damage event
   */
  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onPlayerDamage(EntityDamageByEntityEvent event) {
    DamageCause cause = event.getCause();
    if (cause == DamageCause.THORNS || cause == DamageCause.ENTITY_SWEEP_ATTACK) return;
    // A projectile is the damager itself, so only a direct hit has a player as the damager.
    if (!(event.getDamager() instanceof Player tagger)) return;
    if (!(event.getEntity() instanceof Player target)) return;
    game.tag(tagger, target);
  }

  /**
   * Restores the player's tag state, showing them as "it" again if they still are, and removes any
   * leftover "Tag!" name tags.
   *
   * @param event the join event
   */
  @EventHandler
  public void onPlayerJoin(PlayerJoinEvent event) {
    game.restore(event.getPlayer());
  }
}
