package com.nearvanilla.iceCream.modules.spectator.events;

import com.nearvanilla.iceCream.modules.spectator.SpectatorUtils;
import com.nearvanilla.iceCream.utils.FakeMessageUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRegisterChannelEvent;

/**
 * Tells the proxy whether to hide a player from the tab list once it starts listening on the
 * spectator channel. Velocity registers the channel only after the player has joined, and Paper
 * drops messages sent on a channel that is not registered yet, so a state sent while the player
 * joins never arrives.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-21
 */
public class SpectatorPlayerRegisterChannelEvent implements Listener {

  /**
   * Sends the player's spectator state when the proxy registers the spectator channel. Sending
   * false as well clears a hidden state the proxy kept from an earlier session, for a player whose
   * spectator flag was cleared while they were offline.
   *
   * @param event the channel register event
   */
  @EventHandler
  public void onRegisterChannel(PlayerRegisterChannelEvent event) {
    if (!SpectatorUtils.SPECTATOR_CHANNEL.equals(event.getChannel())) return;

    Player player = event.getPlayer();
    FakeMessageUtils.sendStateToVelocity(
        player, SpectatorUtils.SPECTATOR_CHANNEL, SpectatorUtils.isInSpectatorMode(player));
  }
}
