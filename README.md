# The Zero Point Universe - 0.2.0
Minecraft Java 1.20.1, Forge 47.2.0 or newer. **This update has not been compiled or run.**

## Build the JAR
- GitHub: put this folder's contents in a repository (including `.github`), open Actions, run `build`,
  download `zeropoint-jar`. If the upload contains `-sources` or similar extras, use the main jar.
- Local: JDK 17 and Gradle 8.8, then `gradle build`. JAR appears in `build/libs/`.

Install: Forge 1.20.1, then drop the JAR into `.minecraft/mods`. No other dependencies.

## Try it
Creative inventory > "The Zero Point Universe" tab. Hold the Zero Point Scepter, face open ground, right-click.
The event lasts 30 seconds and does not damage the world. 40 second cooldown.
Bare Scepter recipe: top row gold, amethyst shard, gold; blaze rod in the centre and bottom centre.

## Implemented (untested)
Seven items with 3D models (crystals physically on the scepters), creative tab, bare scepter recipe,
black hole event: nebula sky, stars, sphere, accretion disc, halo, rune circles, infall streams, ground sigil,
block debris, beam, shockwave, rift sphere, flash, camera shake, fog tint.

## Limitations
- Sounds are vanilla placeholders. Textures are simple generated ones; no animated textures or casting animation.
- No true gravitational lensing or terrain curling (needs custom shaders). Debris is a visual copy of blocks.
- Shards and the Three-Crystal Scepter have no abilities yet.
- Shader packs may render the effect differently.

## Remaining
Compass and intro; portal structure; forging station; abilities and selector; portal activation; dimension
and structures; new resources; Grimoire and quest; Zero Point Shard sequence; final forging; rewrite
transition; Ascension menu and powers; saved progression; custom sounds.

## New in 0.2.0
Wooden scepters, three crystals that interlock into one gem, new shard models, curling land, sky light bands,
rune circles, corona filaments, sparks, lens flare and a sunburst climax. Curled land is a coarse copy of the
terrain (needs about 8+ chunks render distance) and there is still no true light distortion.

## New in 0.6.0
- Painted nebula, textured accretion disc, halo and rune circles.
- Zero Point Scepter right-click: a small black hole that pulls in and damages creatures (4s cooldown).
  Creative + sneak + right-click previews the End Rewriting (it will be tied to the finale later).
- New worlds or first join: compass introduction. The compass leads to the ancient portal site, about 350
  blocks from spawn. The mod builds it once per world as you get close; it clears a 34-block radius.
  The portal is dormant until the activation step is made. Test in a fresh world.

## Changes in 0.7.0
- Curled water uses Minecraft's animated water in the biome colour.
- Six-sided nebula skybox replaces the sky during the event (clouds are hidden, then restored).
- Scepters have no powers until the ability step (this replaces the right-click notes above).
- Preview the finale with /zeropoint rewrite (cheats enabled).

## New in 0.8.0
- After you reach the gate, the compass leads to three shrines 110 blocks around it:
  Ember (three waves of creatures), Rift (climb the floating steps, touch the altar), Genesis (light the stones
  shortest pillar to tallest). Shrines are built once, as you approach, and clear a 12-block radius.
- Arcane Forge: gold, amethyst block, gold / obsidian in the centre / three obsidian. Right-click it with a
  Bare Scepter and the three shards. Take the result with an empty hand.
- /zeropoint shrines lists the shrine positions.

## 0.8.1
The curling land and flying debris in the event are copies of your real blocks, with textures and biome colours.

## New in 0.9.0 (replaces the 0.8 shrine instructions)
- No trials: take an essence from the heart of each sanctum, then forge it into a shard on the Arcane Forge.
  Ember: essence, blaze rod, magma cream, diamond. Rift: essence, ender pearl, lapis block, diamond.
  Genesis: essence, emerald block, golden apple, diamond. Then Bare Scepter and the three shards.
- Sanctums are 600 blocks from the gate: Ember Caldera, Shattered Observatory, World Tree.
- Rebuilt Great Gate (an Arcane Forge stands on its plaza) and new custom block models. Use a new world.

## New in 0.10.0
- Each shard works on its own. Ember: blast. Rift: short teleport (sneak: reveal creatures).
  Genesis: temporary platform, under you when looking down or falling (sneak: heal).
- Three-Crystal and Zero Point scepters: the same powers, stronger and faster. R switches between them.
- Wake the Great Gate: with a scepter, aim into the ring from within 70 blocks and right-click.
  The portal stays open after restarts. Travelling through it comes with the dimension step.

## New in 0.11.0
- Walk into the awakened portal to reach the Zero Point Universe: endless floating islands, glowing lakes,
  reeds, star trees, crystals and drifting rocks under a new sky.
- Landing sanctuary with the gate home; a domed library to the east (x 230, z 40) and a ringed temple to the
  south-west (x -190, z 160). They build as you approach. Falling into the void returns you to the sanctuary.
- /zeropoint universe travels there directly (cheats). Minecraft may warn about experimental settings.

## New in 0.12.0
Aurora, shooting stars and a great circle in the sky; drifting wisps; light pillars and rune circles over the
landmarks; giant lumen mushrooms, vines of light, ruins with Memory Stones (right-click to read), and arches and
guardian statues at the sanctuary. Ruins and mushrooms only appear in newly explored areas.
