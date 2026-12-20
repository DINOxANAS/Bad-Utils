# BAD Utils — Beta 0.2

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
click anyone there to unfreeze them, or unfreeze all. That GUI also has:

- **Freeze Duration** — cycle permanent / 5 / 10 / 30 / 60s. Timed
  freezes auto-release (config default: `freeze.default-duration-seconds`).
- **Freeze Radius** — freeze every player/mob within 5/10/20/50 blocks
  of you (needs `badutils.action.freeze.radius`).
- **Freeze Everyone Except Me** (needs `badutils.action.freeze.everyone`).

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

### Scenes (preset sequences)
Director Remote → **Scenes** (or `/bu scenes`). A scene chains presets
with delays — Dramatic Pause, wait 3s, Boss Fight. Left-click runs it
for everyone, right-click picks players, shift+left-click edits (steps
list: click a step to cycle its delay 0/1/2/3/5/10/15/30s, shift+click
moves it up, Q moves it down, shift+right-click removes it), Q gets the
scene as an item (right-click to run, sneak+right-click to pick
players). Scenes save to `scenes.yml`; each has its own permission node
`badutils.scene.<id>`. A "Boss Intro" example ships.

### Explosion Remote (TNT)
**Left-click** to explode where you aim (up to 100 blocks, air bursts
included) with the armed preset. **Right-click** opens explosion
presets — savable like director presets, in `explosion-presets.yml`,
created/edited in GUI: radius, fuse delay, block damage, fire, entity
damage, knockback, particles, sound. Left-click a preset to arm it,
Q to get it as an item (right-click the item to fire it). Four examples
ship: Small Boom, TNT Blast, Demolition, Nuke. Manual explosions respect
blast resistance approximately (obsidian-tier needs a huge radius),
fire `BlockExplodeEvent`/`EntityExplodeEvent` so protection plugins can
veto them, and spread big-radius destruction across ticks
(`explosion.blocks-per-tick`, drop cap `explosion.max-drops`).

### Explosion Restorer (clock)
Undo for explosions. The blast area is snapshotted before every
block-damaging explosion (vanilla or manual), so you can reset a scene
and re-shoot it. Right-click restores the last one; sneak + right-click
opens the history GUI. `/bu undo-explosion` does the same. If a snapshot
fails, the explosion is cancelled rather than un-undoable
(`explosion-undo.enabled` to turn off).

### Mob Controller (lead)
Right-click a mob to control it (controlled mobs glow) and open the
control GUI — buttons apply to **all** mobs you control: Follow Me,
Stay, Wander, Attack Target, Move To Point, Come To Me, Ride, Heal,
Freeze/Unfreeze, Kill, Release. Quick orders without the GUI:
**left-click a block** = mobs move there, **left-click a mob/player**
= mobs attack it (passive mobs fight too). Sneak + right-click opens
the controlled list. Controlled mobs never attack their owner.

- **Named groups** — set an active group in the GUI (cycle, or
  shift+click to create/rename). Newly selected mobs join it; orders
  only hit that group, so "the zombies" and "the skeletons" can be
  ordered separately. `all` = every controlled mob.
- **Formations** — save the active group's positions relative to you,
  recall later and they move back into place (`formations.yml`).
- **Poses** — sit, lie down, jump, swing arm, look at me, spin, reset.
  Some mobs can't sit/lie; they just stop instead.
- **Persistence** — controlled mobs (owner, group, mode) survive
  restarts and chunk unloads (`controlled-mobs.yml`); they idle while
  the owner is offline.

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
| `/badutils give <player> explosion_restorer` | Give the Explosion Restorer |
| `/badutils give <player> scene <id>` | Give a scene as an item |
| `/bu undo-explosion` | Undo the last explosion (`list` = history GUI) |
| `/bu scenes` | Open the scenes GUI |
| `/badutils give <player> preset <id>` | Give a preset as an item |
| `/bu undo` | Restore the last deleted chunk (`/bu undo list` = history GUI) |
| `/bu` | Open the items GUI (click to get items) |
| `/bu settings` | Particle/sound toggles GUI |
| `/bu toggle <name> [on\|off]` | Toggle particles/sounds by command |
| `/badutils presets` | Open the preset GUI |
| `/badutils list` | List preset ids (`/badutils list scenes` for scenes) |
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
| `badutils.use.chunk_remover` / `.chunk_restorer` / `.freeze_clock` / `.director_remote` / `.explosion_remote` / `.explosion_restorer` / `.mob_controller` | That one item |
| `badutils.use` | All items |
| `badutils.preset.<id>` | One director preset + its item |
| `badutils.explosion.<id>` | One explosion preset + its item |
| `badutils.scene.<id>` | One scene + its item |
| `badutils.preset.*` / `badutils.explosion.*` / `badutils.scene.*` | All of that kind |
| `badutils.action.freeze.radius` / `.freeze.everyone` | Freeze-by-radius / freeze-everyone buttons |
| `badutils.action.chunk.settings` | Chunk Remover settings GUI |
| `badutils.action.explosion.undo` | Undo explosions |
| `badutils.action.scene.run` | Run scenes (plus each scene's own node) |
| `badutils.action.mob.groups` / `.mob.formations` / `.mob.poses` | Mob groups / formations / poses |
| `badutils.command.give` / `.reload` / `.toggle` / `.undo` / `.undo-explosion` / `.list` / `.frozen` | That one `/bu` subcommand without full admin |
| `badutils.admin` | Everything, incl. editing presets/scenes and settings |

**Preset console commands are permission-checked.** A preset's command
runs as console, so by default (`director.require-command-permission:
true`) the player *triggering* the preset must personally hold each
command's own permission node, or that command is skipped (the rest of
the preset still runs). Unknown commands and commands with no
permission node are denied for non-op/non-admin executors. So giving
someone a preset item does **not** grant the commands inside it — grant
the command's own node if you want it to fire for them. Multiple
commands can be separated with `;` or newlines; each is checked
individually. This also applies to scenes and test-run buttons.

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

- Items have custom model data (2001–2007, preset items 2100/2200,
  scene items 2300) if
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
