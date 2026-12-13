# Dynamic Trees – SRTG

Experimental NeoForge 1.21.1 integration for [SRTG](https://www.curseforge.com/minecraft/mc-mods/sprezs-realistic-terrain-generator/files/10252602) 1.0.1 and [Dynamic Trees](https://modrinth.com/mod/dynamictrees) 1.7.2.

With Sable Trees 0.6.0 installed, axe cuts in native SRTG branches follow the trunk width and reveal the wood beneath the bark.

Adds Dynamic Trees seeds, saplings, branches and foliage for 60 woody SRTG species. Saguaro stays unchanged. New SRTG chunks are checked for matching natural trees while loaded. Ambiguous trees are left in place. Use `/srtgtrees` as an operator to see session counts.

The original tree templates and foliage models come from the installed SRTG dependency. Dynamic Trees controls growth and wood volumes. Converted trees bridge some diagonal gaps with connected branches. Natural decay and growth can change their shape. The existing Sable Trees DT Compat and Domino Trees mods are optional and need separate gameplay testing.

Only try this in a disposable world. Removing the mod removes its registered tree blocks. Existing forests are not migrated.
