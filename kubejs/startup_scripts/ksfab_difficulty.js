// KSFAB 1.1.0 global difficulty. Native hooks require a full game restart after script edits.
(() => {
  const load = name => Java.loadClass(name)
  const Priority = load('net.neoforged.bus.api.EventPriority')
  const ServerLevel = load('net.minecraft.server.level.ServerLevel')
  const Mob = load('net.minecraft.world.entity.Mob')
  const Category = load('net.minecraft.world.entity.MobCategory')
  const Slot = load('net.minecraft.world.entity.EquipmentSlot')
  const Difficulty = load('net.minecraft.world.Difficulty')
  const Attributes = load('net.minecraft.world.entity.ai.attributes.Attributes')
  const Modifier = load('net.minecraft.world.entity.ai.attributes.AttributeModifier')
  const Operation = load('net.minecraft.world.entity.ai.attributes.AttributeModifier$Operation')
  const Location = load('net.minecraft.resources.ResourceLocation')
  const TagKey = load('net.minecraft.tags.TagKey')
  const Registries = load('net.minecraft.core.registries.Registries')
  const BuiltIn = load('net.minecraft.core.registries.BuiltInRegistries')
  const ItemStack = load('net.minecraft.world.item.ItemStack')
  const ItemEntity = load('net.minecraft.world.entity.item.ItemEntity')
  const Components = load('net.minecraft.core.component.DataComponents')
  const CustomData = load('net.minecraft.world.item.component.CustomData')
  const Rules = load('net.minecraft.world.level.GameRules')
  const Commands = load('net.minecraft.commands.Commands')
  const Component = load('net.minecraft.network.chat.Component')

  const tiers = ['nightmare', 'apocalypse', 'impossible']
  const configPath = 'config/ksfab-difficulty.json'
  const stateKey = 'ksfab_global_difficulty'
  const markerKey = 'ksfab_managed_gear'
  const gearKey = 'ksfab_gear_settings'
  const modId = Location.parse('ksfab:global_difficulty')
  const bosses = TagKey.create(Registries.ENTITY_TYPE, Location.parse('c:bosses'))
  const armor = [[Slot.HEAD, 'helmet'], [Slot.CHEST, 'chestplate'],
    [Slot.LEGS, 'leggings'], [Slot.FEET, 'boots']]
  const equipSlots = armor.map(entry => entry[0]).concat([Slot.MAINHAND])
  const materials = ['leather', 'chainmail', 'golden', 'iron', 'diamond', 'netherite']
  let settings
  let server
  let tier
  let pending = []
  const reportedErrors = new Set()

  function guarded(name, handler) {
    return event => {
      try {
        handler(event)
      } catch (error) {
        const message = name + ': ' + error
        if (!reportedErrors.has(message)) {
          reportedErrors.add(message)
          console.error('[KSFAB] ' + message)
        }
      }
    }
  }

  function validate(condition, field) {
    if (!condition) throw new Error('Invalid KSFAB difficulty config field ' + field)
  }

  function ids(entries, field, registry) {
    validate(Array.isArray(entries), field)
    entries.forEach(id => {
      validate(typeof id === 'string' && /^[a-z0-9_.-]+:[a-z0-9_./-]+$/.test(id), field)
      validate(registry.containsKey(Location.parse(id)), field + ' (' + id + ')')
    })
  }

  function readSettings(currentServer) {
    const next = JSON.parse(String(JsonIO.readJson(configPath)))
    ids(next.excludedMobs, 'excludedMobs', BuiltIn.ENTITY_TYPE)
    ids(next.armoredMobs, 'armoredMobs', BuiltIn.ENTITY_TYPE)
    ids(next.weaponMobs, 'weaponMobs', BuiltIn.ENTITY_TYPE)
    const enchantments = currentServer.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
    const multipliers = ['health', 'damage', 'speed', 'detection']
    tiers.forEach(name => {
      const values = next.tiers[name]
      validate(values != null, 'tiers.' + name)
      multipliers.forEach(field =>
        validate(Number.isFinite(values[field]) && values[field] >= 1 && values[field] <= 100, name + '.' + field))
      validate(Number.isFinite(values.gearDropChance) && values.gearDropChance >= 0 &&
        values.gearDropChance <= 1, name + '.gearDropChance')
      validate(Array.isArray(values.armorMaterials) &&
        values.armorMaterials.every(material => materials.indexOf(material) >= 0), name + '.armorMaterials')
      ids(values.weapons, name + '.weapons', BuiltIn.ITEM)
      ids(values.armorEnchantments, name + '.armorEnchantments', enchantments)
      ids(values.weaponEnchantments, name + '.weaponEnchantments', enchantments)
      validate(Array.isArray(values.enchantmentLevels) && values.enchantmentLevels.length === 2 &&
        values.enchantmentLevels.every(level => Number.isInteger(level) && level >= 0 && level <= 255) &&
        values.enchantmentLevels[0] <= values.enchantmentLevels[1], name + '.enchantmentLevels')
    })
    return next
  }

  function typeId(entity) {
    return String(entity.getType())
  }

  function hostile(entity) {
    return entity instanceof Mob && BuiltIn.ENTITY_TYPE.get(Location.parse(typeId(entity))).getCategory() === Category.MONSTER
  }

  function eligible(entity) {
    if (!settings || !hostile(entity)) return false
    const data = entity.getPersistentData()
    const id = typeId(entity)
    return id !== 'minecraft:wither' && id !== 'minecraft:ender_dragon' &&
      settings.excludedMobs.indexOf(id) < 0 && !BuiltIn.ENTITY_TYPE.get(Location.parse(id)).builtInRegistryHolder().tags().anyMatch(tag => tag.equals(bosses)) &&
      !data.contains('apoth.boss') && !data.contains('apoth.miniboss') && !data.contains('gateways.owner')
  }

  function managedGear(stack) {
    const data = stack.get(Components.CUSTOM_DATA)
    return data != null && data.copyTag().getBoolean(markerKey)
  }

  function randomEntry(entries, random) {
    return entries[random.nextInt(entries.length)]
  }

  function makeGear(mob, itemId, enchantments, levels) {
    const stack = Item.of(itemId)
    const registry = mob.level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
    const applicable = enchantments.map(id => registry.getHolder(Location.parse(id)).orElseThrow())
      .filter(holder => holder.value().canEnchant(stack))
    if (levels[1] > 0 && applicable.length > 0) {
      const level = levels[0] + mob.getRandom().nextInt(levels[1] - levels[0] + 1)
      if (level > 0) stack.enchant(randomEntry(applicable, mob.getRandom()), level)
    }
    CustomData.update(Components.CUSTOM_DATA, stack, data => data.putBoolean(markerKey, true))
    return stack
  }

  function equip(mob, slot, stack) {
    mob.setItemSlot(slot, stack)
    mob.setDropChance(slot, stack.isEmpty() ? Mob.DEFAULT_EQUIPMENT_DROP_CHANCE : 0)
  }

  function updateGear(mob, values, fresh) {
    const id = typeId(mob)
    const canWearArmor = settings.armoredMobs.indexOf(id) >= 0
    const canUseWeapon = settings.weaponMobs.indexOf(id) >= 0
    const data = mob.getPersistentData()
    const fingerprint = JSON.stringify([tier, canWearArmor, canUseWeapon,
      values.armorMaterials, values.weapons, values.armorEnchantments,
      values.weaponEnchantments, values.enchantmentLevels])
    if (String(data.getString(gearKey)) === fingerprint) return
    const random = mob.getRandom()

    armor.forEach(entry => {
      const slot = entry[0]
      const suffix = entry[1]
      const stack = mob.getItemBySlot(slot)
      const managed = managedGear(stack)
      const basicSpawnArmor = fresh && materials.some(material =>
        ItemStack.isSameItemSameComponents(stack, Item.of('minecraft:' + material + '_' + suffix)))
      if (canWearArmor && values.armorMaterials.length && (managed || stack.isEmpty() || basicSpawnArmor)) {
        const chosenArmorMaterial = randomEntry(values.armorMaterials, random)
        equip(mob, slot, makeGear(mob, 'minecraft:' + chosenArmorMaterial + '_' + suffix,
          values.armorEnchantments, values.enchantmentLevels))
      } else if (managed) {
        equip(mob, slot, ItemStack.EMPTY)
      }
    })

    const hand = mob.getItemBySlot(Slot.MAINHAND)
    const managedHand = managedGear(hand)
    if (canUseWeapon && values.weapons.length && (hand.isEmpty() || managedHand)) {
      equip(mob, Slot.MAINHAND, makeGear(mob, randomEntry(values.weapons, random),
        values.weaponEnchantments, values.enchantmentLevels))
    } else if (managedHand) {
      equip(mob, Slot.MAINHAND, ItemStack.EMPTY)
    }
    data.putString(gearKey, fingerprint)
  }

  function apply(mob, fresh) {
    if (!mob.isAlive() || mob.isRemoved()) return
    const included = eligible(mob)
    const values = settings.tiers[tier]
    const oldMax = mob.getMaxHealth()
    const oldHealth = mob.getHealth()
    const attributes = [[Attributes.MAX_HEALTH, values.health],
      [Attributes.MOVEMENT_SPEED, values.speed], [Attributes.FOLLOW_RANGE, values.detection]]
    attributes.forEach(entry => {
      const attribute = mob.getAttribute(entry[0])
      if (attribute == null) return
      const modifier = attribute.getModifier(modId)
      const amount = entry[1] - 1
      if (included && (modifier == null || modifier.amount() !== amount)) {
        attribute.addOrReplacePermanentModifier(new Modifier(modId, amount, Operation.ADD_MULTIPLIED_TOTAL))
      } else if (!included && modifier != null) {
        attribute.removeModifier(modId)
      }
    })
    const newMax = mob.getMaxHealth()
    if (newMax !== oldMax) mob.setHealth(oldHealth * newMax / oldMax)
    if (included) {
      updateGear(mob, values, fresh)
    } else if (mob.getPersistentData().contains(gearKey)) {
      equipSlots.forEach(slot => {
        if (managedGear(mob.getItemBySlot(slot))) equip(mob, slot, ItemStack.EMPTY)
      })
      mob.getPersistentData().remove(gearKey)
    }
  }

  function refresh(currentServer) {
    const levels = currentServer.getAllLevels().iterator()
    while (levels.hasNext()) {
      const entities = levels.next().getAllEntities().iterator()
      while (entities.hasNext()) {
        const entity = entities.next()
        if (hostile(entity)) apply(entity, false)
      }
    }
  }

  function initialize(currentServer) {
    if (server === currentServer) return
    server = currentServer
    const data = currentServer.persistentData
    const saved = String(data.getString(stateKey))
    tier = tiers.indexOf(saved) >= 0 ? saved : tiers[0]
    data.putString(stateKey, tier)
    settings = undefined
    try {
      settings = readSettings(currentServer)
    } catch (error) {
      console.error('[KSFAB] Could not load difficulty config: ' + error)
    }
  }

  NativeEvents.onEvent(Priority.LOWEST, load('net.neoforged.neoforge.event.entity.EntityJoinLevelEvent'), guarded('entity join', event => {
    const level = event.getLevel()
    const mob = event.getEntity()
    if (level instanceof ServerLevel && hostile(mob)) pending.push([mob, !event.loadedFromDisk()])
  }))

  NativeEvents.onEvent(load('net.neoforged.neoforge.event.tick.ServerTickEvent$Pre'), guarded('server tick', event => {
    const currentServer = event.getServer()
    initialize(currentServer)
    if (currentServer.getWorldData().getDifficulty() !== Difficulty.HARD) {
      currentServer.setDifficulty(Difficulty.HARD, true)
    }
    const queue = pending
    pending = []
    if (settings) queue.forEach(entry => {
      guarded('apply mob difficulty', mob => { if (mob.level.getServer() === currentServer) apply(mob, entry[1]) })(entry[0])
    })
  }))

  NativeEvents.onEvent(load('net.neoforged.neoforge.event.server.ServerStoppedEvent'), event => {
    if (event.getServer() === server) {
      server = undefined
      settings = undefined
      pending = []
    }
  })

  NativeEvents.onEvent(Priority.HIGH, load('net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent'), guarded('mob damage', event => {
    const attacker = event.getSource().getActual()
    if (eligible(attacker)) event.setAmount(event.getAmount() * settings.tiers[tier].damage)
  }))

  // Suppress vanilla equipment rolls on our gear, after vanilla's Looting adjustment.
  NativeEvents.onEvent(Priority.LOWEST, load('net.neoforged.neoforge.event.entity.living.GetEquipmentDropChanceEvent'), guarded('vanilla equipment drop chance', event => {
    const mob = event.getEntity()
    if (hostile(mob) && managedGear(event.getStack())) event.setChance(0)
  }))

  NativeEvents.onEvent(Priority.LOWEST, load('net.neoforged.neoforge.event.entity.living.LivingDropsEvent'), guarded('managed gear drop', event => {
    const mob = event.getEntity()
    if (!eligible(mob) || !mob.level.getGameRules().getBoolean(Rules.RULE_DOMOBLOOT)) return
    const managed = equipSlots.map(slot => mob.getItemBySlot(slot)).filter(stack => managedGear(stack))
    if (!managed.length || mob.getRandom().nextDouble() >= settings.tiers[tier].gearDropChance) return
    const item = randomEntry(managed, mob.getRandom()).copy()
    CustomData.update(Components.CUSTOM_DATA, item, data => data.remove(markerKey))
    const drop = new ItemEntity(mob.level, mob.getX(), mob.getY(), mob.getZ(), item)
    drop.setDefaultPickUpDelay()
    event.getDrops().add(drop)
  }))

  function message(source, text) {
    source.sendSystemMessage(Component.literal('[KSFAB] ' + text))
  }

  function change(source, next) {
    const currentServer = source.getServer()
    initialize(currentServer)
    if (!settings) {
      message(source, 'Difficulty setup failed. Fix the config and run /ksfab difficulty reload.')
      return 0
    }
    if (tiers.indexOf(next) <= tiers.indexOf(tier)) {
      message(source, 'Current difficulty is ' + tier.toUpperCase() + '. Difficulty changes only escalate.')
      return 0
    }
    const previous = tier
    tier = next
    currentServer.persistentData.putString(stateKey, tier)
    refresh(currentServer)
    const sent = [
      {text:'[KSFAB] ', color:'dark_red', bold:true},
      {text: tier === 'impossible' ? 'The void has awakened.' : 'The world is changing...', color:'red'},
      {text:'\nGLOBAL DIFFICULTY INCREASED — ' + previous.toUpperCase() + ' → ' + tier.toUpperCase(),
        color:'dark_red', bold:true},
      {text: tier === 'impossible' ? '\nYou were warned. Survival is no longer guaranteed.' :
        '\nYour progress has not gone unnoticed.', color:'gray', italic:true}
    ]
    const broadcast = currentServer.createCommandSourceStack().withSuppressedOutput()
    const dispatcher = currentServer.getCommands()
    dispatcher.performPrefixedCommand(broadcast, 'tellraw @a ' + JSON.stringify(sent))
    dispatcher.performPrefixedCommand(broadcast,
      'execute as @a at @s run playsound minecraft:entity.wither.spawn master @s ~ ~ ~ 1 1 1')
    return 1
  }

  NativeEvents.onEvent(load('net.neoforged.neoforge.event.RegisterCommandsEvent'), event => {
    const command = Commands.literal('difficulty')
    tiers.forEach(name => command.then(Commands.literal(name).executes(context => change(context.getSource(), name))))
    command.then(Commands.literal('next').executes(context => {
      const source = context.getSource()
      initialize(source.getServer())
      const next = tiers[tiers.indexOf(tier) + 1]
      if (next) return change(source, next)
      message(source, 'Impossible is the final difficulty.')
      return 0
    }))
    command.then(Commands.literal('status').executes(context => {
      const source = context.getSource()
      initialize(source.getServer())
      message(source, 'Global difficulty is ' + tier.toUpperCase() +
        (settings ? ' (vanilla Hard; manual escalation only).' : ' (config could not load).'))
      return 1
    }))
    command.then(Commands.literal('reload').executes(context => {
      const source = context.getSource()
      const currentServer = source.getServer()
      initialize(currentServer)
      try {
        settings = readSettings(currentServer)
      } catch (error) {
        message(source, 'Config reload failed. ' + error)
        return 0
      }
      refresh(currentServer)
      message(source, 'Difficulty config reloaded. Current tier is ' + tier.toUpperCase() + '.')
      return 1
    }))
    event.getDispatcher().register(Commands.literal('ksfab').requires(source => source.hasPermission(2)).then(command))
  })
})()
