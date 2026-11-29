# Tag

A game of tag. Whoever is "it" carries a yellow "Tag!" name tag, and hits another player with it to make them "it" instead. Everyone plays by default, and players who don't want to play can opt out. It replaces PaperTweaks' Tag module.

## How it works

- Whoever becomes "it" is given the "Tag!" name tag. If their inventory is full, it drops at their feet for them to pick up.
- While you are "it", hit another player in melee while holding the "Tag!" name tag in your main hand, and they become "it". The name tag moves to them, and everyone is told "Alex tagged Steve!".
- Hitting a player with anything else, or with an empty hand, doesn't tag them. Nor do projectiles or thorns.
- A hit only tags someone if its damage goes through, so PvP and protection rules still apply. The hit does its normal damage.
- Players who are "it" have a red name above their head, in chat and in the player list.
- You can't tag a player who has opted out or a player who is already "it". Players who are AFK can be tagged.
- A new "it" can be made to wait `cooldown-seconds` before they can tag anyone. Trying earlier shows the time left.
- The "Tag!" name tag can't be dropped or used to rename mobs, unless `prevent-tag-destruction` is turned off.
- Only the name tag the module hands out counts. A name tag renamed "Tag!" in an anvil, or one PaperTweaks handed out, doesn't tag anyone.
- "It" stays with a player who logs off, and their red name comes back when they log in.
- Each time a player becomes "it", their "Times Tagged" count goes up by one.

## Commands

| Command | Permission | Effect |
| --- | --- | --- |
| `/tag optout` | `icecream.modules.tag.toggle` | Stop playing. Nobody can tag you and you can't tag anyone. If you are "it", "it" and the name tag are taken away, everyone is told, and nobody takes over |
| `/tag optin` | `icecream.modules.tag.toggle` | Play again after opting out |
| `/tag givetag [player]` | `icecream.modules.tag.givetag` | Makes you, or the player, "it" and gives them the name tag, without taking it from anyone else, so more than one player can be "it" |
| `/tag reset` | `icecream.modules.tag.reset` | Clears "it" from everyone, including players who are offline. Online players lose the name tag straight away, and offline players when they next log in |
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
| `prevent-tag-destruction` | `true` | Stop the "Tag!" name tag being dropped or used to rename mobs |

## Moving from PaperTweaks

- The module uses PaperTweaks' scoreboard team (`tag/redcolor`) and objective (`tg_timesTagged`), so the "Times Tagged" counts carry over.
- Whoever is "it" in PaperTweaks isn't carried over. Run `/tag reset` once to take them off the red team, then start the game with `/tag givetag`.
- "Tag!" name tags PaperTweaks handed out are plain name tags now. They don't tag anyone, and they can be dropped or used to rename mobs.
- Turn off PaperTweaks' Tag module when deploying this one. Both register `/tag`, and both would act on hits.
