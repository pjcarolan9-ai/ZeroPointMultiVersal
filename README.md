# The Zero Point Universe - Phase 1 (0.1.0)
Minecraft Java 1.20.1, Forge 47.2.0 or newer. **Not yet compiled or run.**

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
