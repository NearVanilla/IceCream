# Tag

A game of tag. Whoever is "it" hits another player to make them "it" instead. Everyone plays by default, and players who don't want to play can opt out. It replaces PaperTweaks' Tag module.

## How it works

- While you are "it", hit another player in melee, with anything in your hand or an empty hand, and they become "it". Everyone is told "Alex tagged Steve!".
- Players who are "it" have a red name above their head and in the player list. There is no tag item to carry.
- Projectiles, thorns and the sweep of a sword onto players next to the one you hit don't tag anyone.
- A hit only tags someone if its damage goes through, so PvP and protection rules still apply. The hit does its normal damage.
- You can't tag a player who has opted out, a player who is already "it", or a player PaperTweaks' AFK Display marks as AFK.
- A new "it" can be made to wait `cooldown-seconds` before they can tag anyone. Trying earlier shows the time left.
- "It" stays with a player who logs off, and their red name comes back when they log in.
- Each time a player becomes "it", their "Times Tagged" count goes up by one.

## Commands

| Command | Permission | Effect |
| --- | --- | --- |
| `/tag optout` | `icecream.modules.tag.toggle` | Stop playing. Nobody can tag you and you can't tag anyone. If you are "it", "it" is cleared, everyone is told, and nobody takes over |
| `/tag optin` | `icecream.modules.tag.toggle` | Play again after opting out |
| `/tag givetag [player]` | `icecream.modules.tag.givetag` | Makes you, or the player, "it" without taking it from anyone else, so more than one player can be "it" |
| `/tag reset` | `icecream.modules.tag.reset` | Clears "it" from everyone, including players who are offline |
| `/tag counter <slot>` | `icecream.modules.tag.counter` | Shows the "Times Tagged" counter in `below_name`, `player_list` or `sidebar`, or hides it with `none` |

Opting out is kept in the player's data, so it lasts through logging off and restarts. Give regular players `icecream.modules.tag.toggle`, or they can't opt out.

`/tag` replaces vanilla's `/tag` command. Vanilla's is still available as `/minecraft:tag`.

## Configuration

Under `modules.tag` in `config.yml`:

| Key | Default | Meaning |
| --- | --- | --- |
| `enabled` | `true` | Turns the module on or off |
| `show-messages` | `true` | Tell everyone when someone becomes "it", or stops playing while "it" |
| `cooldown-seconds` | `0` | Seconds a new "it" has to wait before they can tag someone (0 to 86400) |

## Moving from PaperTweaks

- The module uses PaperTweaks' scoreboard team (`tag/redcolor`) and objective (`tg_timesTagged`), so the "Times Tagged" counts carry over.
- A player PaperTweaks had as "it" is still "it" when they next log in.
- "Tag!" name tags handed out before, by PaperTweaks or by earlier builds of this module, are removed from a player's inventory when they log in. A name tag renamed "Tag!" in an anvil is left alone.
- Turn off PaperTweaks' Tag module when deploying this one. Both register `/tag`, and both would act on hits.
