# How Many

Counts the entities of a type near you, to help find what is causing lag. It is a friendlier way to run `/execute if entity @e[type=<entity>,distance=..<distance>]`.

## Usage

- `/howmany <entity>` counts the entities of that type within 20 blocks of you (`default-distance`).
- `/howmany <entity> <distance>` counts them within the distance you give, up to 128 blocks (`max-distance`). Decimals such as `12.5` work.

The entity can be given with or without `minecraft:`, so `cow` and `minecraft:cow` are the same, and every entity type is suggested as you type. Any entity type can be counted, including items (`item`), experience orbs (`experience_orb`), item frames, minecarts and players.

For example, `/howmany cow 30` replies "Cow within 30 blocks of you: 42".

## How it counts

It counts the same entities as vanilla's `distance=`:

- Only entities in your own world (dimension) are counted.
- The distance is measured in a straight line in every direction, so it is a sphere around you, not a square area or a column.
- It is measured from your feet to each entity's feet, and an entity exactly at the distance counts.
- Only entities in loaded chunks are counted.
- `/howmany player` counts you too.

The command can only be run by players, since it counts around the player running it.

## Permissions

| Permission | Lets you |
| --- | --- |
| `icecream.modules.howmany.use` | Run `/howmany <entity>` with the default distance |
| `icecream.modules.howmany.distance` | Also give a distance, `/howmany <entity> <distance>`. Needs `icecream.modules.howmany.use` too |

Operators have both. To let players count entities near them without choosing the distance, give them only `icecream.modules.howmany.use`. Without `icecream.modules.howmany.distance`, the distance argument is hidden and typing one shows "Incorrect argument for command".

## Config

```yaml
modules:
  howmany:
    enabled: true
    # Blocks to search around the player when no distance is given (more than 0, at most
    # max-distance).
    default-distance: 20
    # The largest distance in blocks that can be given (more than 0).
    max-distance: 128
    messages:
      # Placeholders: <entity> (the entity's name), <distance> and <count>.
      result: '<gray><white><entity></white> within <white><distance></white> blocks of you: <white><count></white></gray>'
      # Sent when the distance given is over max-distance. Placeholder: <max>.
      too-far: '<red>The distance can be at most <max> blocks.</red>'
```

The messages are MiniMessage. `<entity>` is the entity's name in each player's own language, such as "Cow".

A `max-distance` that isn't a number more than 0 falls back to 128, and a `default-distance` that isn't falls back to 20. A `default-distance` over `max-distance` is lowered to it. Each logs a warning when the plugin starts.
