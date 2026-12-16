package com.nearvanilla.iceCream.modules.villagerOptimisation;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Villager;
import org.mockbukkit.mockbukkit.persistence.PersistentDataContainerMock;

/** Builds Mockito villagers with a real data container, awareness and name. */
public final class TestVillagers {
  /** Messages named after their field, with the stats line from the command test. */
  public static VillagerOptimisationConfig.Messages messages() {
    return new VillagerOptimisationConfig.Messages(
        "frozen",
        "unfrozen",
        "<world>: <confined> confined, <nametag> tagged, <total> total",
        "disabled <released>",
        "enabled",
        "already disabled",
        "already enabled",
        "enable failed",
        "not saved");
  }

  private TestVillagers() {}

  /**
   * Creates an aware, valid, traded librarian with no name, whose awareness and custom name are
   * remembered when set.
   *
   * @return the villager
   */
  public static Villager villager() {
    Villager villager = mock(Villager.class);
    PersistentDataContainerMock container = new PersistentDataContainerMock();
    AtomicBoolean aware = new AtomicBoolean(true);
    AtomicReference<Component> name = new AtomicReference<>();
    when(villager.getPersistentDataContainer()).thenReturn(container);
    when(villager.getUniqueId()).thenReturn(UUID.randomUUID());
    when(villager.isValid()).thenReturn(true);
    when(villager.isAdult()).thenReturn(true);
    when(villager.getProfession()).thenReturn(Villager.Profession.LIBRARIAN);
    when(villager.getVillagerLevel()).thenReturn(1);
    when(villager.getVillagerExperience()).thenReturn(10);
    when(villager.isAware()).thenAnswer(invocation -> aware.get());
    doAnswer(
            invocation -> {
              aware.set(invocation.getArgument(0));
              return null;
            })
        .when(villager)
        .setAware(anyBoolean());
    when(villager.customName()).thenAnswer(invocation -> name.get());
    doAnswer(
            invocation -> {
              name.set(invocation.getArgument(0));
              return null;
            })
        .when(villager)
        .customName(org.mockito.ArgumentMatchers.any());
    return villager;
  }
}
