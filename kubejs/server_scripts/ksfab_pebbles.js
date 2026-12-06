// KSFAB - Primitive Scavenging

const scavengingDrops = {
    'minecraft:dirt': 'exdeorum:stone_pebble',
    'minecraft:soul_soil': 'exdeorum:blackstone_pebble'
}

BlockEvents.rightClicked(event => {
    if (event.level.isClientSide()) return
    if (event.hand != 'MAIN_HAND') return
    if (!event.player.isCrouching()) return
    if (!event.item.isEmpty()) return

    const drop = scavengingDrops[event.block.id]
    if (!drop) return

    if (Math.random() < 0.10) {
        event.player.give(drop)
    }

    event.cancel()
})