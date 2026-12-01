# Sit

Lets players sit on stairs, slabs, carpets and snow by clicking them, and sit, lie down or crawl anywhere with a command.

## Sitting by clicking

Right-click a stair, slab, carpet or snow layer with an empty main hand to sit on it. Sneak to stand up.

- Stairs and slabs only work when they are the bottom half. You sit on the step of a stair, facing away from its back.
- You sit on top of carpets and snow layers. A single snow layer is too thin to sit on, so you sit on the block under it instead.
- Clicking doesn't sit you down while you are sneaking, holding an item in your main hand, or holding a block in your off hand (so you can still place torches and other blocks from your off hand).
- Clicks that another plugin blocks, such as in someone else's claim, don't sit you down.
- Only one player can sit on a block at a time.
- Run `/sit toggle` to turn sitting by clicking off for yourself, and again to turn it back on. The setting lasts through logging off and restarts.

The blocks you can sit on by clicking are set by `sittable-blocks` in the config.

## Commands

| Command | Permission | Effect |
| --- | --- | --- |
| `/sit` | `icecream.modules.sit.sit` | Sit down on the block you are standing on, or stand back up |
| `/sit toggle` | `icecream.modules.sit.toggle` | Turn sitting by clicking blocks off or on for yourself |
| `/lay` | `icecream.modules.sit.lay` | Lie down on the block you are standing on, or get back up |
| `/crawl` | `icecream.modules.sit.crawl` | Start crawling, or stop |

Sitting by clicking needs `icecream.modules.sit.click`. None of the permissions are given to players by default, so give regular players the ones they should have.

Running the command for a pose you are already in gets you back up. Running it for another pose switches to that one, so `/sit` while lying down sits you up.

## Sitting and lying down

- `/sit` and `/lay` use the block under your feet, so they work on any block, including carpets, snow, slabs and the tops of stairs. They don't work in mid-air.
- You need enough room above the block: sitting needs the space up to your eyes to be clear, and lying down needs half a block.
- You can't sit or lie down while riding something, flying, gliding with an elytra, swimming, sleeping or in spectator mode.
- Sneak to get up. You end up standing on the block you sat on, or on top of it if there is no room, so you never end up stuck inside a stair or slab.
- When you lie down, a figure with your skin, armor and held items lies in your place, with its feet towards where you were looking. Your own player is hidden while you lie there, and you see the world from the figure's head.

You are stood up when:

- You sneak, or run the command again.
- You log off. You log back in standing on the block.
- You die or are teleported.
- The block you sit on is broken, blown up, moved by a piston, melts, burns or changes in any other way.

## Crawling

`/crawl` puts you in the crawling pose, the same one you get in a one block high gap, so you can crawl through one block high gaps. Sneak or run `/crawl` again to stand up. If you are under a one block high gap when you stop, you keep crawling until you leave it, as usual.

To make your own game crawl, you are shown an invisible barrier block above your head that nobody else can see. It follows you as you move, and only goes in empty space, never over real blocks or water.

You stop crawling when you start flying, gliding, riding something or swimming, when you are teleported, die or log off.

## Items can't be gained or lost

Seats are invisible display entities. They hold no items, have no hitbox, can't be clicked and are never saved with the world, so they can't be used to gain, lose or duplicate items.

The figure shown while you lie down wears copies of your armor and held items. Those copies never reach anyone: the figure can't be hurt, set on fire, clicked, ridden or given armor by a dispenser, it is never saved with the world, and it drops nothing if it is killed anyway, such as with `/kill`. Your own items stay in your inventory the whole time.

Seats and figures left behind in a chunk that unloads are removed, and any found when a chunk loads, such as after a crash, are removed too.

## Configuration

Under `modules.sit` in `config.yml`:

| Key | Default | Meaning |
| --- | --- | --- |
| `enabled` | `true` | Turns the module on or off |
| `click-to-sit` | `true` | Let players sit by right-clicking the blocks in `sittable-blocks`. `/sit`, `/lay` and `/crawl` work either way |
| `sittable-blocks` | stairs, slabs, wool carpets, moss carpet, snow | Blocks players can sit on by clicking. Start an entry with `#` for a block tag, such as `#minecraft:stairs`. Entries that are not a block or block tag are skipped with a warning |

## Limitations

- The figure shown while you lie down doesn't turn its head to follow where you look.
- While lying down, the figure's legs can poke through a wall in front of you.
- Crawling on top of slabs or other half-height blocks may show you crouching instead of crawling in your own game. Other players still see you crawl.
