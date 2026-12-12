# Configuration

Hostile scaling is enabled by default. NeoForge writes
`ksfab_core-server.toml` under the world's `serverconfig` directory. The
`hostileScaling` section has an `enabled` switch and lists of fully
qualified entity IDs. An empty allowlist includes the monster category.
The deny list takes priority and defaults to the Wither and Ender Dragon.

New worlds take the tier selected in the world creation menu. Existing worlds
start at **I'm Too Young to Die** when they have no KSFAB difficulty record. The server uses vanilla Hard internally. Existing world
locks remain in effect for changes to the global KSFAB tier. New tier selections
and UUID overrides are stored in the overworld's `data/ksfab_difficulty.dat`.
An existing mob gets a tier when it first loads with scaling enabled. Mobs with
saved snapshots retain their tiers through reloads and global changes.

Spawn and combat difficulty use the resolved island owner’s tier and fall back
to the global tier in other locations. Entity types using the common
vanilla monster placement rule get the configured natural-spawn block-light
threshold. Types with bespoke placement rules keep those rules. Shared world
spawn protection, vanilla mob caps, spawn surfaces, and obstruction tests still apply.

**Nightmare difficulty has not been personally playtested by the developer, citing a fundamental disagreement with its design philosophy.**

**The developer is also responsible for its design philosophy.**

## Aeronautical Engineer

The world's `serverconfig/ksfab_core-mutations.toml` stores the natural-roll
chances as fractions between 0 and 1. The initial chances are 1%, 2%, 5%, 10%
and 10% in tier order. Set a chance to zero to disable new natural rolls at
that tier. Administrator assignments work independently of those probabilities.

## Island ownership, mutations and geology

On Skyblock Builder worlds, the first login queues personal island allocation
after the pack's login handlers. The lookup covers a square extending up to 512
blocks in each horizontal direction from the island centre, or just under half
the configured island spacing if smaller. A shared, overlapping, or unknown
location falls back to the world tier. Legacy shared teams require administrator
review. The mod uses Skyblock Builder's saved membership and island positions.

Demolitionist respects the mob-griefing rule and hooks, the world border, and
the island boundary. Blocks with block entities are excluded. Open Parties and
Claims claims are excluded. To adjust eligible blocks, override
`ksfab_core:demolition_barriers`. Configure each tier's probability and the
cooldown in `ksfab_core-mutations.toml`.

`ksfab_core-geology.toml` sets the amount of Ex Deorum stone pebbles per
eligible death. The entity tag `ksfab_core:pebble_sources` controls types.
Kills on a known island use its owner. Outside one, only an attributed player
kill gets drops. The milestone requires the owner to mine two lava/water
cobblestone formations at the same outlet within 60 seconds with a suitable
tool. The existing Ex Deorum four-pebble recipe is reused. Dirt sieve stone
pebble recipes from Ex Deorum 3.12 are suppressed.

## Void recovery and Nightmare

Void penalties always run on survival void deaths. Existing `enabled` entries are obsolete.
Configurable baseline loss fractions in `ksfab_core-void.toml` are 10%, 15%, 25%, 40% and 55%. Modes are partial stack, full slot, hybrid,
and catastrophic. Recent crafting metadata is applied to non-stackable
items observed by the player crafting event. The inventory tag
`ksfab_core:void_protected` protects items from destruction. Recovery keeps
undelivered items in the player save and retries when space is available.

`ksfab_core-nightmare.toml` configures event weights, durations and cooldown.
Structural Disagreement and Aeronautical Convention double their respective
mutation chances. Natural Selection doubles both and raises void loss
weighting. Suspicious Tranquillity suppresses some natural monster placements.
Economic Recession reduces pebble yields and Administrative Error lowers
void loss weighting.

## Coffee

The coffee machine accepts ground coffee and empty pots by right click or
an item handler. Add water with a water bucket or a fluid handler. Supply
energy through a NeoForge Energy capability. Right click with an empty hand
to take the finished pot or see machine status. The machine stores water,
energy, items, and progress. Default brew cost is 250 mB and 1000 FE over
100 ticks. These settings are in `ksfab_core-coffee.toml`.

The Coffee Machine opens its inventory and status screen on right click.
Shift-click transfers ingredients in and the brewed pot out. Right-click
bucket filling and the existing item, fluid and energy capabilities remain
available.

The **KSFAB Coffee** creative tab lists the coffee ingredients, pots, and machine.
In survival, use **Coffee Supplies** in Chapter II, sieve dirt with a string
mesh, or craft Coffee Beans from cocoa beans.

KSFAB advancement announcements follow the vanilla `announceAdvancements` game rule.

## Employee ranks

`ksfab_core-ranks.toml` defines the quest IDs needed together for each
configurable automatic promotion. Empty lists disable automatic qualification.
The first title is Unpaid Intern and renewable cobblestone qualifies for
Probationary Employee. Nuclear Liability and Executive Liability default to
manual assignment until operation and whole-pack completion proof exist.
Earned ranks persist, and operator overrides and their removal are audited.

## Management mail

`ksfab_core-mail.toml` controls `messagesPerEmployee`, from 1 to 32, with a
default of 24. Each world keeps mail in `data/ksfab_management_mail.dat`.
Archived mail counts toward retention. Delivery removes the oldest records
after the mailbox exceeds the configured limit.

The ranks config also exposes `showInChat` and `chatRankColor`. The
prefix decorates the sender's display name in ordinary player chat.
Private messages, announcements and command output keep their own formatting.

## Vanish and Rich Presence

The server-side `ksfab_core-vanish.toml` controls pickup, push collision,
block triggers, new hostile targeting, and vanilla nearest-player spawn
checks. See [Administrative vanish](VANISH.md) for compatibility limits.

The client-side `ksfab_core-presence.toml` controls Discord publication,
the private vanish HUD, the activity timer, public links and privacy.
See [Discord Rich Presence](RICH_PRESENCE.md) for defaults and artwork.
