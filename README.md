# BAD Utils — Beta 0.1

Recording tools for scripted Minecraft videos. **Paper/Purpur 1.20 – 26.4.1**
(one JAR for the whole range; MiniMessage needs Paper, so no Spigot).

Everything is an item. **`/bu`** (also `/badutil`, `/badutils`) opens the
items GUI — click any item to get it, including preset items. Or use
`/badutils give <player> <item>` (op).

## Items

### Chunk Remover (clock)
Right-click a block → the entire 16×16 chunk column that block is in gets
deleted, bedrock included, leaving a void hole.
Sneak + right-click opens its settings GUI (delete bedrock on/off, clear
entities, deletion speed — instant or a visible column-by-column sweep).

### Chunk Restorer (clock)
Undo for the Chunk Remover. Every chunk is snapshotted before it's
deleted (builds, chest contents, sign text, mobs — saved to disk, so
undo works after a restart). Right-click to restore the last deleted
chunk; sneak + right-click opens the undo history GUI to restore or
delete older snapshots. `/bu undo` does the same. Restoring overwrites
whatever is in the chunk now. Keeps the last 10 snapshots by default
(`chunk-undo.max-snapshots`).

### Freeze Clock (clock)
Right-click a player or mob (aiming works from up to 50 blocks away) →
only they freeze, like a statue. They can't move or act, but can still
look around. Right-click them again to unfreeze.
Right-click air (or sneak + right-click) opens the frozen list GUI —
click anyone there to unfreeze them, or unfreeze all.

### Director Remote (nether star)
Right-click → preset GUI.

- **Left-click a preset** — run it for everyone online
- **Right-click a preset** — pick individual players, then run it for them
- **Shift + left-click** — edit the preset
- **Q** — get that preset as an item
- **Shift + right-click** — delete it
- **Create Preset** — type a name in chat, then build it in the editor GUI

### Preset items
Any preset can be held as an item (Q in the preset list, or "Get Preset
Item" in the editor, or `/badutils give <player> preset <id>`).
Right-click it to run the preset for everyone; sneak + right-click to
choose individual players. Renaming a preset doesn't break its items.

### Explosion Remote (TNT)
**Left-click** to explode where you aim (up to 100 blocks, air bursts
included) with the armed preset. **Right-click** opens explosion
presets — savable like director presets, in `explosion-presets.yml`,
created/edited in GUI: radius, fuse delay, block damage, fire, entity
damage, knockback, particles, sound. Left-click a preset to arm it,
Q to get it as an item (right-click the item to fire it). Four examples
ship: Small Boom, TNT Blast, Demolition, Nuke.

### Mob Controller (lead)
Right-click a mob to control it (controlled mobs glow) and open the
control GUI — buttons apply to **all** mobs you control: Follow Me,
Stay, Wander, Attack Target, Move To Point, Come To Me, Ride, Heal,
Freeze/Unfreeze, Kill, Release. Quick orders without the GUI:
**left-click a block** = mobs move there, **left-click a mob/player**
= mobs attack it (passive mobs fight too). Sneak + right-click opens
the controlled list. Controlled mobs never attack their owner.

## Presets

Presets are created and edited fully in the GUI and saved to
`plugins/BADUtils/presets.yml`. Everything is optional — a preset only
needs a name and **one** action set. You can set:

- Title, subtitle, action bar, chat message (typed in chat)
- Sound (cycle list, or shift+click to type any sound key) + volume/pitch
- Effects (toggle, level, duration per effect)
- Time (day/noon/sunset/night/midnight/sunrise), weather, gamemode
- Heal, feed, clear effects, lightning strike, particles
- Teleport targets to you
- A console command run per target (`%player%` = target)

### MiniMessage
All text supports [MiniMessage](https://docs.advntr.dev/minimessage/format.html):

```
<gold><bold>EPISODE START</bold></gold>
<gradient:red:gold>BOSS FIGHT</gradient>
<#ff5500>Custom hex colour</#ff5500>
<rainbow>Rainbow text</rainbow>
```

Legacy `&` codes (`&a`, `&l`, ...) also work if the text has no `<tags>`.
Placeholders: `%player%` / `<player>` for the target, `%executor%` /
`<executor>` for whoever ran the preset.

Four example presets ship in presets.yml: Episode Start, Boss Fight,
Dramatic Pause, Victory. Edit or delete them freely.

## Commands

| Command | What it does |
|---|---|
| `/badutils give <player> chunk_remover` | Give the Chunk Remover |
| `/badutils give <player> freeze_clock` | Give the Freeze Clock |
| `/badutils give <player> director_remote` | Give the Director Remote |
| `/badutils give <player> chunk_restorer` | Give the Chunk Restorer |
| `/badutils give <player> explosion_remote` | Give the Explosion Remote |
| `/badutils give <player> mob_controller` | Give the Mob Controller |
| `/badutils give <player> preset <id>` | Give a preset as an item |
| `/bu undo` | Restore the last deleted chunk (`/bu undo list` = history GUI) |
| `/bu` | Open the items GUI (click to get items) |
| `/bu settings` | Particle/sound toggles GUI |
| `/bu toggle <name> [on\|off]` | Toggle particles/sounds by command |
| `/badutils presets` | Open the preset GUI |
| `/badutils list` | List preset ids |
| `/badutils frozen` | Who is frozen |
| `/badutils unfreezeall` | Unfreeze everyone |
| `/badutils reload` | Reload config + presets |

Alias: `/bu`. Admin commands need `badutils.admin` (op by default).

## Permissions

Every item needs a permission to use — **op by default**, so out of the
box only ops can use anything. Grant nodes to hand out exactly what
someone should have:

| Node | Gives |
|---|---|
| `badutils.use.chunk_remover` / `.chunk_restorer` / `.freeze_clock` / `.director_remote` / `.explosion_remote` / `.mob_controller` | That one item |
| `badutils.use` | All items |
| `badutils.preset.<id>` | One director preset + its item |
| `badutils.explosion.<id>` | One explosion preset + its item |
| `badutils.preset.*` / `badutils.explosion.*` | All presets of that kind |
| `badutils.admin` | Everything, incl. editing presets and settings |

Each preset's node is shown in its GUI lore and can be changed to a
custom node in the preset editor. Editing/creating/deleting presets
always needs `badutils.admin` — so a protagonist can hold a preset item
and use just that preset, nothing else.

## Item looks

Every item can be re-skinned in `config.yml` under `items:` — material,
name, lore (MiniMessage), custom model data, glow, unbreakable. Default
lore is flavor text only, so items look like genuine artifacts on camera
instead of creative-menu tools. Preset items are customized per preset
in the editor: item name, item lore (lines split with `|`), glow and
model data.

## Config

`plugins/BADUtils/config.yml` — chunk deletion options (bedrock, entities,
protected materials, speed, cooldown), freeze range, title timings,
weather duration, lightning damage.

**Every particle and sound is toggleable** — master switches plus
per-feature toggles (chunk particles/sound, freeze particles/sound,
preset particles/sounds, GUI click sounds). Flip them in config.yml,
in the `/bu` → Effects Settings GUI, or by command:
`/bu toggle freeze-sound off`, `/bu toggle particles off`, etc.
Names: `particles`, `sounds`, `chunk-particles`, `chunk-sound`,
`freeze-particles`, `freeze-sound`, `preset-particles`, `preset-sounds`,
`gui-sounds`, `explosion-particles`, `explosion-sound`, `mob-particles`,
`mob-sound`, `mob-glow` (controlled-mob glow; colour via
`mob-controller.glow-color` in config or the Mob Controller GUI).

## Notes

- Items have custom model data (2001–2006, preset items 2100/2200) if
  you want resource-pack textures. Renamed vanilla items can't trigger
  anything — real items carry a hidden marker.
- Chunk deletion is snapshot first, so the Chunk Restorer can undo it —
  but only the last few deletions (10 by default), and restoring
  overwrites the chunk's current contents. Still, use it on a recording
  world / make a backup first.
- The Director Remote is a nether star, not a compass, on purpose:
  WorldEdit uses compasses as teleport tools, which made holders
  teleport around when right-clicking. Old compass remotes still work
  as remotes, but grab a fresh one from `/bu` to stop the teleporting.
- Presets can run console commands, so who can *edit* them matters:
  editing always needs `badutils.admin`, no matter who holds the remote.
  Running a preset needs that preset's own permission node.
- A frozen mob unfreezes if its chunk unloads (everyone walks away) —
  otherwise it would be saved with no AI and stay a statue forever.

## License

GPL-3.0-only. See [LICENSE](LICENSE).
