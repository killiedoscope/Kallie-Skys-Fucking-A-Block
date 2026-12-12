# Major expansion audit

The clean Java 21 Gradle baseline passed before expansion changes. The
first commit records the existing Core module and workflow. The mod compiles
against NeoForge 21.1.265. Packwiz and the existing KSFAB Development
instance both specify Minecraft 1.21.1 and NeoForge 21.1.268.

All 88 indexed Packwiz mod filenames were present in the development
instance. The index hash matches pack.toml. The 89th installed JAR is Core,
staged locally. Packwiz currently has no Core download entry. Publishing and
remote deployment require a separate release step.

| Subsystem | Baseline observation |
| --- | --- |
| Difficulty | Five client controls and server commands, difficulty state in versioned world SavedData, UUID overrides and island tier lookup. Spawning and protection coverage remains incomplete. |
| Island adapters | Skyblock Builder and OPAC are compile-only integrations. Installed revisions are 21.1.39 and 0.34.1. Solo allocation exists. Legacy shared membership and mod interactions still need testing. |
| Combat | Joined mobs retain a tier snapshot. Mutation flags are entity data. Demolitionist geometry and protected claims still need live coverage. |
| Death and handbook | Always-on survival void penalties and recovery by player-persisted data. The handbook binds owner and serial. Curios and crash recovery remain open. |
| Quests | Same-player claimed flags and inventory rewards, network requests and claims checked server-side, and separate list and map views. Identified partial-catalogue replacement when the vanilla loader skipped bad JSON. |
| Coffee | Item chain and creative tab, native GUI and persistent machine. External automation and production playthrough need testing. |
| Discord and vanish | Signed local bridge and standalone examples, no live guild connection in this workspace. Vanilla two-client visibility tests predate the expansion. |
| Atmosphere | Personal atmosphere was previously removed from scope. The baseline contains no personal atmosphere implementation. |
| Release validation | No representative 50-player benchmark and no new remote publication. |

No optional partners were added to the modpack for the first quest expansion.
The installed Immersive Engineering 12.4.2-194, Functional Storage 1.5.8,
Sophisticated Storage 1.6.27.2261 and Sophisticated Backpacks 3.26.26.2281
assets supplied the new objective identifiers. Ex Deorum 3.12 remains
required for the relevant geology and sieving branches.

[Installed mod coverage](MOD_COVERAGE.md)
