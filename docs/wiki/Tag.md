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
- The "Tag!" name tag stays in your inventory, unless `prevent-tag-destruction` is turned off. See [Protecting the name tag](#protecting-the-name-tag).
- Only the name tag the module hands out counts. A name tag renamed "Tag!" in an anvil, or one PaperTweaks handed out, doesn't tag anyone.
- "It" stays with a player who logs off, and their red name comes back when they log in.
- Each time a player becomes "it", their "Times Tagged" count goes up by one.

## Protecting the name tag

While `prevent-tag-destruction` is on, which it is by default, the "Tag!" name tag stays in the inventory of whoever holds it. You can still move it around your own inventory, hotbar and off hand, but you can't:

- Drop it, with Q, Ctrl+Q or from the inventory screen.
- Move it into any other inventory by clicking, shift-clicking, dragging or the number and off hand keys. That includes chests, barrels, shulker boxes, the ender chest, hoppers, dispensers, droppers, crafters, furnaces, the anvil, grindstone, smithing table, enchanting table, loom and other workstations, villager trades, and the inventories of donkeys, llamas and other mounts.
- Put it in your crafting grid or a crafting table, or craft anything with it.
- Put it in a bundle, or pick it up with one.
- Use it on any mob or entity. So it can't name mobs, be given to an allay, or go in an item frame or on an armor stand.
- Put it in a decorated pot or on a shelf.
- Lose it when you die. It stays in your inventory when you respawn.

If it ever has to fall to the ground, it can only be picked up by you, and it doesn't despawn or burn, and hoppers and mobs can't pick it up. That happens when you're given it with a full inventory, or when you close an inventory screen with it on the cursor and there is no room to put it back.

Some things can still take it away:

- Players in creative mode, and commands such as `/clear`.
- The void, if it falls in while on the ground.
- ArmorStandEditor, if it is installed. It renames an armor stand with any name tag, even when other plugins stop the click, and uses the name tag up. Deny players its `asedit.rename` permission to stop that.

If whoever is "it" loses the name tag anyway, run `/tag reset` and then `/tag givetag` to start again.

Only the name tag the module hands out is protected. Other name tags, including ones renamed "Tag!", work as normal.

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
| `prevent-tag-destruction` | `true` | Keep the "Tag!" name tag in its holder's inventory. See [Protecting the name tag](#protecting-the-name-tag) |

## Moving from PaperTweaks

- The module uses PaperTweaks' scoreboard team (`tag/redcolor`) and objective (`tg_timesTagged`), so the "Times Tagged" counts carry over.
- Whoever is "it" in PaperTweaks isn't carried over. Run `/tag reset` once to take them off the red team, then start the game with `/tag givetag`.
- "Tag!" name tags PaperTweaks handed out are plain name tags now. They don't tag anyone, and they can be dropped or used to rename mobs.
- Turn off PaperTweaks' Tag module when deploying this one. Both register `/tag`, and both would act on hits.
