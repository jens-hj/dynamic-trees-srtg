# Dynamic Trees – SRTG

Development build 0.1.1 for Minecraft 1.21.1 on NeoForge 21.1.268. Install SRTG 1.0.1 and Dynamic Trees 1.7.2 on both sides.

Sable Trees 0.6.0 is a compile dependency and optional at runtime. The notch integration uses the original branch stored by Sable Trees. To inspect baked geometry and textures, run `./gradlew runClient -Pintegration -PcutClient` inside the Nix shell with a display and Sable 2.0.6 available.

Adds Dynamic Trees seeds, saplings, branches and foliage for 60 woody SRTG species. Saguaro stays unchanged. New SRTG chunks are checked for matching natural trees while loaded. Ambiguous trees are left in place. Use `/srtgtrees` as an operator to see session counts.

The original tree templates and foliage models come from the installed SRTG dependency. Dynamic Trees controls growth and wood volumes. Converted trees bridge some diagonal gaps with connected branches. Natural decay and growth can change their shape. The existing Sable Trees DT Compat and Domino Trees mods are optional and need separate gameplay testing.

Only try this in a disposable world. Removing the mod removes its registered tree blocks. Existing forests are not migrated.

## Development

Build with `nix develop -c ./gradlew build`. Dependencies default to the Engineering 2 profile. Supply `-PinstalledMods=/absolute/path/to/mods` for another directory. The source JARs are never redistributed.

Use `nix develop -c ./gradlew runGameTestServer -Pintegration` in a disposable checkout. Check for the required tests passing in the server log. The Gradle task alone can succeed after a failed server start. Integration classes are excluded from normal builds.

## Manual checks before release

Use fresh Smooth and Blocky worlds on the same seed with Far View enabled. Compare Highland Glens, Lake Country, Redwood Coast, Dolomites, Everglades and Mediterranean Coast with an unmodified control. Check a save and reload and a dedicated server reconnect. Record conversion rates per species. Check seed drops, growth to maturity, saw harvesting, Sable felling and Domino chains.

## Release visibility

Preview with `python scripts/modrinth.py` inside the Nix shell. After verification and release authorization, use `--create-draft` for the first project creation. It requests unlisted visibility immediately. Use `./gradlew modrinth -Prelease -PmodrinthDryRun` for a preview. Real uploads require the visibility check. Verify the project remains unlisted before submitting for review.

## Combined server checks

After building the sibling streams project, add `-PfullStack` to the integration test command to include the water mod, Streams Reflowing, Sable, both Sable Trees add-ons, Domino Trees, Far View and Create. The procedural test uses a local block sample when available. It otherwise builds a small synthetic tree.

Shared foliage and bark make some species hard to distinguish. The procedural matcher uses connected branches, dominant foliage and template heights as an approximation. It skips exact ties. The current build does not provide pixel-perfect diagonal rendering, a full reconstruction of every native tree or verified 99% conversion coverage.
