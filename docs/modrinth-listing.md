# BAD Utils

**Recording tools for scripted Minecraft videos.**

If you make civilization SMPs, scripted series or staged scenes, you know the pain: commands in chat mid-recording, datapacks that break every update, friends who won't stand still for the shot. BAD Utils puts the whole director's toolkit into items you hold — right-click, scene happens. No commands on camera, no client mods, players install nothing.

## Director Remote

Create scene presets in a GUI and fire them with one click — for everyone, or pick exactly who. A preset can set:

- Title, subtitle, action bar and chat message
- Sounds, with volume and pitch
- Potion effects, each with its own level and duration
- Time, weather and gamemode
- Heal, feed, clear effects, lightning, particles
- Teleport targets to you, and console commands per target

Everything is optional; one action is enough. Full **MiniMessage** support, so your titles can look like this:

`<gradient:red:gold><bold>BOSS FIGHT</bold></gradient>`

Presets can also be given as items — hand your protagonist the "Episode Start" item and they trigger the scene themselves.

## Chunk Remover + Chunk Restorer

Right-click a block and its entire chunk is gone — bedrock and all. For the "the world is ending" shot, the civilization wipe, the void reveal. Deletion can be instant or sweep across the chunk column by column.

And because accidents happen on recording day, every chunk is **snapshotted before deletion**: the Chunk Restorer brings it back exactly as it was — builds, chest contents, sign text, mobs — even after a server restart. Keeps the last 10 deletions by default, with a history GUI to restore or delete older snapshots.

## Freeze Clock

Right-click a player or mob and only they freeze, statue-style. They can look around, they just can't move or act. Perfect for dialogue shots, thumbnails, and actors who keep wandering off mid-scene. Right-click them again to unfreeze, or open the frozen list to unfreeze anyone from anywhere. Aiming works from up to 50 blocks away.

## Explosion Remote

Left-click to explode where you aim (up to 100 blocks, air bursts included), right-click for savable explosion presets. Every preset is editable in a GUI:

- Radius / power and fuse delay
- Block damage, fire, entity damage, knockback
- Particles and sound, each toggleable

Arm a preset on the remote, or get it as an item and hand the detonator to whoever's playing the villain. Four examples ship with the plugin: Small Boom, TNT Blast, Demolition and Nuke.

## Mob Controller

Right-click mobs to control them, then order them around from a GUI: follow, stay, wander, attack, move to a point, come to you, ride, heal, freeze, kill, release. Orders apply to every mob you control at once.

- Left-click a block and they march there
- Left-click a mob or player and they attack it — passive mobs included
- Controlled mobs glow so you can spot yours; toggle the glow and pick the outline colour in the GUI or config
- Controlled mobs never attack their owner

Instant armies, guards and background life for your scenes.

## Made to be handed out

- **Permissions for everything, op by default.** Each item has its own node (`badutils.use.chunk_remover`, `badutils.use.freeze_clock`, …), and *each preset has its own permission* (`badutils.preset.<id>` / `badutils.explosion.<id>`, or a custom node set in the editor). Give a protagonist one preset item and nothing else. Editing presets always needs `badutils.admin`, so nobody can rewrite your scenes.
- **Items look like artifacts, not creative-menu tools.** Flavor lore by default, and every item's material, name, lore, glow, unbreakable and custom model data can be re-skinned in config to match your series. Preset items are customized per preset in the editor: item name, item lore, glow and model data.
- **Every particle and sound is toggleable** — master switches plus per-feature toggles, in config, in a settings GUI, or by command (`/bu toggle freeze-sound off`). Clean audio for recording.
- **One GUI for everything:** `/bu` opens the items GUI — click any item to get it, including preset items.

## Commands

| Command | What it does |
|---|---|
| `/bu` | Items GUI — click to get any item |
| `/badutils give <player> <item>` | Give an item (`chunk_remover`, `chunk_restorer`, `freeze_clock`, `director_remote`, `explosion_remote`, `mob_controller`) |
| `/badutils give <player> preset <id>` | Give a director preset as an item |
| `/bu undo` | Restore the last deleted chunk (`/bu undo list` for the history GUI) |
| `/bu settings` | Particle/sound/glow toggles GUI |
| `/bu toggle <name> [on\|off]` | Toggle particles, sounds or mob glow by command |
| `/badutils presets` | Open the director preset GUI |
| `/badutils list` | List preset ids |
| `/badutils frozen` | Who is frozen |
| `/badutils unfreezeall` | Unfreeze everyone |
| `/badutils reload` | Reload config + presets |

Aliases: `/bu`, `/badutil`. Admin commands need `badutils.admin` (op by default).

## Permissions

| Node | Gives |
|---|---|
| `badutils.use.<item>` | That one item |
| `badutils.use` | All items |
| `badutils.preset.<id>` | One director preset + its item |
| `badutils.explosion.<id>` | One explosion preset + its item |
| `badutils.preset.*` / `badutils.explosion.*` | All presets of that kind |
| `badutils.admin` | Everything, incl. editing presets and settings |

All nodes default to op. Each preset's node is shown in its GUI lore and can be changed to a custom node in the preset editor.

## FAQ

**Does it work on Spigot?**
No — Paper or Purpur. MiniMessage and the GUI features need Paper.

**Do players need to install anything?**
No. Server-side only, vanilla clients join fine.

**Can I really undo a deleted chunk with builds in it?**
Yes. The chunk is snapshotted before deletion (last 10 by default), including chest contents, sign text and mobs, and snapshots survive restarts. Restoring overwrites whatever is in the chunk now.

**Can my friends use the items without op?**
Yes — grant the permission node for the item or preset they should have. Everything is op-only until you say otherwise.

**Will it clash with WorldEdit?**
No. The Director Remote is a nether star, not a compass, specifically so WorldEdit's compass teleport never hijacks it.

**Which versions?**
Paper/Purpur 1.20 – 26.4.1, one JAR for the whole range.
