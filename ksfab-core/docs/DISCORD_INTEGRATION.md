# Discord integration

The bridge starts only on a dedicated server and ships disabled. It listens
on IPv4 loopback (`127.0.0.1`) and uses TCP port 27631 by default. Keep the bot
on the Minecraft host or use an authenticated private tunnel with a local
endpoint at both ends.

## Configuration

1. Start the dedicated server once to generate `ksfab_core-discord.toml`.
2. Set `enabled = true` and add the trusted Discord user IDs to
   `allowedDiscordUserIds` as quoted strings.
3. Generate a secret with `python -c 'import secrets; print(secrets.token_urlsafe(32))'`.
   Pass it to both the server and bot through `KSFAB_DISCORD_BRIDGE_SECRET`.
   A service manager's private environment file can keep it out of launch
   arguments and shell history.
4. Restart the dedicated server. Confirm the loopback listener in the server
   log. The server and mod still run if the bot is offline.

The bridge authenticates the bot, then checks the Discord actor against the
server's allowlist. A process with the shared bridge secret can impersonate
an allowed Discord actor. Keep that secret scoped to the two services.
The Discord bot token belongs only to the bot process.

## Request contract

Send a POST to `/v1/admin` with UTF-8 JSON. The body contains `actor` (Discord
user ID as a string) and `action`. Player actions also contain `target`
as the canonical Minecraft UUID. The difficulty action additionally takes
`tier`, a tier ID or `reset`.

Send `X-KSFAB-Time` as the current Unix timestamp in seconds,
`X-KSFAB-Nonce` as 32 lowercase random hex characters, and
`X-KSFAB-Signature` as lowercase hexadecimal HMAC-SHA256. The signed bytes are
`POST\n/v1/admin\n<timestamp>\n<nonce>\n` followed by the exact request body.
Use Unix timestamps within 30 seconds of the server clock. Successful
authentication reserves the nonce in memory for the replay window.
The listener bounds request size, concurrency and request rate. A timeout
can occur after the server starts applying an operation. Inspect state before
retrying a mutating request.

| Action | Result |
| --- | --- |
| `server.status` | Visible online count, capacity and global difficulty |
| `employee.inspect` | Effective tier, override flag, stone milestone and measured employee counters |
| `employee.difficulty` | Set or reset a personal tier |
| `employee.incidents` | Latest recorded void loss summary and total |
| `handbook.issue` | Issue a replacement and return its copy number |

Player actions require an online target. Offline queues and proactive notifications remain open. Mutating actions are attributed to the
allowed Discord actor in the Minecraft server log.

## Example clients

`examples/discord_bridge.py` uses Python's standard library and can be
called from an existing bot or used as a CLI. `examples/beep_boop_ksfab.py`
uses discord.py and registers the example commands in
`KSFAB_DISCORD_GUILD_ID`. Install discord.py in the bot's environment and
provide `DISCORD_BOT_TOKEN` there. Calling the example registers commands
in that Discord guild. Replies are ephemeral.

## Client Rich Presence

The client publishes **Playing KSFAB** and the current menu, singleplayer
or multiplayer state to the player's local desktop Discord over IPC on
Linux and macOS. It publishes a play timer while in a world. It sends
no world name, address, invite, player name, bot token, or chat content.
Windows named-pipe support is pending.

`config/ksfab_core-presence.toml` enables presence by default and uses the
KSFAB public Discord Application ID. Set `enabled = false` to opt out.
An absent Discord client leaves Minecraft running normally. This feature
does not use the server bridge or require a Discord bot.
