# Discord Rich Presence

KSFAB Core publishes activity from the Minecraft client to desktop Discord
over local IPC. No bot or account credentials are required. Use the bundled
KSFAB Application ID or set `applicationId` in
`config/ksfab_core-presence.toml`. Linux and macOS use Unix sockets, including
the usual Discord Flatpak runtime directory. Windows uses a nonblocking
named pipe through Minecraft's included JNA. Windows and macOS need live
platform testing. Dedicated servers never start the IPC worker.

## Privacy and controls

The default activity includes general gameplay context and a timer. Rank,
difficulty, quest counts, handbook chapter, multiplayer status and
singleplayer world name are individually opt-in. The client uses real
server-supplied values when available. Multiplayer addresses, invites,
coordinates, identities and private employee records are never part of
the presence payload. Servers do not control whether presence is published.

When an updated KSFAB server signals vanish, activity is cleared by default.
`genericWhileVanished` sends only “Playing KSFAB” with no context, artwork,
buttons or timer. Normal presence resumes after unvanishing. Clients and servers
need this upgrade for vanish privacy to work together.

`/ksfab-presence status` shows the locally resolved activity.
`/ksfab-presence clear` suppresses updates until
`/ksfab-presence reconnect` is used or Minecraft restarts.
`/ksfab-presence debug` toggles local troubleshooting output.
The local config controls whether the worker runs, the update interval,
timestamp mode, humorous messages and per-scene message pools.

## Artwork and buttons

In Discord's Developer Portal, open the KSFAB application and upload square
PNG images to Rich Presence assets. Prepare artwork at 1024×1024. Suggested
keys include `ksfab_logo`, `main_menu`, `early_game`, `industrial`,
`digital`, `handbook`, `incident` and one for each difficulty.
Set the uploaded key for each scene and difficulty under `artwork` and
optionally set `fallbackArtwork`. Artwork is optional. The bundled configuration uses `ksfab_k` as the fallback image. The client retries
without artwork if Discord rejects a payload containing images.

Optional public HTTPS links configure **View Modpack** and **Join the
Community**. Use public pack and community landing pages. Leave both blank
for private deployments. The client ignores malformed and obvious local URLs.

Endgame presence remains unavailable until the pack defines a completion
signal. Class-based screen detection covers vanilla and recognised machinery
and AE2 interfaces. Other container screens use the inventory activity.
