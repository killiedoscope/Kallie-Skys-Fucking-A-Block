# Quest data

Define quests in a datapack resource under `data/<namespace>/employee_quests/`.
Each JSON file is an ordered array of records. The bundled two chapters show
working examples. Unique `id` values are lowercase letters, digits or
underscores. Keep IDs stable across releases to preserve progress.

Each record has `chapter`, `title`, `description`, `kind`, `target`,
`count`, `requires` (quest IDs), `reward` (item ID), and `rewardCount`.
Set `rewardCount` to zero to omit an item. Optional `mod` skips a quest
when that mod is absent. Dependents of a skipped quest must also be skipped.

Supported kinds are `obtain`, `craft`, `kill`, `acknowledge`,
`milestone` and `advancement`. Items and entities use registry IDs. `kill` accepts `*` for
any monster. `milestone` currently accepts `renewable_stone`. An `advancement` objective requires a completed advancement ID and a count of 1. Prerequisites
unlock once their rewards are claimed. The server accepts a reward claim only
from the holder of the current authorised handbook.

Use the server's `/reload` to refresh datapack definitions. The loader
validates the identifiers, graph and item rewards before replacing its
active definitions. Client requests carry a quest ID. The server maintains
progress and performs item delivery.

Operators can replace a pending quest's item reward for an online player with
`/ksfab quest reward override <player> <quest> <item> <count>`. `inspect`
and `reset` take the player and quest. The override uses the player's quest
record and keeps prior claim status.

Run /ksfab quests validate as an operator after /reload. Malformed JSON, missing advancement resources, and invalid graph relationships retain the last valid catalogue. See [Quest catalogue](QUEST_CATALOGUE.md).
