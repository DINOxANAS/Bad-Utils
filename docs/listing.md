# BAD Utils — listing copy (Beta 0.1)

Copy-paste pack for Modrinth / Hangar. Pick the tagline you like,
the rest is ready as-is.

## Tagline options

1. **Recording tools for scripted Minecraft videos — director presets,
   chunk deletion with undo, a freeze clock, explosion presets and mob
   control, all as items.** ← recommended
2. Your SMP is scripted. Your tools shouldn't fight the script.
3. Delete chunks, freeze players, direct scenes, control mobs — every
   recording tool you need, in your hotbar.
4. The director's toolkit for Minecraft videos: presets, explosions,
   frozen actors and chunks that come back.
5. Built for civilization SMPs and scripted series. If you record it,
   this controls it.

## Modrinth summary (short description)

Recording tools for scripted videos: director presets with GUI +
MiniMessage, chunk deletion with undo, freeze clock, explosion presets
and a mob controller. Everything is an item. Paper/Purpur.

## Hangar one-liner

Director presets, chunk remover + undo, freeze clock, explosion
presets and mob control — recording tools for scripted Minecraft
videos, all as items.

## Categories / tags

- Loaders: Paper, Purpur
- Environment: Server-side (players install nothing)
- Categories: Utility, Management, Game Mechanics
- Versions: 1.20 – 26.4.1 (one JAR)

---

## Full description (Modrinth / Hangar body)

# BAD Utils

**Recording tools for scripted Minecraft videos.**

If you make civilization SMPs, scripted series or staged scenes, you
know the pain: commands in chat mid-recording, datapacks that break
every update, friends who won't stand still for the shot. BAD Utils
puts the whole director's toolkit into items you hold — right-click,
scene happens. No commands on camera, no client mods, players install
nothing.

### Director Remote

Create scene presets in a GUI and fire them with one click — for
everyone, or pick exactly who. A preset can set title, subtitle,
action bar, chat message, sounds, potion effects, time, weather,
gamemode, heal/feed, lightning, particles, teleport and even console
commands. Everything is optional; one action is enough. Full
**MiniMessage** support, so your titles can look like this:
`<gradient:red:gold><bold>BOSS FIGHT</bold></gradient>`

Presets can also be given as items — hand your protagonist the
"Episode Start" item and they trigger the scene themselves.

### Chunk Remover + Chunk Restorer

Right-click a block and its entire chunk is gone — bedrock and all.
For the "the world is ending" shot, the civilization wipe, the void
reveal. And because accidents happen on recording day, every chunk is
**snapshotted before deletion**: the Chunk Restorer brings it back
exactly as it was — builds, chest contents, sign text, mobs — even
after a server restart.

### Freeze Clock

Right-click a player or mob and only they freeze, statue-style. They
can look around, they just can't move or act. Perfect for dialogue
shots, thumbnails, and actors who keep wandering off mid-scene.
Right-click again to unfreeze.

### Explosion Remote

Left-click to explode where you aim, right-click for savable explosion
presets: radius, fuse delay, block damage, fire, entity damage,
knockback, particles, sound — each toggleable. Arm a preset, or get
it as an item and hand the detonator to whoever's playing the villain.

### Mob Controller

Right-click mobs to control them, then order them around from a GUI:
follow, stay, wander, attack, move to a point, come to you, ride,
heal, freeze, kill. Controlled mobs glow so you can spot yours —
toggle it and pick the outline colour in the GUI. Left-click a block
and they march there;
left-click a player and they attack — passive mobs included. Instant
armies, guards and background life for your scenes.

### Made to be handed out

- **Permissions for everything, op by default.** Each item has its own
  node, and *each preset has its own permission* — give a protagonist
  one preset item and nothing else. Editing presets always needs
  admin, so nobody can rewrite your scenes.
- **Items look like artifacts, not creative-menu tools.** Flavor lore
  by default, and every item's material, name, lore, glow and model
  data can be re-skinned in config to match your series. Preset items
  are customized per preset in the editor.
- **Every particle and sound is toggleable** — master switches plus
  per-feature toggles, in config, in a GUI, or by command. Clean audio
  for recording.
- `/bu` opens everything: items GUI, presets, frozen list, settings.

### Commands

| Command | What it does |
|---|---|
| `/bu` | Items GUI — click to get any item |
| `/badutils give <player> <item>` | Give an item |
| `/badutils give <player> preset <id>` | Give a preset as an item |
| `/bu undo` | Restore the last deleted chunk |
| `/bu toggle <name> [on\|off]` | Toggle particles/sounds |
| `/badutils reload` | Reload config + presets |

Aliases: `/bu`, `/badutil`. Admin commands need `badutils.admin`
(op by default).

### FAQ

**Does it work on Spigot?**
No — Paper or Purpur. MiniMessage and the GUI features need Paper.

**Do players need to install anything?**
No. Server-side only, vanilla clients join fine.

**Can I really undo a deleted chunk with builds in it?**
Yes. The chunk is snapshotted before deletion (last 10 by default),
including chest contents and mobs, and snapshots survive restarts.
Restoring overwrites whatever is in the chunk now.

**Can my friends use the items without op?**
Yes — grant the permission node for the item or preset they should
have. Everything is op-only until you say otherwise.

**Will it clash with WorldEdit?**
No. The Director Remote is a nether star, not a compass, specifically
so WorldEdit's compass teleport never hijacks it.

---

## Gallery shots to take (in order)

1. `/bu` items GUI open, all items visible — "Everything in one GUI"
2. Chunk Remover mid-sweep, half a chunk gone next to a build —
   "Delete a chunk. Then bring it back."
3. Director preset firing: big gradient title on screen —
   "One click. Whole scene."
4. Frozen player mid-jump, others moving around them —
   "Freeze anyone, statue-style"
5. Explosion preset Nuke going off at distance —
   "Savable explosion presets"
6. Mob army following / attacking — "Control any mob"
7. Preset editor GUI — "Edit everything in-game, MiniMessage included"
8. Item lore close-up in inventory — "Items that look like artifacts"

## Search keywords (for your own notes / video titles)

minecraft recording plugin, scripted smp plugin, civilization smp
tools, director plugin minecraft, chunk remover plugin, freeze player
plugin, explosion remote, mob controller plugin, paper plugin for
youtube, smp recording tools
