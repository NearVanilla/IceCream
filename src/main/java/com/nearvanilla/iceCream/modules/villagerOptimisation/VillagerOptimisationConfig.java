package com.nearvanilla.iceCream.modules.villagerOptimisation;

import com.nearvanilla.iceCream.IceCream;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jspecify.annotations.Nullable;

/**
 * Settings for the villager optimisation module, read from {@code modules.villageroptimisation}.
 *
 * @param autoFreeze whether villagers that cannot leave a 1x1 space are frozen automatically
 * @param scanIntervalSeconds seconds between checks of every loaded villager, at least {@value
 *     #MIN_SCAN_INTERVAL_SECONDS}
 * @param triggerNames name tag names that freeze a villager, in lower case
 * @param exemptions the villagers automatic freezing skips
 * @param restock how frozen villagers restock their trades
 * @param messages the messages the module sends, as MiniMessage templates
 * @author 105hua
 * @version 1.0
 * @since 2026-12-16
 */
public record VillagerOptimisationConfig(
    boolean autoFreeze,
    int scanIntervalSeconds,
    Set<String> triggerNames,
    Exemptions exemptions,
    Restock restock,
    Messages messages) {
  /** The seconds between scans when the setting is missing or invalid. */
  public static final int DEFAULT_SCAN_INTERVAL_SECONDS = 30;

  /** The fewest seconds allowed between scans. */
  public static final int MIN_SCAN_INTERVAL_SECONDS = 5;

  /** The distance to the workstation when the setting is missing or invalid. */
  public static final double DEFAULT_WORKSTATION_DISTANCE = 2.0;

  /** The default message for freezing a villager with a name tag. */
  public static final String DEFAULT_FROZEN = "<gray>Villager AI <aqua>turned off</aqua></gray>";

  /** The default message for unfreezing a villager by renaming it. */
  public static final String DEFAULT_UNFROZEN =
      "<gray>Villager AI <green>turned back on</green></gray>";

  /** The default line of the stats command, sent once per world. */
  public static final String DEFAULT_STATS =
      "<gray><white><world></white>: <white><confined></white> confined, <white><nametag></white>"
          + " name tagged, <white><total></white> villagers</gray>";

  private static final String PATH = "modules.villageroptimisation.";
  private static final List<String> DEFAULT_TRIGGER_NAMES = List.of("nobrain", "no brain");

  /**
   * How frozen villagers restock their trades.
   *
   * @param enabled whether frozen villagers restock at all
   * @param workstationDistance how close in blocks a villager must be to its workstation
   * @param workHoursOnly whether restocking only happens during vanilla work hours
   */
  public record Restock(boolean enabled, double workstationDistance, boolean workHoursOnly) {}

  /**
   * The messages the module sends, as MiniMessage templates. An empty message is not sent.
   *
   * @param frozen sent in the action bar when a name tag freezes a villager
   * @param unfrozen sent in the action bar when renaming a villager unfreezes it
   * @param stats one line of the stats command, with {@code <world>}, {@code <confined>}, {@code
   *     <nametag>} and {@code <total>}
   */
  public record Messages(String frozen, String unfrozen, String stats) {}

  /** Creates the settings, lower casing the trigger names. */
  public VillagerOptimisationConfig {
    triggerNames =
        triggerNames.stream()
            .map(name -> name.toLowerCase(Locale.ROOT))
            .collect(Collectors.toUnmodifiableSet());
  }

  /**
   * Reads the settings from the plugin config.
   *
   * @return the settings
   */
  public static VillagerOptimisationConfig load() {
    Consumer<String> warn = IceCream.logger::warning;
    List<String> triggerNames =
        IceCream.config.contains(PATH + "trigger-names")
            ? IceCream.config.getStringList(PATH + "trigger-names")
            : DEFAULT_TRIGGER_NAMES;
    return new VillagerOptimisationConfig(
        IceCream.config.getBoolean(PATH + "auto-freeze", true),
        parseScanInterval(
            IceCream.config.get(PATH + "scan-interval-seconds", DEFAULT_SCAN_INTERVAL_SECONDS),
            warn),
        Set.copyOf(triggerNames),
        new Exemptions(
            IceCream.config.getBoolean(PATH + "exemptions.skip-untraded", true),
            IceCream.config.getBoolean(PATH + "exemptions.skip-unemployed", true),
            IceCream.config.getBoolean(PATH + "exemptions.skip-with-bed", true),
            IceCream.config.getBoolean(PATH + "exemptions.skip-babies", true)),
        new Restock(
            IceCream.config.getBoolean(PATH + "restock.enabled", true),
            parseWorkstationDistance(
                IceCream.config.get(
                    PATH + "restock.workstation-distance", DEFAULT_WORKSTATION_DISTANCE),
                warn),
            IceCream.config.getBoolean(PATH + "restock.work-hours-only", true)),
        new Messages(
            IceCream.config.getString(PATH + "messages.frozen", DEFAULT_FROZEN),
            IceCream.config.getString(PATH + "messages.unfrozen", DEFAULT_UNFROZEN),
            IceCream.config.getString(PATH + "messages.stats", DEFAULT_STATS)));
  }

  /**
   * Reads the seconds between scans. A value that is not a whole number of at least {@value
   * #MIN_SCAN_INTERVAL_SECONDS} falls back to {@value #DEFAULT_SCAN_INTERVAL_SECONDS}, with a
   * warning.
   *
   * @param value the configured value
   * @param warn receives a warning when the value is not used as given
   * @return the seconds between scans
   */
  public static int parseScanInterval(@Nullable Object value, Consumer<String> warn) {
    if (value instanceof Integer number && number >= MIN_SCAN_INTERVAL_SECONDS) return number;
    warn.accept(
        "Invalid "
            + PATH
            + "scan-interval-seconds, it must be a whole number of at least "
            + MIN_SCAN_INTERVAL_SECONDS
            + "; using "
            + DEFAULT_SCAN_INTERVAL_SECONDS
            + ".");
    return DEFAULT_SCAN_INTERVAL_SECONDS;
  }

  /**
   * Reads how close a villager must be to its workstation to restock. A value that is not a number
   * more than 0 falls back to {@value #DEFAULT_WORKSTATION_DISTANCE}, with a warning.
   *
   * @param value the configured value
   * @param warn receives a warning when the value is not used as given
   * @return the distance in blocks
   */
  public static double parseWorkstationDistance(@Nullable Object value, Consumer<String> warn) {
    if (value instanceof Number number && number.doubleValue() > 0) return number.doubleValue();
    warn.accept(
        "Invalid "
            + PATH
            + "restock.workstation-distance, it must be a number more than 0; using "
            + DEFAULT_WORKSTATION_DISTANCE
            + ".");
    return DEFAULT_WORKSTATION_DISTANCE;
  }

  /**
   * Checks whether a name is one of the trigger names, ignoring case and formatting.
   *
   * @param name the name to check, such as a name tag's or a villager's name
   * @return true if the name freezes a villager
   */
  public boolean isTrigger(@Nullable Component name) {
    if (name == null) return false;
    String plain = PlainTextComponentSerializer.plainText().serialize(name);
    return triggerNames.contains(plain.toLowerCase(Locale.ROOT));
  }
}
