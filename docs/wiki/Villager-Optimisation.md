# Villager Optimisation

Villager AI (finding workstations and beds, gossiping, pathfinding and so on) can take a large share of each server tick. This module turns the AI off for villagers that do not need it, which makes them cost almost nothing per tick, while keeping trading the same as vanilla.

A villager whose AI is off is called "frozen" below. Under the hood this is Paper's `Mob#setAware(false)`.

## What a frozen villager still does

- Trades with players, with the same trades. Prices rise with demand and fall again as in vanilla (see Prices).
- Restocks its trades, following vanilla's rules (see Restocking).
- Levels up and unlocks new trades after trading, as vanilla does this outside the AI.
- Can be pushed, hurt, killed and turned into a zombie villager.

## What a frozen villager no longer does

- Move or look around on its own.
- Sleep, gossip, panic or breed.
- Take a job, or lose its job when its workstation is broken.
- Summon iron golems.

## Which villagers are frozen

### Automatically, in a 1x1 space

Every 30 seconds (`scan-interval-seconds`), and whenever a chunk loads, the module checks each loaded villager. A villager is frozen when it cannot leave the block it stands in, and unfrozen again when it can, for example after a wall of its cell is broken.

A villager cannot leave when it is riding a minecart or boat, or when none of the four sides of its block lets it out. A side lets it out when the villager can:

- Walk into it: the block there is no higher than a step (0.6 blocks, such as air, carpet or a bottom slab), with room for the villager's height above it.
- Jump onto it: the block there is at most one block high, with two clear blocks above it, and the villager's own space has no roof two blocks up.
- Open it: the side is a wooden or copper door.

Anything taller than a block (fences, walls) always stops it, and so do closed iron doors. Only the middle of each block counts, the width of a villager, so a glass pane's post or a fence post blocks a side, while an open door or open trapdoor along the edge of a block does not.

A typical trading hall cell (walls two blocks high, a workstation in front, and a roof or a block two blocks above the villager) counts as confined.

### On purpose, with a name tag

Any villager can be frozen by naming it `nobrain` or `no brain` with a name tag (`trigger-names`, not case sensitive, formatting ignored). The action bar shows "Villager AI turned off". Renaming the villager to anything else turns its AI back on and shows "Villager AI turned back on", unless the villager is also in a 1x1 space, in which case it stays frozen.

Name tag freezing ignores the exemptions below, because the player chose to freeze the villager.

### Exemptions

Automatic freezing leaves these villagers alone, so the parts of the game that need villager AI keep working. Each can be turned off in the config.

| Option | Skips | Why |
| --- | --- | --- |
| `skip-untraded` | Novice villagers that have never been traded with | Rerolling trades by breaking and replacing the workstation needs AI. Trade once to lock the trades and the villager is frozen at the next check. |
| `skip-unemployed` | Unemployed villagers and nitwits | An unemployed villager needs AI to take a job from a new workstation. |
| `skip-with-bed` | Villagers that have claimed a bed | Iron farms need villagers to sleep and panic to summon golems, and breeders need beds too. |
| `skip-babies` | Baby villagers | So they grow up and move around normally. |

The module never unfreezes a villager it did not freeze itself, such as one another plugin or a staff member turned the AI off for.

## Restocking

Vanilla villagers restock while they work at their workstation, which a frozen villager cannot do. Instead, a frozen villager restocks when a player opens its trades, if all of these are true, as in vanilla:

- Its workstation is still there and within 2 blocks (`restock.workstation-distance`). A frozen villager does not notice its workstation being broken, so it stops restocking until the workstation is put back in the same place.
- It is work time, 2000 to 9000 ticks into the day (`restock.work-hours-only`).
- At least one of its trades has been used.
- It has restocked fewer than 2 times today, and if it has restocked once, at least 2400 ticks (2 minutes) have passed since. The count starts again on a new day, or 12000 ticks (10 minutes) after its last restock, so villagers still restock with the daylight cycle off.

The villager's work sound plays at the workstation when it restocks.

### Prices

As in vanilla, a trade's price goes up when it restocks after heavy use, and comes back down over the following days if nobody uses it. Vanilla lowers prices when a villager starts work on a new day. For frozen villagers, the check that runs every 30 seconds (`scan-interval-seconds`) does this once a day instead, or when a player opens the trades if that comes first:

- It needs the same things as a restock: `restock.enabled`, the workstation within reach and work time. If the villager's trades are open, it waits until they are closed.
- It refills the villager's trades and lowers their demand, by more if the villager restocked less the day before. A villager that restocked twice the day before is left as it is. This does not count as one of the day's 2 restocks.
- Only days the villager is loaded count, as in vanilla. After several days unloaded, prices drop by one day's worth.
- With the daylight cycle off, it happens 12000 ticks after the last restock or price drop.

One difference from vanilla remains. A vanilla villager restocks used trades by itself the same day, which raises their demand. A frozen villager whose trades are not opened again that day has them refilled the next day without the rise, so its prices can end up lower than in vanilla.

## Turning the module off

Frozen villagers stay frozen when the server restarts. When the module is turned off (`enabled: false`), it turns the AI back on for every villager it froze: loaded villagers when the server starts, and the rest as their chunks load. Villagers it did not freeze are not touched.

If the module causes problems on a live server, run `/villageroptimisation disable`. It works straight away, with no restart:

- The module stops freezing villagers and stops restocking frozen ones.
- Every loaded villager it froze gets its AI back, and the rest get it back as their chunks load.
- It saves `enabled: false` to config.yml, so the module stays off after a restart.

`/villageroptimisation enable` turns it back on and saves `enabled: true`. Villagers are frozen again at the next check. Both commands log who ran them to the console. If config.yml cannot be saved, the command says so, and the change only lasts until the server restarts.

## Commands and permissions

| Command | Permission | Lets you |
| --- | --- | --- |
| None, use a name tag | `icecream.modules.villageroptimisation.nametag` | Freeze a villager with a name tag. Everyone has it. |
| `/villageroptimisation stats` | `icecream.modules.villageroptimisation.stats` | See, for each world, the loaded villagers and how many are frozen by confinement and by name tag. Operators have it. |
| `/villageroptimisation disable` | `icecream.modules.villageroptimisation.admin` | Turn the module off and give every villager it froze its AI back (see Turning the module off). Operators have it. |
| `/villageroptimisation enable` | `icecream.modules.villageroptimisation.admin` | Turn the module back on. Operators have it. |

The commands work while the module is off, so staff can turn it on again without a restart.

Without the name tag permission, naming a villager `nobrain` only names it. Renaming a name tagged villager unfreezes it whoever does it.

## Config

```yaml
modules:
  villageroptimisation:
    enabled: true
    # Turn the AI off for villagers that cannot leave a 1x1 space, such as trading hall villagers.
    auto-freeze: true
    # Seconds between checks of every loaded villager (a whole number, at least 5).
    scan-interval-seconds: 30
    # Name tag names that turn a villager's AI off. Not case sensitive. Renaming turns it back on.
    trigger-names:
      - 'nobrain'
      - 'no brain'
    # Villagers that auto-freeze leaves alone. Name tags ignore these.
    exemptions:
      # Never traded with, so their trades can still be rerolled.
      skip-untraded: true
      # Unemployed villagers and nitwits, so they can still take a job.
      skip-unemployed: true
      # Villagers with a bed, so iron farms and breeders keep working.
      skip-with-bed: true
      skip-babies: true
    restock:
      enabled: true
      # How close in blocks a frozen villager must be to its workstation to restock (more than 0).
      workstation-distance: 2.0
      # Only restock during vanilla work hours (2000 to 9000 ticks into the day).
      work-hours-only: true
    messages:
      frozen: '<gray>Villager AI <aqua>turned off</aqua></gray>'
      unfrozen: '<gray>Villager AI <green>turned back on</green></gray>'
      # One line per world. Placeholders: <world>, <confined>, <nametag> and <total>.
      stats: '<gray><white><world></white>: <white><confined></white> confined, <white><nametag></white> name tagged, <white><total></white> villagers</gray>'
      # Sent by /villageroptimisation disable. Placeholder: <released>, the loaded villagers given their AI back.
      disabled: '<gray>Villager Optimisation <red>turned off</red>. AI turned back on for <white><released></white> loaded villagers, and the rest get it back as they load.</gray>'
      enabled: '<gray>Villager Optimisation <green>turned on</green>.</gray>'
      already-disabled: '<gray>Villager Optimisation is already off.</gray>'
      already-enabled: '<gray>Villager Optimisation is already on.</gray>'
      enable-failed: '<red>Villager Optimisation could not be turned on. Check the console.</red>'
      # Sent when disable or enable could not save the change to config.yml.
      not-saved: '<red>The change could not be saved to config.yml, so it lasts until the server restarts. Check the console.</red>'
```

The messages are MiniMessage. An empty message, other than `stats`, is not sent.

A `scan-interval-seconds` under 5 or not a whole number falls back to 30, and a `workstation-distance` that is not a number more than 0 falls back to 2.0. Each logs a warning when the plugin starts.

## Rules and FAQ

Text the server can copy into its rules or FAQ:

- Villagers kept in a 1x1 space, such as in a trading hall, have their AI turned off to keep the server running smoothly. They still trade, restock at their workstation during the day and level up as normal.
- To turn off a villager's AI anywhere, name it `nobrain` with a name tag. Rename it to turn the AI back on.
- Villagers you have not traded with yet, unemployed villagers, villagers with a bed and babies keep their AI, so rerolling trades, giving villagers jobs, iron farms and breeders all work.
- A villager with its AI off will not take a new job or summon golems, so do not use `nobrain` on iron farm or breeder villagers.
- A frozen villager restocks when you open its trades while it is within 2 blocks of its workstation during the day. Breaking the workstation stops it restocking.
- Prices that went up from heavy trading come back down over the next few in-game days if you leave the villager alone, as long as it is loaded and at its workstation.

## Server settings

Separately from this module, Paper can make the villager AI that is still running cheaper. In `config/paper-world-defaults.yml` (or a world's `paper-world.yml`), `tick-rates.behavior.villager.validatenearbypoi` and `tick-rates.sensor.villager.secondarypoisensor` (default 40) set how often those parts of the villager AI run, and other behaviours and sensors can be set the same way with `tick-rates.behavior.villager.<name>` and `tick-rates.sensor.villager.<name>`. Paper's timings give the names, which can change between updates. Higher values mean less work but slower villager reactions.
