# Implementation status

This is a development build. See [Testing](TESTING.md) for what was exercised.

| Area | Status | Scope |
| --- | --- | --- |
| Build foundation | Implemented | Java 21, Gradle Wrapper, NeoForge 21.1.265, GitHub Actions build and upload |
| Difficulty and combat | Partially tested | Five UI tiers, commands and UUID overrides, locks, hostile health and damage snapshots, and island-owner tier lookup. Dedicated multiplayer UI has limited coverage |
| Natural spawning | Implemented, gameplay verification pending | Natural candidate distance and ordinary monster placement light. Bespoke mod spawn predicates and full-pack spawn thresholds need validation |
| Mutations | Partially tested | Configurable independent Aeronautical Engineer and Demolitionist rolls. Combined administrative assignment. Barrier destruction respects island ownership, mob-griefing and OPAC claims. Live fence and protection regression coverage is pending |
| Islands | Partially implemented | Skyblock Builder solo allocation and island index. Invitations, join requests and leaving are restricted. Legacy shared teams require explicit administrator migration |
| Geology | Partially implemented | Ex Deorum pebble drops and recipe integration, lava/water generator proof, persistent milestone and administrator controls. Modded generator recognition and transaction-level mining tests remain open |
| Handbook | Partially tested | Custom UUID-bound item, first-join issuance, queued delivery when inventory is full, online issue/inspect/revoke and ordinary-death retention. Offline replacement commands and access audit review remain open |
| Quests | Partially implemented | Ten JSON chapters and 283 bundled quests, a display-scaled pannable prerequisite map and scrollable list, obtain/craft/kill/acknowledge/milestone/advancement tracking, and one inventory item reward per quest. Online item reward overrides are available. Chapter artwork, advanced objectives/rewards, offline tooling, and playthrough coverage remain open |
| Void and incident reports | Enabled for survival void deaths | Inventory loss and recovery modes, personal tiers, protected items and written reports. Curios, report statistics, full-inventory, disconnect and crash cases need coverage |
| Nightmare events | Partially implemented | Saved, weighted player schedules, two concurrent events per player, and six events. Population-cap increase, full starter inventory policy and scheduler validation remain open |
| Administration | Partially implemented | Player and location diagnostics and audit entries for implemented administrative actions. Troll commands and advanced diagnostics remain open |
| Advancements | Partially implemented | Native resources and triggers for nearby natural spawns, aviation, combined-mutation kills, Nightmare, geology, and handbook replacement. Remaining specification advancements are open |
| Coffee | Partially tested | Native menu for ingredients, output, progress, water and FE. Brewing and menu shift-click verified. External automation regression testing remains open |
| Discord | Partially tested | Disabled-by-default signed loopback bridge and guild-only Python example. Local authorization, replay protection and online-player operations verified. Client Rich Presence integrates with local Discord, with configurable activity and vanish privacy. Live bot deployment and offline queues remain open |
| Vanish | Gamemode-independent | Creative administration and passive observation profiles, private HUD, hidden player tracking and tab filtering. See [validation](TESTING.md) for current coverage. Independent mod-specific broadcasts remain unverified |
| Full modpack and production capacity | Dedicated startup tested | The 80 server-side policy-selected mods and Core booted on NeoForge 21.1.268 with a Skyblock start. Production hosting and 50 concurrent players on 12 GB remain unverified |

The source tree is in `ksfab-core/` inside the existing KSFAB modpack repository.


## Major expansion ledger

| Phase | Status | Evidence and next unit |
| --- | --- | --- |
| A · Audit and stabilisation | Baseline build verified | Packwiz index and Prism mod filenames agree; Core is installed separately. See [Expansion audit](EXPANSION_AUDIT.md). Remaining regression work includes spawn thresholds, protection and 50-player testing. |
| B · Shared infrastructure | In progress | Quest reload now rejects invalid catalogues as a unit, and administrator validation and CI content checks are present. Versioned employee statistics record ten fixed counters. Machine, production and island telemetry still need event contracts. |
| C · Quest expansion | Partially implemented and runtime loaded | All ten chapters have content. Chapter V has 38 quests and Chapters VI–X have 28, 32, 24, 44 and 42. Automated operation proof and pack survival checks remain open. Chapter VII and VIII are under their target counts. |
| D · Advancement expansion | In progress | Twenty KSFAB advancements. New milestones detect actual block placement or item acquisition. Chapter III consumes IE's native achievement triggers. |
| E · Difficulty and environmental systems | Deferred in part | Industrial hazards, powered spawn suppression and expanded Nightmare incidents are outside the current scope. |
| F · Employee experience | In progress | Player and operator statistics commands are available. Configurable cosmetic ranks and audited assignment, handbook overview and measured statistics, and a bounded void report archive are available. Management correspondence supports persisted delivery, read status, audited staff commands, a handbook inbox and promotion notices. Ranks appear in normal player chat with a configurable colour and visibility. Tab presentation, the remaining handbook pages, tip/audio framework, leaderboards and performance accounting remain open. |
| G · Custom endgame | Deferred | Awaiting additional content before questbook and JEI integration. |
| H · Discord and administration | Not started | Existing bridge retained; expanded operations, notifications and correspondence integrations remain open. |
| I · Final validation | In progress | Unit coverage for content and full-pack dedicated Skyblock startup. Multiplayer coverage, migrations and performance targets still require verification. |

[Quest catalogue](QUEST_CATALOGUE.md)
