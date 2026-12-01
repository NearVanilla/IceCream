package com.nearvanilla.iceCream.modules.howMany.commands;

import com.nearvanilla.iceCream.modules.howMany.DistanceFormat;
import com.nearvanilla.iceCream.modules.howMany.EntityCounter;
import com.nearvanilla.iceCream.modules.howMany.HowManyConfig;
import io.leangen.geantyref.TypeToken;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.annotation.specifier.Range;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.incendo.cloud.annotations.CommandDescription;
import org.incendo.cloud.annotations.Permission;
import org.incendo.cloud.paper.parser.RegistryEntryParser;
import org.incendo.cloud.paper.parser.RegistryEntryParser.RegistryEntry;

/**
 * Counts the entities of a type within a distance of the player running it, a friendlier {@code
 * /execute if entity @e[type=<entity>,distance=..<distance>]} for finding lag hotspots.
 *
 * @author 105hua
 * @version 1.0
 * @since 2026-12-01
 */
@SuppressWarnings("unused")
public class HowManyCommand {
  /** The permission to use {@code /howmany <entity>}. */
  public static final String USE_PERMISSION = "icecream.modules.howmany.use";

  /** The permission to also give a distance, {@code /howmany <entity> <distance>}. */
  public static final String DISTANCE_PERMISSION = "icecream.modules.howmany.distance";

  /** The name of the parser for the entity argument, registered by {@link #registerParsers}. */
  public static final String ENTITY_TYPE_PARSER = "icecream:howmany_entity_type";

  private static final MiniMessage MM = MiniMessage.miniMessage();
  private static final Component PLAYERS_ONLY =
      MM.deserialize("<red>This command can only be used by players.</red>");

  private final HowManyConfig config;

  /**
   * Creates the command.
   *
   * @param config the distances and messages to use
   */
  public HowManyCommand(HowManyConfig config) {
    this.config = config;
  }

  /**
   * Registers the parser for the entity argument, which takes an entity type with or without the
   * {@code minecraft:} namespace and suggests every entity type. Call it before parsing this
   * command.
   *
   * @param manager the command manager
   */
  public static void registerParsers(CommandManager<CommandSourceStack> manager) {
    manager
        .parserRegistry()
        .registerNamedParser(
            ENTITY_TYPE_PARSER,
            RegistryEntryParser.registryEntryParser(
                RegistryKey.ENTITY_TYPE, TypeToken.get(EntityType.class)));
  }

  /** Counts the entities of a type within the default distance of the player. */
  @Command("howmany <entity>")
  @CommandDescription("Count the entities of a type near you.")
  @Permission(USE_PERMISSION)
  public void count(
      CommandSourceStack source,
      @Argument(value = "entity", parserName = ENTITY_TYPE_PARSER)
          RegistryEntry<EntityType> entity) {
    count(source, entity.value(), config.defaultDistance());
  }

  /** Counts the entities of a type within the given distance of the player. */
  @Command("howmany <entity> <distance>")
  @CommandDescription("Count the entities of a type within a distance of you.")
  @Permission(
      value = {USE_PERMISSION, DISTANCE_PERMISSION},
      mode = Permission.Mode.ALL_OF)
  public void countWithin(
      CommandSourceStack source,
      @Argument(value = "entity", parserName = ENTITY_TYPE_PARSER) RegistryEntry<EntityType> entity,
      @Argument("distance") @Range(min = "0") double distance) {
    if (distance > config.maxDistance()) {
      source
          .getSender()
          .sendMessage(
              MM.deserialize(
                  config.messages().tooFar(),
                  Placeholder.unparsed("max", DistanceFormat.format(config.maxDistance()))));
      return;
    }
    count(source, entity.value(), distance);
  }

  private void count(CommandSourceStack source, EntityType type, double distance) {
    if (!(source.getSender() instanceof Player player)) {
      source.getSender().sendMessage(PLAYERS_ONLY);
      return;
    }
    int count = EntityCounter.count(player.getLocation(), type, distance);
    player.sendMessage(
        MM.deserialize(
            config.messages().result(),
            Placeholder.unparsed("count", Integer.toString(count)),
            Placeholder.component("entity", Component.translatable(type)),
            Placeholder.unparsed("distance", DistanceFormat.format(distance))));
  }
}
