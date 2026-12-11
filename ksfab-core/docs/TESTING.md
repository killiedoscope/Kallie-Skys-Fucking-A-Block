# Testing

Use a disposable world. Build with Java 21 and `./gradlew clean build`. A
dedicated-server run is available through `./gradlew runServer`. For client and
pack checks, launch the existing **KSFAB Development** instance with the JAR.

## Reproduce gameplay checks

1. As an operator, tab-complete `/difficulty`, set each of the five tiers, and
   restart the server. Check the reported tier after restart. Repeat with a
   personal override, inspect it, then reset it. Check that non-operators
   cannot use the command and that the world lock blocks global changes.
2. Summon a fresh zombie at each tier and inspect its max-health attribute.
   Expect 40, 80, 160, 320, and 320 HP. Unload and reload the chunk and
   compare current and maximum health. Verify melee and projectile damage
   with unarmoured targets and check the Wither exclusion.
3. Build spawn pads outside the shared-spawn exclusion zone with controlled
   block light and fixed distances from the player. Compare each threshold
   with a pad placed one block closer and one light level brighter. Use
   covered pads with a three-block air gap and compare them with bottom slab
   pads. Verify that spawn eggs and spawners keep their own rules.
4. Repeat the spawn and health checks in the full modpack, including with
   Lithium and Apotheosis enabled. Test Skyblock Builder islands before
   validating any island-specific feature.
5. Assign Aeronautical Engineer to a tagged zombie using
   `/ksfab mutation assign aeronautical_engineer @e[tag=ksfab_test,limit=1]`.
   Inspect the main-hand item for Knockback 20. Restart with the zombie in a
   force-loaded chunk and confirm the mutation still appears in
   `/ksfab mutation inspect`. Kill it with and without Looting and check the
   drops for sticks. Test natural rolls separately by setting one tier to 1 and
   comparing zombies spawned naturally, by egg, and by command.

## Acceptance checks for pending features

| Area | Procedure once implemented |
| --- | --- |
| Islands and geology | Create islands for two players. Establish renewable stone for one player and restart. Verify only that player's eligible kills stop dropping pebbles, including with the documented automated-kill attribution. Visit one island as the other player and check the host's mob tier. |
| Demolitionist | Spawn an assigned zombie behind wooden fencing beside a protected boundary. Check visible breaking progress and cooldown. Verify protected blocks and machines survive. Repeat with both mutations assigned. |
| Quests | Load both default chapters. Test prerequisites and objective progress. Attempt simultaneous and repeated reward claims. Load malformed JSON and verify the active quest set survives. Test a player-only reward override. |
| Handbook | Join twice, including once with a full inventory. Try opening the handbook as another player. Lose it, request administrator replacement, and try the old copy. Verify progress survives replacement and protected copies survive death. |
| Void | Die over the void with mixed stacks and recently crafted equipment. Compare the incident report with item loss and recovery. Repeat with a full inventory, reconnect during recovery, and verify ordinary death handling. |
| Administration | Check authorization with two accounts. Apply and clear troll effects. Verify vanish entry and restoration from another client. Check the audit log. |
| Coffee | Process valid inputs, observe fluid and energy usage, and exercise automation. Restart mid-cycle. Verify the resulting item, effects and advancements. |
| Discord | Exercise authentication, replay rejection, action validation, authorized execution and normal server operation while the bot is offline. |
| Production capacity | Run the full pack with 50 concurrent players on a 12 GB dedicated server. Measure tick times and memory under island generation, hostile spawning, combat and restarts. |

## Results for the 0.1.0 development build

- Java 21 `./gradlew clean build` passed. The Gradle test task had no test sources.
- A scripted loopback console check ran against the NeoForge 21.1.265 dedicated
  development server twice. The server started and stopped cleanly. It accepted
  the custom difficulty and rejected the vanilla `hard` argument. Nightmare
  persisted through restart.
- A fresh Ultra-Violence zombie had 320 current and maximum HP. Its 320 max HP
  survived restart without a duplicate modifier. An attributed 1-point damage
  command reduced an unarmoured pig from 10 to 2 HP.
- Administrator assignment put a Knockback 20 stick in the zombie's main hand.
  The mutation persisted through restart. Killing it after forcing a guaranteed
  equipment drop produced no stick item.
- Live players, natural spawn thresholds, natural mutation rates, the full
  Prism pack, production server packaging, and multiplayer capacity remain
  unverified. The JAR was staged in **KSFAB Development** for its next launch.

## Difficulty menu follow-up

- `./gradlew clean build` and the dedicated server restart and combat checks
  passed after adding the difficulty payloads and client mixins.
- An isolated NeoForge 21.1.265 client showed the five-tier picker and
  Nightmare warning. A disposable world created with Hurt Me Plenty reported
  it in Options. Changing to Ultra-Violence and confirming the padlock
  disabled the button and caused `/difficulty nightmare` to report that the
  world was locked. Saved data contained Ultra-Violence and backing vanilla
  Hard, with the lock enabled.
- The updated JAR also loaded in the existing KSFAB Development Prism
  instance on NeoForge 21.1.268. Dedicated multiplayer Online Options and
  personal override display were not exercised end to end.

## Island, progression, administration and coffee follow-up

- A disposable integrated world on NeoForge 21.1.265 used the installed
  Skyblock Builder, LibX, Ex Deorum, and Open Parties and Claims versions.
  A first login provisioned a solo island. The player reached it after the
  login handlers. On reopening the world, island diagnostics resolved the
  owned island. A new zombie used the owner's Ultra-Violence tier and had
  320 max HP while the global tier remained at its default.
- The physical handbook opened the chapter browser. An acknowledgement
  persisted through ordinary death, and the handbook reopened after respawn.
  Combined mutation assignment and inspection showed both mutations.
- An opt-in Ultra-Violence void death returned the handbook and survivors.
  The incident report recorded 12 units retained and 7 destroyed, which
  included 6 of the 16 dirt in the test. Full-inventory recovery, Curios,
  reload during recovery, and process failure remain untested.
- Structural Disagreement could be started and inspected. It persisted
  alongside Aeronautical Convention when the world reopened.
- A fence remained in the first live chase test. The targeting code now
  checks the obstruction toward the zombie's target. Retest real destruction
  and OPAC exclusions on that path before server rollout.
- Dirt-sieve recipe loading removed the twelve Ex Deorum dirt-to-stone-pebble
  recipes. Live generator milestone proof and automated mob-kill attribution
  need dedicated multiplayer tests.
- The final Java 21 build passed. A dedicated development server with the
  four integration mods started twice. It retained Nightmare, the 320 HP
  zombie and the assigned mutation across restart. The Knockback stick
  remained excluded when forced equipment drops were enabled.
- A coffee machine supplied with 1,000 FE and 1,000 mB of water, ground
  coffee and an empty pot produced a Fresh Pot. It ended with 0 FE and
  750 mB of water and retained the finished pot across restart. External
  automation ports and the caffeinated effect still need play testing.
- OPAC logged a warning about a client widget mixin during dedicated
  startup. Both runs reached the command console and shut down.

## Vanish, coffee menu and Discord follow-up

- `./gradlew clean build` passed with Java 21.
- Two local NeoForge 21.1.265 clients joined a dedicated server. A non-operator
  saw the administrator disappear from rendering, tab, ordinary `/list` and
  server status. The administrator disconnected and rejoined while hidden
  without normal join or leave messages on the observer. Clearing vanish
  restored Creative, entity rendering and tab. The non-operator could not
  use the command. Third-party visibility and full-pack multiplayer remain
  unverified.
- The non-operator loaded both coffee inputs using shift-click, watched
  progress, saw the outputs and resource meters update, then shift-clicked
  the Fresh Pot out. Brewing consumed 250 mB and 1,000 FE.
- The dedicated bridge accepted a signed status request and rejected replay,
  expired timestamp, bad signature, disallowed actor and unknown operation.
  An allowed actor inspected a connected player, applied Ultra-Violence,
  issued handbook copy 2 and read the incident summary. An offline lookup
  returned 404. The Python Discord guild example was syntax-checked and
  has not been linked to a live bot or guild.

## Quest and progression priorities

- Java 21 clean build passed. The disposable modded client opened both
  handbook chapters, panned across the prerequisite map, and unlocked
  the second quest after acknowledging the first.
- The KSFAB Coffee creative tab displayed the machine and all five items.
- Rock Bottom appeared in global chat when a test player obtained a pebble.
- A disposable test configuration still contained the previous false void
  toggle before launch. A survival void death applied the configured penalty,
  returned survivors and the handbook, and produced a new incident report.

## Major expansion quest slice

- The clean baseline and expansion Java 21 builds passed.
- All six content validator tests passed. The installed-JAR cross-check
  confirmed all new item model and advancement resource identifiers.
- A dedicated NeoForge 21.1.265 development run with Immersive Engineering,
  Ex Deorum, Functional Storage, Sophisticated Storage, Sophisticated Backpacks,
  Sophisticated Core and Titanium loaded 75 quests across four chapters.
- A disposable datapack replaced Chapter III with malformed JSON. Reload
  logged the failing file, retained the active catalogue and made the
  administrator validation command report the error. Disabling the fixture
  restored a clean 75-quest validation result.
- Actual formation triggers are defined by the installed IE assets; a full
  survival playthrough and production automation proof remain open.

## Employee statistics

- A disposable integrated-server save with an existing player initially
  reported no measured statistics. Issuing a handbook replacement, earning
  its displayed advancement and dying once recorded one of each.
- Both the player command and the administrator lookup returned the measured
  counters. Saving and quitting persisted all three as long values in the
  save data.

## Chapter V production and dispatch

- Java 21 clean build and the six quest validator tests passed. Installed-JAR
  validation resolved every Industrial Foregoing and LaserIO item objective.
- The existing KSFAB Development Prism instance on NeoForge 21.1.268 loaded
  85 valid quests in five chapters. A disposable copy of a save opened
  Chapter V in the handbook and claimed the opening objectives in order.
- In the final JAR smoke test, a Fluid Extractor drew latex from an oak log.
  A Latex Processing Unit with fixture-supplied FE, water and latex produced
  four Dry Rubber. A furnace smelted the rubber into four Plastic.
- One Laser Node with matching-channel Extract and Insert Item Cards moved
  two batches of two Plastic between chests. The server checked that the
  source emptied and all four reached the destination. The dispatch
  acknowledgement then showed as claimed in the handbook. The run used
  a creative test fixture.
- The disposable save contained all ten claimed Chapter V objectives after
  the pause save. The client stalled during disconnect and was closed
  after the save was written.

## Ten-chapter catalogue and handbook profile

- Java 21 clean build and all six content-validator tests passed.
  Installed-JAR validation resolved all new item objectives. This checks the
  content references and graph, with survival acquisition routes still open.
- A fresh local dedicated probe on NeoForge 21.1.268 loaded the 80 Packwiz
  server-side artifacts and Core, generated a Skyblock spawn, and validated
  283 active quests across 10 chapters.
- The existing KSFAB Development client joined the dedicated probe and opened
  the updated handbook, reached Chapter X, and received the Profile action.
  Console commands assigned Management and restored the automatic title.
  The saved player data retained the earned title and both history entries.
- The test client later disconnected with a flying-disabled message. The Profile
  action and incident archive still need a complete in-game interaction test.
  The probe was saved and shut down.

## Responsive quest map

- Java 21 build passed. Layout math checked three complete node rows at
  640×360 (GUI scale 2), five at 854×480 (2), 1280×720 (3) and 1920×1080 (4),
  and seven at 2560×1440 (4), where the quest graph has that many rows.
- The scaled drawing and click transforms were checked at multiple pan
  offsets. The build was staged in the existing KSFAB Development profile.

## Industrial and technical advancements

- Java 21 build and all six content validator tests passed. The installed-JAR
  asset check resolved the new advancement icons in KSFAB Development.
- The full dedicated probe booted and validated 283 quests. The ten new
  placement and acquisition triggers still need in-game unlock checks.

## Management correspondence

- Java 21 build and content validation tests passed. The dedicated full-pack
  probe booted on NeoForge 21.1.268.
- Console tests stored a notice and a performance review for a known offline
  profile, inspected the notice, archived the review, and confirmed that
  inspecting the same message ID under another recipient found no record.
  An empty-server broadcast delivered to zero employees. After a restart,
  the server listed all three retained messages with their expected statuses.
- The JAR was staged in KSFAB Development. Prism's component metadata failure
  prevented checking the inbox and mark-as-read interaction in the client.

## Discord presence and chat ranks

- The Java 21 build and six content-validator tests passed. The full dedicated
  probe booted on NeoForge 21.1.268 and loaded 283 quests.
- The Java IPC implementation completed a live handshake with desktop Discord
  using the KSFAB Application ID. Discord acknowledged the test activity with
  both the expected title and state.
- The rank prefix is applied to the chat sender component. A player-to-player
  chat exchange with the updated JAR remains to be tested in-game.
