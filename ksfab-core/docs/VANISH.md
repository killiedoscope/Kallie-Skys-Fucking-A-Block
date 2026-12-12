# Administrative vanish

Vanish is a server-owned state independent of game mode. Use Creative for
building while hidden. `/vanish on` and `/vanish off` preserve the current
mode. Ordinary `/gamemode` changes preserve vanish. The old spectator-based
save marker migrates on login and retains the player's actual saved game mode.

Level 2 operators can toggle with `/vanish`, inspect their own state with
`/vanish status`, or inspect the online hidden list with `/vanish list`.
The `creative`, `spectator`, and `survival` variants explicitly request that
mode and enable vanish. `/vanish profile administrative` enables normal world
interaction. `/vanish profile observation` blocks ordinary clicks, item use,
entity attack, and pickup. Both profile commands enable vanish. Spectators
retain vanilla spectator restrictions.

The default server policy prevents vanilla player pushing, pressure plate
and tripwire activation, accidental item and experience pickup, new hostile
targets through NeoForge's target event, and counting a vanished player as
the nearest player in vanilla natural spawn attempts. The vanish server config
exposes switches for each behaviour. Observation always blocks pickup.
Existing targets and mobs using custom targeting, modded spawn bookkeeping,
custom triggers, fake players, and interfaces with their own server actions
need integration-specific testing. The server still tracks chunks so admins
can operate normally in those chunks.

Recipient filtering removes the hidden player from vanilla entity tracking,
tab, server status, ordinary lists, and ordinary join, leave, chat and death
broadcasts. The private HUD is optional. The status is sent only to its owner
and is available to authenticated, authorised Discord employee inspection.
An operator can deliberately reveal activity through visible world changes,
container animations, block sounds, messages, or other mod behaviour. General
command selectors and server-side moderation access remain authoritative.

JourneyMap markers, modded announcements and cosmetics with independent
packets, Jade, OPAC, and Skyblock Builder automation have no special hooks.
Their independent broadcasts and actions require validation before relying on
concealment with those integrations.
