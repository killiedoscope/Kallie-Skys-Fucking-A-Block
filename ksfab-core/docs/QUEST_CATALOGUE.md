# Quest catalogue

This lists all bundled quests. An objective described as a checklist is player acknowledgement. Item acquisition can include traded items. Immersive Engineering formation objectives use its native multiblock advancement.

Chapter III’s nether-brick and magma-block access needs a full-pack survival check. The steel branch is optional for the basic factory checklist. Chapter IV has independent storage branches. Its capstone is a player checklist while no installed cross-mod operation hook is verified.


## I · A Geological Inconvenience

12 bundled quests.

| Quest | ID | Objective | Prerequisites |
| --- | --- | --- | --- |
| Informed Consent | consent | acknowledge | None |
| Your Entire Net Worth | net_worth | acknowledge | consent |
| Wood You Believe It | wood | obtain minecraft:oak_log | net_worth |
| Basic Competence | tools | craft minecraft:wooden_pickaxe | wood |
| A Floor Would Be Advisable | floor | craft minecraft:oak_slab | tools |
| Occupational Health and Safety | barriers | craft minecraft:oak_fence | floor |
| Placebo Lighting | light | craft minecraft:torch | floor |
| Armed and Underqualified | armed | craft minecraft:wooden_sword | floor |
| Negotiations With the Deceased | negotiations | kill * | armed |
| Rock Bottom | rock_bottom | obtain exdeorum:stone_pebble | negotiations |
| Four Rocks, One Block | four_rocks | advancement ksfab_core:four_play | rock_bottom |
| Geological Independence | independence | milestone renewable_stone | four_rocks |

## II · Shaking Rocks for a Living

14 bundled quests.

| Quest | ID | Objective | Prerequisites |
| --- | --- | --- | --- |
| Manual Labour | labour | craft exdeorum:oak_sieve | independence |
| Mesh Around and Find Out | mesh | craft exdeorum:string_mesh | labour |
| Crushing Expectations | hammer | craft exdeorum:stone_hammer | labour |
| Gravel Misconduct | gravel | obtain minecraft:gravel | hammer |
| Sand Management | sand | obtain minecraft:sand | gravel |
| Another One Bites the Dust | dust | obtain exdeorum:dust | sand |
| Iron Deficiency | iron | obtain minecraft:iron_ingot | mesh, gravel |
| Water Under the Bridge | water | craft minecraft:bucket | iron |
| Hot Property | hot | obtain minecraft:lava_bucket | water |
| Premeditated Hoarding | storage | craft minecraft:chest | labour |
| Unpaid Overtime | automation | craft minecraft:hopper | iron, storage |
| Coffee Supplies | coffee_supplies | acknowledge | iron |
| Dependency Management | dependency_management | obtain ksfab_core:fresh_pot | coffee_supplies |
| Industrial Ambitions | industry | obtain minecraft:iron_ingot | automation, hot, dust |

## III · The Industrial Revolution Was a Mistake

27 bundled quests.

| Quest | ID | Objective | Prerequisites |
| --- | --- | --- | --- |
| The Industrial Revolution Was a Mistake | ie_intro | acknowledge | None |
| Read Before Signing | ie_manual | obtain immersiveengineering:manual | ie_intro |
| Percussive Certification | ie_hammer | obtain immersiveengineering:hammer | ie_manual |
| Fireproof the Paperwork | ie_coke_bricks | obtain immersiveengineering:cokebrick | ie_hammer |
| A Machine of Considerable Girth | ie_coke | advancement immersiveengineering:main/mb_cokeoven | ie_coke_bricks |
| At Least It Burns | ie_fuel | obtain immersiveengineering:coal_coke | ie_coke |
| The Unsuitable Beverage | ie_creosote | obtain immersiveengineering:creosote_bucket | ie_coke |
| Weatherproof the Evidence | ie_treated | obtain immersiveengineering:treated_wood_horizontal | ie_creosote |
| A Component of Your Component | ie_component | obtain immersiveengineering:component_iron | ie_hammer |
| Wire Transfer Fees | ie_cutter | obtain immersiveengineering:wirecutter | ie_hammer |
| Conduct Yourself Accordingly | ie_connector | obtain immersiveengineering:connector_lv | ie_cutter |
| Extend the Argument | ie_relay | obtain immersiveengineering:connector_lv_relay | ie_connector |
| Copper Has Entered the Chat | ie_coil | obtain immersiveengineering:wirecoil_copper | ie_cutter |
| The Power of Going in Circles | ie_dynamo | advancement immersiveengineering:main/place_dynamo | ie_component |
| Wind, Now on Payroll | ie_windmill | advancement immersiveengineering:main/place_windmill | ie_treated, ie_dynamo |
| Circuit Acceptance Test | ie_wired | advancement immersiveengineering:main/connect_wire | ie_connector, ie_coil, ie_windmill |
| Save Some for Tomorrow | ie_capacitor | obtain immersiveengineering:capacitor_lv | ie_wired |
| The Floor Has Been Automated | ie_conveyor | advancement immersiveengineering:main/place_conveyor | ie_component |
| Metallurgical Compromise | ie_alloy | obtain immersiveengineering:ingot_electrum | ie_hammer |
| Occupational Exposure | ie_blast_bricks | obtain immersiveengineering:blastbrick | ie_fuel |
| Steel Yourself | ie_blast | advancement immersiveengineering:main/mb_blastfurnace | ie_blast_bricks |
| More Expensive Iron | ie_steel | advancement immersiveengineering:main/make_steel | ie_blast |
| Manual Labour Has Been Discontinued | ie_crusher | advancement immersiveengineering:multiblocks/mb_crusher | ie_steel, ie_wired, ie_conveyor |
| Pressing Administrative Matters | ie_pressed | advancement immersiveengineering:multiblocks/mb_metalpress | ie_steel, ie_wired, ie_conveyor |
| This Meeting Could Have Been a Plate | ie_mold | obtain immersiveengineering:mold_plate | ie_pressed |
| Your Factory Requires Another Factory | ie_improved | advancement immersiveengineering:multiblocks/mb_improvedblastfurnace | ie_steel |
| Department Open for Business | ie_finish | acknowledge | ie_wired, ie_conveyor |

## IV · Premeditated Hoarding

22 bundled quests.

| Quest | ID | Objective | Prerequisites |
| --- | --- | --- | --- |
| Premeditated Hoarding | storage_intro | acknowledge | None |
| Allocate the Blame | storage_drawer | obtain functionalstorage:oak_1 | storage_intro |
| Two Places to Lose It | storage_split | obtain functionalstorage:oak_2 | storage_drawer |
| Lock the Filing Cabinet | storage_config | obtain functionalstorage:configuration_tool | storage_drawer |
| Establish a Formal Relationship | storage_link | obtain functionalstorage:linking_tool | storage_drawer |
| The Department of Drawers | storage_controller | obtain functionalstorage:storage_controller | storage_link, storage_config |
| Management Expansion | storage_extent | obtain functionalstorage:controller_extension | storage_controller |
| A Problem of Considerable Capacity | storage_upgrade | obtain functionalstorage:copper_upgrade | storage_drawer |
| Compacted Accounting | storage_compact | obtain functionalstorage:compacting_drawer | storage_controller |
| Bulk Acceptance Test | storage_drawer_finish | obtain functionalstorage:puller_upgrade | storage_controller |
| Your Entire Net Worth, Categorised | storage_chest | obtain sophisticatedstorage:chest | storage_intro |
| One Barrel per Department | storage_barrel | obtain sophisticatedstorage:barrel | storage_chest |
| Capacity Is a Management Decision | storage_stack | obtain sophisticatedstorage:stack_upgrade_tier_1 | storage_chest |
| Organised Financial Misconduct | storage_filter | obtain sophisticatedstorage:filter_upgrade | storage_chest |
| An Organisational Chart with Ports | storage_storage_controller | obtain sophisticatedstorage:controller | storage_chest |
| An Off-site Filing Cabinet | storage_storage_link | obtain sophisticatedstorage:storage_link | storage_storage_controller |
| Inventory Management Has Entered Management | storage_hopper | obtain sophisticatedstorage:hopper_upgrade | storage_filter |
| Portable Real Estate | storage_backpack | obtain sophisticatedbackpacks:backpack | storage_intro |
| One More Pocket | storage_iron_pack | obtain sophisticatedbackpacks:iron_backpack | storage_backpack |
| The Floor Is Not Storage | storage_pickup | obtain sophisticatedbackpacks:pickup_upgrade | storage_backpack |
| Expense Report, Physical Copy | storage_deposit | obtain sophisticatedbackpacks:deposit_upgrade | storage_backpack |
| Inventory Acceptance Test | storage_finish | acknowledge | storage_intro |

## V · Somebody Else's Fucking Problem

10 bundled quests in the first slice. Industrial Foregoing and LaserIO have independently optional branches.
The LaserIO dispatch milestone is a player checklist for repeated delivery. It can use the plastic from the production branch.

| Quest | ID | Objective | Prerequisites |
| --- | --- | --- | --- |
| Somebody Else's Fucking Problem | automation_intro | acknowledge | None |
| Pity Is a Building Material | automation_frame | obtain industrialforegoing:machine_frame_pity | automation_intro |
| Tree on the Payroll | automation_extractor | obtain industrialforegoing:fluid_extractor | automation_frame |
| Collect the Evidence | automation_latex | obtain industrialforegoing:latex_bucket | automation_extractor |
| Rubber Department | automation_processor | obtain industrialforegoing:latex_processing_unit | automation_frame |
| Procurement Gets Sticky | automation_rubber | obtain industrialforegoing:dryrubber | automation_latex, automation_processor |
| A Permanent Fixture | automation_plastic | obtain industrialforegoing:plastic | automation_rubber |
| Logistics for the Chronically Unavailable | automation_laser_node | obtain laserio:laser_node | automation_intro |
| Assign the Blame by Channel | automation_item_cards | obtain laserio:card_item × 2 | automation_laser_node |
| Irreconcilable Inventory Differences | automation_dispatch | acknowledge | automation_item_cards |
