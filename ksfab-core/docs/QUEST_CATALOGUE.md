# Quest catalogue

This lists the bundled handbook quests. Item acquisition can be satisfied by traded items. Immersive Engineering formation objectives use the mod's native multiblock advancements. Player checklists require acknowledgement after a practical exercise.

Branches are optional when their mod is absent. The resource-access notes in each quest identify where the full survival route still needs a playthrough. Chapter III's nether-brick and magma-block routes need a pack survival check, so steel is optional for its basic factory checklist.

## I · A Geological Inconvenience

12 bundled quests.

| Quest | ID | Objective | Prerequisites |
| --- | --- | --- | --- |
| Informed Consent | consent | acknowledge | None |
| Your Entire Net Worth | net_worth | acknowledge | consent |
| Wood You Believe It | wood | obtain minecraft:oak_log × 4 | net_worth |
| Basic Competence | tools | craft minecraft:wooden_pickaxe | wood |
| A Floor Would Be Advisable | floor | craft minecraft:oak_slab × 6 | tools |
| Occupational Health and Safety | barriers | craft minecraft:oak_fence × 3 | floor |
| Placebo Lighting | light | craft minecraft:torch × 4 | floor |
| Armed and Underqualified | armed | craft minecraft:wooden_sword | floor |
| Negotiations With the Deceased | negotiations | kill * | armed |
| Rock Bottom | rock_bottom | obtain exdeorum:stone_pebble × 4 | negotiations |
| Four Rocks, One Block | four_rocks | advancement ksfab_core:four_play | rock_bottom |
| Geological Independence | independence | milestone renewable_stone | four_rocks |

## II · Shaking Rocks for a Living

14 bundled quests.

| Quest | ID | Objective | Prerequisites |
| --- | --- | --- | --- |
| Manual Labour | labour | craft exdeorum:oak_sieve | independence |
| Mesh Around and Find Out | mesh | craft exdeorum:string_mesh | labour |
| Crushing Expectations | hammer | craft exdeorum:stone_hammer | labour |
| Gravel Misconduct | gravel | obtain minecraft:gravel × 8 | hammer |
| Sand Management | sand | obtain minecraft:sand × 8 | gravel |
| Another One Bites the Dust | dust | obtain exdeorum:dust × 4 | sand |
| Iron Deficiency | iron | obtain minecraft:iron_ingot | mesh, gravel |
| Water Under the Bridge | water | craft minecraft:bucket | iron |
| Hot Property | hot | obtain minecraft:lava_bucket | water |
| Premeditated Hoarding | storage | craft minecraft:chest × 2 | labour |
| Unpaid Overtime | automation | craft minecraft:hopper | iron, storage |
| Coffee Supplies | coffee_supplies | acknowledge | iron |
| Dependency Management | dependency_management | obtain ksfab_core:fresh_pot | coffee_supplies |
| Industrial Ambitions | industry | obtain minecraft:iron_ingot × 8 | automation, hot, dust |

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

38 bundled quests.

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
| A Factory for the Factory | automation_heat | obtain industrialforegoing:dissolution_chamber | automation_plastic |
| A Simple Matter | automation_frame_simple | obtain industrialforegoing:machine_frame_simple | automation_heat |
| Committee-Grade Steel | automation_frame_advanced | obtain industrialforegoing:machine_frame_advanced | automation_frame_simple |
| One Block, Multiple Departments | automation_router | obtain modularrouters:modular_router | automation_intro |
| Take It from Receiving | automation_puller | obtain modularrouters:puller_module_1 | automation_router |
| Forward This Immediately | automation_sender | obtain modularrouters:sender_module_1 | automation_puller |
| Only Approved Cargo | automation_router_filter | obtain modularrouters:tag_filter | automation_sender |
| Return to Sender | automation_router_test | acknowledge | automation_router_filter |
| Network Administrator by Accident | automation_xnet_controller | obtain xnet:controller | automation_intro |
| All Complaints on Blue | automation_xnet_cable | obtain xnet:netcable_blue | automation_xnet_controller |
| Receiving and Dispatch | automation_xnet_ports | obtain xnet:connector_blue × 2 | automation_xnet_cable |
| One Channel, One Job | automation_xnet_route | acknowledge | automation_xnet_ports |
| Conditional Employment | automation_id_cable | obtain integrateddynamics:cable | automation_intro |
| A Variable Expense | automation_id_variable | obtain integrateddynamics:variable | automation_id_cable |
| Count the Complaints | automation_id_reader | obtain integrateddynamics:part_inventory_reader | automation_id_variable |
| Live From Receiving | automation_id_display | obtain integrateddynamics:part_display_panel | automation_id_reader |
| Escalate When Full | automation_id_writer | obtain integrateddynamics:part_redstone_writer | automation_id_display |
| Management by Exception | automation_id_test | acknowledge | automation_id_writer |
| Tunnels Under Management | automation_it_importer | obtain integratedtunnels:part_importer_item | automation_intro |
| Declare Your Destination | automation_it_interface | obtain integratedtunnels:part_interface_item | automation_it_importer |
| Distribution by Request | automation_it_exporter | obtain integratedtunnels:part_exporter_item | automation_it_interface |
| Proof of Delivery | automation_it_test | acknowledge | automation_it_exporter |
| The Livestock Have Filed a Complaint | automation_fan | obtain mob_grinding_utils:fan | automation_intro |
| Unpaid Interns | automation_absorption | obtain mob_grinding_utils:absorption_hopper | automation_fan |
| Account for Experience | automation_tank | obtain mob_grinding_utils:tank | automation_absorption |
| Management Has Been Automated | automation_mob_test | acknowledge | automation_tank |
| The Circular Economy Ends Here | automation_trash | obtain trashcans:item_trash_can | automation_intro |
| Irrecoverable Write-Off | automation_overflow | acknowledge | automation_trash |

## VI · Under Considerable Pressure

28 bundled quests.

| Quest | ID | Objective | Prerequisites |
| --- | --- | --- | --- |
| Under Considerable Pressure | pressure_intro | acknowledge | None |
| Internal Affairs Have Become External Affairs | pressure_iron | obtain pneumaticcraft:ingot_iron_compressed | pressure_intro |
| Pressure Is a Management Technique | pressure_compressor | obtain pneumaticcraft:air_compressor | pressure_iron |
| A Highly Strung Pipe | pressure_tube | obtain pneumaticcraft:pressure_tube | pressure_compressor |
| Put a Number on It | pressure_gauge | obtain pneumaticcraft:pressure_gauge_module | pressure_tube |
| An Unscheduled Decompression | pressure_safety | obtain pneumaticcraft:safety_tube_module | pressure_gauge |
| Pressurise the Paperwork | pressure_valve | obtain pneumaticcraft:pressure_chamber_valve | pressure_safety |
| The Walls Are Closing In | pressure_wall | obtain pneumaticcraft:pressure_chamber_wall | pressure_valve |
| Approved Entry and Exit | pressure_interface | obtain pneumaticcraft:pressure_chamber_interface | pressure_wall |
| Mass Compression | pressure_batch | acknowledge | pressure_interface |
| Carry the Atmosphere | pressure_canister | obtain pneumaticcraft:air_canister | pressure_tube |
| Refill Before Reuse | pressure_charger | obtain pneumaticcraft:charging_station | pressure_canister |
| The Heat Has Been Delegated | pressure_heat | obtain pneumaticcraft:heat_sink | pressure_safety |
| Separate Hot and Cold | pressure_heatpipe | obtain pneumaticcraft:heat_pipe | pressure_heat |
| Two Sides to the Argument | pressure_vortex | obtain pneumaticcraft:vortex_tube | pressure_heatpipe |
| Unrefined Business | pressure_refinery | obtain pneumaticcraft:refinery | pressure_heat |
| Polymer With Benefits | pressure_plastic | obtain pneumaticcraft:plastic | pressure_heat |
| Exposure Has Been Approved | pressure_uv | obtain pneumaticcraft:uv_light_box | pressure_plastic |
| Leave It to Develop | pressure_etch | obtain pneumaticcraft:etching_tank | pressure_uv |
| Printed Circuit Misconduct | pressure_pcb | obtain pneumaticcraft:printed_circuit_board | pressure_etch |
| Assemble the Assembly Line | pressure_assembly | obtain pneumaticcraft:assembly_controller | pressure_pcb |
| The Floor Is a Fixture | pressure_platform | obtain pneumaticcraft:assembly_platform | pressure_assembly |
| Materials In | pressure_import | obtain pneumaticcraft:assembly_io_unit_import | pressure_platform |
| Paperwork Out | pressure_export | obtain pneumaticcraft:assembly_io_unit_export | pressure_import |
| Workflow Approval | pressure_program | obtain pneumaticcraft:assembly_program_drill_laser | pressure_export |
| Autonomous Workplace Violation | pressure_programmer | obtain pneumaticcraft:programmer | pressure_pcb |
| The Drone Has Replaced You | pressure_drone | obtain pneumaticcraft:drone | pressure_programmer |
| Pressure Has Been Contained | pressure_finish | acknowledge | pressure_program |

## VII · An Unregulated Magical Enterprise

32 bundled quests.

| Quest | ID | Objective | Prerequisites |
| --- | --- | --- | --- |
| An Unregulated Magical Enterprise | magic_intro | acknowledge | None |
| The Laws of Physics Have Been Appealed | magic_spellbook | obtain ars_nouveau:novice_spell_book | magic_intro |
| The Department of Fine Print | magic_scribe | obtain ars_nouveau:scribes_table | magic_spellbook |
| An Approved Procedural Break | magic_break | obtain ars_nouveau:glyph_break | magic_scribe |
| Agricultural Litigation | magic_harvest | obtain ars_nouveau:glyph_harvest | magic_scribe |
| Extremely Scientific Crystals | magic_imbue | obtain ars_nouveau:imbuement_chamber | magic_spellbook |
| The Working Capital Is Purple | magic_gem | obtain ars_nouveau:source_gem | magic_imbue |
| Renewable Witchcraft | magic_jar | obtain ars_nouveau:source_jar | magic_gem |
| Growth Forecast | magic_sourcelink | obtain ars_nouveau:agronomic_sourcelink | magic_jar |
| An Invisible Pipeline | magic_relay | obtain ars_nouveau:relay | magic_sourcelink |
| The Core of Our Concerns | magic_core | obtain ars_nouveau:arcane_core | magic_gem |
| Human Resources, Technically | magic_apparatus | obtain ars_nouveau:enchanting_apparatus | magic_core |
| Authorised Spell in Writing | magic_parchment | obtain ars_nouveau:spell_parchment | magic_scribe |
| Magic Outside Office Hours | magic_turret | obtain ars_nouveau:basic_spell_turret | magic_parchment, magic_jar |
| Periodic Irregularity | magic_timer | obtain ars_nouveau:timer_spell_turret | magic_turret |
| Courier of Questionable Credentials | magic_charm | obtain ars_nouveau:starbuncle_charm | magic_apparatus |
| Management Has Hired a Wixie | magic_wixie | obtain ars_nouveau:wixie_charm | magic_apparatus |
| Your Permit Has Been Upgraded | magic_apprentice | obtain ars_nouveau:apprentice_spell_book | magic_spellbook |
| Senior Liability Officer | magic_archmage | obtain ars_nouveau:archmage_spell_book | magic_apprentice |
| Quarterly Magical Output | magic_ars_finish | acknowledge | magic_sourcelink, magic_turret |
| Outsourcing to Another Dimension | magic_dictionary | obtain occultism:dictionary_of_spirits | magic_intro |
| Draw Up the Contract | magic_chalk | obtain occultism:chalk_white | magic_dictionary |
| The Contract Has a Floor Plan | magic_pentacle | acknowledge | magic_chalk |
| Hired on a Technicality | magic_binding | obtain occultism:book_of_binding_bound_foliot | magic_chalk |
| A Third Party Processes the Ore | magic_foliot | acknowledge | magic_binding, magic_pentacle |
| Upgrade the Contract | magic_djinni | obtain occultism:book_of_binding_bound_djinni | magic_binding |
| Your Soul Is Not Covered Under Warranty | magic_matrix | obtain occultism:dimensional_matrix | magic_djinni |
| Unaccountable Inventory | magic_storage | obtain occultism:storage_controller | magic_matrix |
| Remote Access Has Legal Fees | magic_wormhole | obtain occultism:stable_wormhole | magic_storage |
| Resource Procurement Without Excavation | magic_mineshaft | obtain occultism:dimensional_mineshaft | magic_djinni |
| Mining in Another Department | magic_miner | obtain occultism:miner_foliot_unspecialized | magic_mineshaft |
| The Demon Has Better Working Conditions | magic_occult_finish | acknowledge | magic_foliot, magic_storage |

## VIII · Numbers Undergoing Puberty

24 bundled quests.

| Quest | ID | Objective | Prerequisites |
| --- | --- | --- | --- |
| Numbers Undergoing Puberty | enhancement_intro | acknowledge | None |
| A Small Amount of Knowledge | enhancement_basic | obtain apothic_enchanting:basic_bookshelf | enhancement_intro |
| Agricultural Scholarship | enhancement_melon | obtain apothic_enchanting:melonshelf | enhancement_basic |
| A Sound Academic Foundation | enhancement_stone | obtain apothic_enchanting:stoneshelf | enhancement_basic |
| The Stacks Are on Fire | enhancement_hell | obtain apothic_enchanting:hellshelf | enhancement_basic |
| Under Peer Review | enhancement_infused | obtain apothic_enchanting:infused_hellshelf | enhancement_hell |
| Preview the Fine Print | enhancement_sight | obtain apothic_enchanting:sightshelf | enhancement_basic |
| Outcomes Subject to Review | enhancement_filter | obtain apothic_enchanting:filtering_shelf | enhancement_sight |
| The Library Accepts Returns | enhancement_library | obtain apothic_enchanting:library | enhancement_basic |
| Extract the Value | enhancement_extract | obtain apothic_enchanting:extraction_tome | enhancement_library |
| An Inappropriate Amount of Sharpness | enhancement_enchant_finish | acknowledge | enhancement_library, enhancement_sight |
| The Equipment Is a Depreciating Asset | enhancement_salvage | obtain apotheosis:salvaging_table | enhancement_intro |
| Weaponised Financial Irresponsibility | enhancement_gem | obtain apotheosis:gem | enhancement_intro |
| A Cut Above the Budget | enhancement_cutting | obtain apotheosis:gem_cutting_table | enhancement_gem, enhancement_salvage |
| Finance Has Authorised a Hole | enhancement_socket | obtain apotheosis:sigil_of_socketing | enhancement_gem |
| Reverse the Investment | enhancement_withdraw | obtain apotheosis:sigil_of_withdrawal | enhancement_socket |
| Statistically Unreasonable | enhancement_forge | obtain apotheosis:simple_reforging_table | enhancement_salvage |
| Advanced Fiscal Irresponsibility | enhancement_reforge | obtain apotheosis:reforging_table | enhancement_forge |
| Materially Better Terms | enhancement_augment | obtain apotheosis:augmenting_table | enhancement_reforge |
| An Emergency Stop for Skeletons | enhancement_spawner | obtain apotheosis:redstone_control_spawner_rune | enhancement_salvage |
| Equipment Enhancement Acceptance Test | enhancement_affix_finish | acknowledge | enhancement_reforge, enhancement_cutting |
| Financial Hardship in Metallic Form | enhancement_atm | obtain allthemodium:allthemodium_ingot | enhancement_intro |
| Elevation of the Balance Sheet | enhancement_vibranium | obtain allthemodium:vibranium_ingot | enhancement_atm |
| The Name Was a Warning | enhancement_unobtainium | obtain allthemodium:unobtainium_ingot | enhancement_vibranium |

## IX · The Department of Nuclear Affairs

44 bundled quests.

| Quest | ID | Objective | Prerequisites |
| --- | --- | --- | --- |
| The Department of Nuclear Affairs | power_intro | acknowledge | None |
| An Infusion of Capital | power_infuser | obtain mekanism:metallurgic_infuser | power_intro |
| The Alloy Is Now a Policy | power_alloy | obtain mekanism:alloy_infused | power_infuser |
| Please Remain in Control | power_circuit | obtain mekanism:basic_control_circuit | power_infuser |
| Capacity for Misjudgement | power_cable | obtain mekanism:basic_universal_cable | power_alloy |
| Power Held in Reserve | power_cube | obtain mekanism:basic_energy_cube | power_cable |
| Move the Inventory Along | power_transporter | obtain mekanism:basic_logistical_transporter | power_circuit |
| Fluids Require Documentation | power_pipe | obtain mekanism:basic_mechanical_pipe | power_circuit |
| Ore Multiplication Through Administrative Error | power_enrich | obtain mekanism:enrichment_chamber | power_circuit |
| Parallel Paperwork | power_factory | obtain mekanism:basic_enriching_factory | power_enrich |
| Stronger Procurement Policy | power_reinforced | obtain mekanism:alloy_reinforced | power_enrich |
| Atomic Accounting | power_atomic | obtain mekanism:alloy_atomic | power_reinforced |
| We Found Two Products in the Water | power_separator | obtain mekanism:electrolytic_separator | power_pipe |
| The Third Opinion | power_purify | obtain mekanism:purification_chamber | power_separator, power_enrich |
| An Extra Process Step | power_inject | obtain mekanism:chemical_injection_chamber | power_purify |
| Liquidise the Assets | power_dissolve | obtain mekanism:chemical_dissolution_chamber | power_inject |
| Clean Financial Statements | power_wash | obtain mekanism:chemical_washer | power_dissolve |
| Crystallised Liability | power_crystal | obtain mekanism:chemical_crystallizer | power_wash |
| Digital Excavation Request | power_miner | obtain mekanism:digital_miner | power_atomic |
| The Geiger Counter Has Developed Anxiety | power_geiger | obtain mekanism:geiger_counter | power_circuit |
| Occupational Exposure II | power_dosimeter | obtain mekanism:dosimeter | power_geiger |
| Waste Has Its Own Department | power_waste | obtain mekanism:radioactive_waste_barrel | power_geiger |
| An Inconvenient Isotope | power_centrifuge | obtain mekanism:isotopic_centrifuge | power_waste |
| Daylight-Dependent Paperwork | power_activator | obtain mekanism:solar_neutron_activator | power_waste |
| Pellet Approval Board | power_prc | obtain mekanism:pressurized_reaction_chamber | power_centrifuge, power_activator |
| Batteries Have a Department | power_induction | obtain mekanism:induction_casing | power_cube |
| Capacity Is a Different Budget | power_cell | obtain mekanism:basic_induction_cell | power_induction |
| The Rate Limiter Has Arrived | power_provider | obtain mekanism:basic_induction_provider | power_cell |
| The Breeze Has a Budget | power_wind | obtain mekanismgenerators:wind_generator | power_intro |
| A Box of Consequences | power_casing | obtain mekanismgenerators:fission_reactor_casing | power_intro |
| Label Every Port | power_port | obtain mekanismgenerators:fission_reactor_port | power_casing |
| The Reactor Is Probably Fine | power_assembly | obtain mekanismgenerators:fission_fuel_assembly | power_port |
| We Have an Off Switch | power_scram | obtain mekanismgenerators:fission_reactor_logic_adapter | power_assembly |
| Steam Is a Deliverable | power_turbine | obtain mekanismgenerators:turbine_casing | power_port |
| There Must Be an Outlet | power_valve | obtain mekanismgenerators:turbine_valve | power_turbine |
| Your Island Is Now a Restricted Area | power_fission_test | acknowledge | power_scram, power_valve |
| The Sun Has Been Privatised | power_fusion | obtain mekanismgenerators:fusion_reactor_controller | power_fission_test |
| Focus on the Deliverable | power_focus | obtain mekanismgenerators:laser_focus_matrix | power_fusion |
| The Ignition Package | power_hohlraum | obtain mekanismgenerators:hohlraum | power_focus |
| Unlimited Power, Limited Judgement | power_fusion_test | acknowledge | power_hohlraum |
| Power Has Gone Remote | power_plug | obtain fluxnetworks:flux_plug | power_intro |
| Distribution Without a Cable Budget | power_point | obtain fluxnetworks:flux_point | power_plug |
| Reserve Power Is a Line Item | power_storage | obtain fluxnetworks:basic_flux_storage | power_point |
| Wireless Acceptance Test | power_flux_test | acknowledge | power_storage |

## X · Digitally Misplacing Your Net Worth

42 bundled quests.

| Quest | ID | Objective | Prerequisites |
| --- | --- | --- | --- |
| Digitally Misplacing Your Net Worth | digital_intro | acknowledge | None |
| A Clear Investment | digital_certus | obtain ae2:certus_quartz_crystal | digital_intro |
| A Charged Subject | digital_charged | obtain ae2:charged_certus_quartz_crystal | digital_certus |
| The Water Is Working | digital_fluix | obtain ae2:fluix_crystal | digital_charged |
| Printing Has Been Outsourced | digital_inscriber | obtain ae2:inscriber | digital_fluix |
| Logic Has Been Printed | digital_logic | obtain ae2:logic_processor | digital_inscriber |
| The Numbers Are in the Machine | digital_calculation | obtain ae2:calculation_processor | digital_inscriber |
| Engineering by Stamp | digital_engineering | obtain ae2:engineering_processor | digital_inscriber |
| The Power Has Been Accepted | digital_acceptor | obtain ae2:energy_acceptor | digital_fluix |
| Where the Inventory Went | digital_drive | obtain ae2:drive | digital_logic, digital_acceptor |
| A Small Amount of Everything | digital_cell | obtain ae2:item_storage_cell_1k | digital_drive |
| The Face of the Inventory | digital_terminal | obtain ae2:terminal | digital_cell |
| A Controller Has Been Appointed | digital_controller | obtain ae2:controller | digital_terminal, digital_engineering |
| The Channels Needed Their Own Channels | digital_p2p | obtain ae2:me_p2p_tunnel | digital_controller |
| Send It to the Computer | digital_import | obtain ae2:import_bus | digital_terminal |
| Return the Merchandise | digital_export | obtain ae2:export_bus | digital_terminal |
| External Affairs, Literally | digital_storage | obtain ae2:storage_bus | digital_terminal |
| Bookkeeping Acceptance Test | digital_storage_test | acknowledge | digital_import, digital_export, digital_storage |
| The Pattern Has Been Approved | digital_pattern_terminal | obtain ae2:pattern_encoding_terminal | digital_calculation, digital_terminal |
| The Pattern Has Been Distributed | digital_provider | obtain ae2:pattern_provider | digital_pattern_terminal |
| Molecular Middle Management | digital_assembler | obtain ae2:molecular_assembler | digital_provider |
| Time to Allocate Memory | digital_cpu | obtain ae2:1k_crafting_storage | digital_provider |
| A Remote Machine Did It | digital_processing | acknowledge | digital_cpu, digital_assembler |
| Digitise the Spill | digital_fluid_cell | obtain ae2:fluid_storage_cell_1k | digital_terminal |
| The Terminal Has Left the Building | digital_ap | obtain ae2:wireless_access_point | digital_terminal |
| Yes, It Works Over There | digital_wireless | obtain ae2:wireless_terminal | digital_ap |
| Digitally Misplacing Your Net Worth | digital_digital_finish | acknowledge | digital_processing, digital_storage_test |
| Pattern Approval From the Field | digital_wt | obtain ae2wtlib:wireless_pattern_encoding_terminal | digital_intro |
| Inventory Growth Required a Committee | digital_extended | obtain extendedae:ex_pattern_provider | digital_intro |
| More Molecules per Meeting | digital_ex_assembler | obtain extendedae:ex_molecular_assembler | digital_extended |
| A Larger Meeting Room | digital_matrix_frame | obtain extendedae:assembler_matrix_frame | digital_ex_assembler |
| Matrix Management | digital_matrix_crafter | obtain extendedae:assembler_matrix_crafter | digital_matrix_frame |
| More Advanced Than the Paperwork | digital_advanced | obtain advanced_ae:adv_pattern_provider | digital_intro |
| A Better Template for Mistakes | digital_advanced_encoding | obtain advanced_ae:adv_pattern_encoder | digital_advanced |
| Quantum Management | digital_quantum | obtain advanced_ae:quantum_crafter | digital_advanced_encoding |
| The Million-Unit Question | digital_mega | obtain megacells:item_storage_cell_1m | digital_intro |
| The Ocean Fits in a Drive | digital_mega_fluid | obtain megacells:fluid_storage_cell_1m | digital_mega |
| Chemicals Have an Address | digital_mega_chemical | obtain megacells:chemical_storage_cell_1m | digital_mega |
| A Lot of Instructions | digital_mega_provider | obtain megacells:mega_pattern_provider | digital_mega |
| The Grid Has Been Enlarged | digital_crafting | obtain extendedcrafting:basic_table | digital_intro |
| More Slots for More Mistakes | digital_advanced_table | obtain extendedcrafting:advanced_table | digital_crafting |
| Every Square Is Now a Liability | digital_ultimate_table | obtain extendedcrafting:ultimate_table | digital_advanced_table |
