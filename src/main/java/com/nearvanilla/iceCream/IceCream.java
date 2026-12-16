package com.nearvanilla.iceCream;

import com.nearvanilla.iceCream.modules.antiAfk.AntiAfkModule;
import com.nearvanilla.iceCream.modules.bannerLayers.BannerLayersModule;
import com.nearvanilla.iceCream.modules.bonemealableSporeBlossoms.BonemealableSporeBlossomsModule;
import com.nearvanilla.iceCream.modules.coordinatesHud.CoordinatesHudModule;
import com.nearvanilla.iceCream.modules.deathDb.DeathDbModule;
import com.nearvanilla.iceCream.modules.deathLocation.DeathLocationModule;
import com.nearvanilla.iceCream.modules.desertMobs.DesertMobsModule;
import com.nearvanilla.iceCream.modules.example.ExampleModule;
import com.nearvanilla.iceCream.modules.firstJoinMessage.FirstJoinMessageModule;
import com.nearvanilla.iceCream.modules.flight.FlightModule;
import com.nearvanilla.iceCream.modules.growthFreeze.GrowthFreezeModule;
import com.nearvanilla.iceCream.modules.hat.HatModule;
import com.nearvanilla.iceCream.modules.howMany.HowManyModule;
import com.nearvanilla.iceCream.modules.info.InfoModule;
import com.nearvanilla.iceCream.modules.isSlimeChunk.isSlimeChunkModule;
import com.nearvanilla.iceCream.modules.lightning.LightningModule;
import com.nearvanilla.iceCream.modules.locatorBar.LocatorBarModule;
import com.nearvanilla.iceCream.modules.lootContainerProtection.LootContainerProtectionModule;
import com.nearvanilla.iceCream.modules.mapTools.MapToolsModule;
import com.nearvanilla.iceCream.modules.muteDeaths.MuteDeathsModule;
import com.nearvanilla.iceCream.modules.onePlayerSleep.OnePlayerSleepModule;
import com.nearvanilla.iceCream.modules.persistentHeads.PersistentHeadsModule;
import com.nearvanilla.iceCream.modules.phantomToggle.PhantomToggleModule;
import com.nearvanilla.iceCream.modules.playerHeadDrops.PlayerHeadDropsModule;
import com.nearvanilla.iceCream.modules.playerSeen.PlayerSeenModule;
import com.nearvanilla.iceCream.modules.playerStatus.PlayerStatusModule;
import com.nearvanilla.iceCream.modules.readOnlyLectern.ReadOnlyLecternModule;
import com.nearvanilla.iceCream.modules.silenceMobs.SilenceMobsModule;
import com.nearvanilla.iceCream.modules.spectator.SpectatorModule;
import com.nearvanilla.iceCream.modules.staffMode.StaffModeModule;
import com.nearvanilla.iceCream.modules.tag.TagModule;
import com.nearvanilla.iceCream.modules.trialVaultReset.TrialVaultResetModule;
import com.nearvanilla.iceCream.modules.villagerOptimisation.VillagerOptimisationModule;
import com.nearvanilla.iceCream.modules.vineGrowth.VineGrowthModule;
import com.nearvanilla.iceCream.modules.wanderful.WanderfulModule;
import com.nearvanilla.iceCream.modules.wanderingTrades.WanderingTradesModule;
import com.nearvanilla.iceCream.modules.worldTour.WorldTourModule;
import com.nearvanilla.iceCream.utils.ConfigUtils;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.incendo.cloud.annotations.AnnotationParser;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.paper.PaperCommandManager;

/**
 * The main class for the IceCream plugin. It sets up important components for use across the
 * plugin, including the instance, configuration, logger, and command management. Modules are also
 * registered here.
 *
 * @author 105hua
 * @version 1.0
 * @since 2024-09-15
 * @see JavaPlugin
 * @see PaperCommandManager
 * @see AnnotationParser
 * @see Logger
 * @see FileConfiguration
 */
public final class IceCream extends JavaPlugin {
  // General plugin instance, config, logger and command management.
  public static IceCream instance;
  public static FileConfiguration config;
  public static Logger logger;
  public static PaperCommandManager<CommandSourceStack> commandManager;
  public static AnnotationParser<CommandSourceStack> annotationParser;
  // Modules
  private final AntiAfkModule antiAfkModule = new AntiAfkModule();
  private final BannerLayersModule bannerLayersModule = new BannerLayersModule();
  private final BonemealableSporeBlossomsModule bonemealableSporeBlossomsModule =
      new BonemealableSporeBlossomsModule();
  private final DeathDbModule deathDbModule = new DeathDbModule();
  private final DeathLocationModule deathLocationModule = new DeathLocationModule();
  private final DesertMobsModule desertMobsModule = new DesertMobsModule();
  private final ExampleModule exampleModule = new ExampleModule();
  private final FirstJoinMessageModule firstJoinMessageModule = new FirstJoinMessageModule();
  private final FlightModule flightModule = new FlightModule();
  private final HatModule hatModule = new HatModule();
  private final HowManyModule howManyModule = new HowManyModule();
  private final InfoModule infoModule = new InfoModule();
  private final LightningModule lightningModule = new LightningModule();
  private final LocatorBarModule locatorBarModule = new LocatorBarModule();
  private final MuteDeathsModule muteDeathsModule = new MuteDeathsModule();
  private final PlayerHeadDropsModule playerHeadDropsModule = new PlayerHeadDropsModule();
  private final PersistentHeadsModule persistentHeadsModule = new PersistentHeadsModule();
  private final CoordinatesHudModule coordinatesHudModule = new CoordinatesHudModule();
  private final SilenceMobsModule silenceMobsModule = new SilenceMobsModule();
  private final isSlimeChunkModule isSlimeChunkModule = new isSlimeChunkModule();
  private final WanderfulModule wanderfulModule = new WanderfulModule();
  private final WanderingTradesModule wanderingTradesModule = new WanderingTradesModule();
  private final StaffModeModule staffModeModule = new StaffModeModule();
  private final SpectatorModule spectatorModule = new SpectatorModule();
  private final ReadOnlyLecternModule readOnlyLecternModule = new ReadOnlyLecternModule();
  private final WorldTourModule worldTourModule = new WorldTourModule();
  private final PhantomToggleModule phantomToggleModule = new PhantomToggleModule();
  private final PlayerSeenModule playerSeenModule = new PlayerSeenModule();
  private final PlayerStatusModule playerStatusModule = new PlayerStatusModule();
  private final OnePlayerSleepModule onePlayerSleepModule = new OnePlayerSleepModule();
  private final LootContainerProtectionModule lootContainerProtectionModule =
      new LootContainerProtectionModule();
  private final TrialVaultResetModule trialVaultResetModule = new TrialVaultResetModule();
  private final VineGrowthModule vineGrowthModule = new VineGrowthModule();
  private final GrowthFreezeModule growthFreezeModule = new GrowthFreezeModule();
  private final MapToolsModule mapToolsModule = new MapToolsModule();
  private final TagModule tagModule = new TagModule();
  private final VillagerOptimisationModule villagerOptimisationModule =
      new VillagerOptimisationModule();

  @Override
  public void onEnable() {
    // Setup logic
    instance = this;
    logger = getLogger();
    commandManager =
        PaperCommandManager.builder()
            .executionCoordinator(ExecutionCoordinator.simpleCoordinator())
            .buildOnEnable(this);
    annotationParser = new AnnotationParser<>(commandManager, CommandSourceStack.class);
    this.saveDefaultConfig();
    config = ConfigUtils.addMissingDefaults(this);
    ConfigUtils.warnUnknownModules(this);
    // Register modules
    bannerLayersModule.register();
    bonemealableSporeBlossomsModule.register();
    deathDbModule.register();
    deathLocationModule.register();
    desertMobsModule.register();
    exampleModule.register();
    firstJoinMessageModule.register();
    hatModule.register();
    howManyModule.register();
    infoModule.register();
    lightningModule.register();
    locatorBarModule.register();
    muteDeathsModule.register();
    playerHeadDropsModule.register();
    persistentHeadsModule.register();
    coordinatesHudModule.register();
    silenceMobsModule.register();
    isSlimeChunkModule.register();
    wanderfulModule.register();
    wanderingTradesModule.register();
    staffModeModule.register();
    spectatorModule.register();
    // After spectator, which creates the key used to skip spectating players.
    antiAfkModule.register();
    playerStatusModule.register();
    flightModule.register();
    readOnlyLecternModule.register();
    worldTourModule.register();
    phantomToggleModule.register();
    playerSeenModule.register();
    onePlayerSleepModule.register();
    lootContainerProtectionModule.register();
    trialVaultResetModule.register();
    vineGrowthModule.register();
    growthFreezeModule.register();
    mapToolsModule.register();
    tagModule.register();
    villagerOptimisationModule.register();
  }

  @Override
  public void onDisable() {
    unregister("playerStatusModule", () -> playerStatusModule.unregister());
    unregister("antiAfkModule", () -> antiAfkModule.unregister());
    unregister("bannerLayersModule", () -> bannerLayersModule.unregister());
    unregister("deathDbModule", () -> deathDbModule.unregister());
    unregister("flightModule", () -> flightModule.unregister());
    unregister("mapToolsModule", () -> mapToolsModule.unregister());
    unregister("lootContainerProtectionModule", () -> lootContainerProtectionModule.unregister());
    unregister("trialVaultResetModule", () -> trialVaultResetModule.unregister());
    unregister("onePlayerSleepModule", () -> onePlayerSleepModule.unregister());
    unregister("persistentHeadsModule", () -> persistentHeadsModule.unregister());
    unregister("coordinatesHudModule", () -> coordinatesHudModule.unregister());
    unregister("silenceMobsModule", () -> silenceMobsModule.unregister());
    unregister("spectatorModule", () -> spectatorModule.unregister());
    unregister("tagModule", () -> tagModule.unregister());
    unregister("villagerOptimisationModule", () -> villagerOptimisationModule.unregister());
    unregister("worldTourModule", () -> worldTourModule.unregister());
    unregister("wanderingTradesModule", () -> wanderingTradesModule.unregister());
  }

  /** Shuts down one module, logging a failure instead of stopping the rest of the shutdown. */
  private static void unregister(String module, Runnable unregister) {
    try {
      unregister.run();
    } catch (RuntimeException exception) {
      logger.log(Level.SEVERE, "Failed to unregister " + module + ".", exception);
    }
  }
}
