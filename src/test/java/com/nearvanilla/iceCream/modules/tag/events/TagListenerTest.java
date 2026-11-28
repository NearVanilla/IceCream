package com.nearvanilla.iceCream.modules.tag.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nearvanilla.iceCream.modules.tag.LeftoverTagItems;
import com.nearvanilla.iceCream.modules.tag.TagConfig;
import com.nearvanilla.iceCream.modules.tag.TagGame;
import com.nearvanilla.iceCream.modules.tag.TagStore;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class TagListenerTest {
  private final TagStore store = new TagStore("icecream");
  private ServerMock server;
  private PlayerMock alex;
  private PlayerMock steve;

  @BeforeEach
  void setUp() {
    server = MockBukkit.mock();
    server.addSimpleWorld("world");
    alex = server.addPlayer("Alex");
    steve = server.addPlayer("Steve");
  }

  @AfterEach
  void tearDown() {
    MockBukkit.unmock();
  }

  private TagGame game() {
    return new TagGame(
        new TagConfig(false, 0),
        store,
        new LeftoverTagItems("icecream"),
        server.getScoreboardManager().getMainScoreboard(),
        mock(Audience.class),
        System::currentTimeMillis);
  }

  private static EntityDamageByEntityEvent hit(Entity damager, Entity target, DamageCause cause) {
    EntityDamageByEntityEvent event = mock(EntityDamageByEntityEvent.class);
    when(event.getDamager()).thenReturn(damager);
    when(event.getEntity()).thenReturn(target);
    when(event.getCause()).thenReturn(cause);
    return event;
  }

  /** Makes Alex "it". */
  private TagListener alexIsIt() {
    TagGame game = game();
    game.give(alex, alex);
    return new TagListener(game);
  }

  @Test
  void hittingAPlayerWithAnEmptyHandTagsThem() {
    TagListener listener = alexIsIt();
    assertEquals(Material.AIR, alex.getInventory().getItemInMainHand().getType());

    listener.onPlayerDamage(hit(alex, steve, DamageCause.ENTITY_ATTACK));

    assertTrue(store.isIt(steve));
    assertFalse(store.isIt(alex));
  }

  @Test
  void hittingAPlayerWhileHoldingAnythingTagsThem() {
    TagListener listener = alexIsIt();
    alex.getInventory().setItemInMainHand(new ItemStack(Material.DIAMOND_SWORD));

    listener.onPlayerDamage(hit(alex, steve, DamageCause.ENTITY_ATTACK));

    assertTrue(store.isIt(steve));
    assertFalse(store.isIt(alex));
  }

  @Test
  void projectilesDoNotTag() {
    TagListener listener = alexIsIt();
    Arrow arrow = mock(Arrow.class);
    when(arrow.getShooter()).thenReturn(alex);

    listener.onPlayerDamage(hit(arrow, steve, DamageCause.PROJECTILE));

    assertFalse(store.isIt(steve));
    assertTrue(store.isIt(alex));
  }

  @Test
  void thornsDamageDoesNotTag() {
    TagListener listener = alexIsIt();

    listener.onPlayerDamage(hit(alex, steve, DamageCause.THORNS));

    assertFalse(store.isIt(steve));
  }

  @Test
  void sweepingAPlayerNextToTheOneHitDoesNotTag() {
    TagListener listener = alexIsIt();

    listener.onPlayerDamage(hit(alex, steve, DamageCause.ENTITY_SWEEP_ATTACK));

    assertFalse(store.isIt(steve));
    assertTrue(store.isIt(alex));
  }

  @Test
  void hittingAMobDoesNothing() {
    TagListener listener = alexIsIt();

    listener.onPlayerDamage(hit(alex, mock(Zombie.class), DamageCause.ENTITY_ATTACK));

    assertTrue(store.isIt(alex));
  }

  @Test
  void hitsFromMobsDoNothing() {
    TagListener listener = alexIsIt();

    listener.onPlayerDamage(hit(mock(Zombie.class), steve, DamageCause.ENTITY_ATTACK));

    assertFalse(store.isIt(steve));
  }

  @Test
  void hitsFromPlayersWhoAreNotItDoNothing() {
    TagListener listener = new TagListener(game());

    listener.onPlayerDamage(hit(alex, steve, DamageCause.ENTITY_ATTACK));

    assertFalse(store.isIt(steve));
    assertNull(alex.nextComponentMessage());
  }

  @Test
  void joiningRestoresTheTagState() {
    TagGame game = game();
    game.give(alex, steve);
    game.reset(alex);
    // Steve is "it" again in his data, but was reset while offline.
    store.setIt(steve, 0);

    new TagListener(game).onPlayerJoin(new PlayerJoinEvent(steve, Component.empty()));

    assertFalse(store.isIt(steve));
  }

  @Test
  void joiningRemovesALeftoverTagItem() {
    ItemStack leftover = new ItemStack(Material.NAME_TAG);
    leftover.editMeta(
        meta ->
            meta.displayName(
                Component.text("Tag!", NamedTextColor.YELLOW)
                    .decoration(TextDecoration.ITALIC, false)));
    steve.getInventory().setItem(2, leftover);

    new TagListener(game()).onPlayerJoin(new PlayerJoinEvent(steve, Component.empty()));

    assertNull(steve.getInventory().getItem(2));
  }
}
