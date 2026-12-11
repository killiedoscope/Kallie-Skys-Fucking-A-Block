# Commands

Requires permission level 2. Use tab completion for the tier and player or
selector. The world difficulty lock blocks global changes. Administrators can
still manage personal overrides.

| Command | Effect |
| --- | --- |
| `/difficulty` | Show the KSFAB world difficulty |
| `/difficulty <tier>` | Set the world difficulty |
| `/difficulty <tier> <players>` | Assign persistent personal overrides to online targets |
| `/difficulty inspect <players>` | Inspect the effective tier and whether it comes from an override |
| `/difficulty reset <players>` | Return the targets to the global tier |

Tier IDs are `too_young_to_die`, `not_too_rough`, `hurt_me_plenty`,
`ultra_violence` and `nightmare`.

Select a tier in Create New World or use the difficulty button in single-player
Options. The padlock confirms the currently displayed tier and locks global
changes. Hardcore worlds keep the tier selected at creation. An owner with
operator permissions can lower an unlocked Nightmare world. On multiplayer
servers, Online Options displays the receiving player's effective tier.
Operators can use the command to manage global and personal difficulty.

## Zombie mutations

These commands require permission level 2 and target a single standard zombie.

| Command | Effect |
| --- | --- |
| `/ksfab mutation inspect <entity>` | Report the installed mutation |
| `/ksfab mutation assign aeronautical_engineer <entity>` | Issue the Knockback XX stick to an existing zombie |

## Island progression and administration

- `/ksfab mutation assign demolitionist <entity>` or `combined` assigns fence breaking alone or both mutations.
- `/ksfab progression <inspect|grant|reset> <player> renewable_stone` manages the geological milestone.
- `/ksfab handbook <issue|inspect|revoke> <player>` manages a connected player's current copy. Issuing a new copy invalidates the old one.
- `/ksfab debug player <player>` shows difficulty and milestone state. `/ksfab debug island <player>` resolves ownership at the player's location.
- `/ksfab event inspect <player>` shows active events. `/ksfab event <start|stop> <event> <player>` manages an incident for an eligible Nightmare player.

## Vanish

Level 2 operators can run `/vanish`, `/vanish on`, `/vanish off`, or
`/vanish status`. Vanish uses spectator movement and restores the original
game mode when cleared. It persists across reconnects. Public chat is disabled
while vanished. Vanilla entity tracking, tab, ordinary `/list`, server-list
status, and vanilla join/leave announcements are filtered. Administrator
selectors and other authoritative server tools retain access. Third-party maps,
mod-specific announcements and commands that broadcast player names can expose
an operator's presence.

## Employee statistics

- /employee-stats shows your measured counters.
- /ksfab stats &lt;player&gt; lets operators inspect a connected employee.

### Employee ranks

- `/ksfab rank inspect <player>` reads an online employee's current title and recent promotions or manual changes.
- `/ksfab rank assign <player> <rank>` applies a cosmetic override. Choose `automatic` to resume the stored progression title. `management` requires an explicit operator assignment.
- `/employee-stats` and the handbook Profile show the effective title. Ordinary ranks never change command permissions.

### Management correspondence

Open the authorised Employee Handbook and choose **Profile → Mail**. Messages
are paginated one at a time. Use **Mark as read** to update the delivery status.

- `/ksfab mail send <recipient> "<subject>" <body>` stores a personal notice.
- `/ksfab mail review <recipient> <body>` sends a performance review.
- `/ksfab mail broadcast "<subject>" <body>` sends a copy to each currently online employee.
- `/ksfab mail list <recipient>` shows retained IDs and delivery statuses.
- `/ksfab mail inspect <recipient> <id>` reads a retained message and its status.
- `/ksfab mail archive <recipient> <id>` hides a message from the employee inbox and retains it for staff inspection.

Direct delivery supports known offline profiles. Subject and body have limits
of 72 and 600 characters. Use the console for messages too long for in-game
command entry.
