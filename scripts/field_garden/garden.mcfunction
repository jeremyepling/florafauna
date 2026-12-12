# The four-way garden court and its paths
fill -8 63 -8 8 63 8 minecraft:polished_tuff
fill -7 63 -7 -2 63 -2 minecraft:packed_mud
fill 2 63 -7 7 63 -2 minecraft:packed_mud
fill -7 63 2 -2 63 7 minecraft:mud_bricks
fill 2 63 2 7 63 7 minecraft:mud_bricks
fill -8 63 -8 8 63 -8 minecraft:tuff_bricks
fill -8 63 8 8 63 8 minecraft:tuff_bricks
fill -8 63 -8 -8 63 8 minecraft:tuff_bricks
fill 8 63 -8 8 63 8 minecraft:tuff_bricks
fill -10 63 -1 10 63 1 minecraft:tuff_bricks
fill -1 63 -10 1 63 10 minecraft:tuff_bricks
fill 0 63 -10 0 63 -8 minecraft:cyan_terracotta
fill 8 63 0 10 63 0 minecraft:orange_terracotta
fill 0 63 8 0 63 10 minecraft:lime_terracotta
fill -10 63 0 -8 63 0 minecraft:purple_terracotta
fill -1 63 -1 1 63 1 minecraft:polished_tuff
setblock 0 63 0 minecraft:chiseled_tuff_bricks

# Open spruce pergola with copper trim over the four corners
fill -8 64 -8 -8 68 -8 minecraft:stripped_spruce_log[axis=y]
fill -8 64 8 -8 68 8 minecraft:stripped_spruce_log[axis=y]
fill 8 64 -8 8 68 -8 minecraft:stripped_spruce_log[axis=y]
fill 8 64 8 8 68 8 minecraft:stripped_spruce_log[axis=y]
setblock -8 64 -8 minecraft:chiseled_tuff_bricks
setblock -8 64 8 minecraft:chiseled_tuff_bricks
setblock 8 64 -8 minecraft:chiseled_tuff_bricks
setblock 8 64 8 minecraft:chiseled_tuff_bricks
fill -7 68 -8 7 68 -8 minecraft:stripped_spruce_log[axis=x]
fill -7 68 8 7 68 8 minecraft:stripped_spruce_log[axis=x]
fill -8 68 -7 -8 68 7 minecraft:stripped_spruce_log[axis=z]
fill 8 68 -7 8 68 7 minecraft:stripped_spruce_log[axis=z]
fill -7 68 -5 7 68 -5 minecraft:spruce_slab[type=top]
fill -7 68 5 7 68 5 minecraft:spruce_slab[type=top]
fill -7 68 0 7 68 0 minecraft:stripped_spruce_log[axis=x]
fill -8 69 -8 8 69 -8 minecraft:waxed_oxidized_cut_copper_slab
fill -8 69 8 8 69 8 minecraft:waxed_oxidized_cut_copper_slab
fill -8 69 -7 -8 69 7 minecraft:waxed_oxidized_cut_copper_slab
fill 8 69 -7 8 69 7 minecraft:waxed_oxidized_cut_copper_slab
fill -7 68 -7 -5 68 -6 minecraft:waxed_oxidized_copper_grate
fill 5 68 -7 7 68 -6 minecraft:waxed_oxidized_copper_grate
fill -7 68 6 -5 68 7 minecraft:waxed_oxidized_copper_grate
fill 5 68 6 7 68 7 minecraft:waxed_oxidized_copper_grate
setblock -5 68 -5 minecraft:spruce_planks
setblock 5 68 -5 minecraft:spruce_planks
setblock -5 68 5 minecraft:spruce_planks
setblock 5 68 5 minecraft:spruce_planks
setblock -5 67 -5 minecraft:lantern[hanging=true]
setblock 5 67 -5 minecraft:lantern[hanging=true]
setblock -5 67 5 minecraft:lantern[hanging=true]
setblock 5 67 5 minecraft:lantern[hanging=true]
setblock -4 67 0 minecraft:lantern[hanging=true]
setblock 4 67 0 minecraft:lantern[hanging=true]

# Welcome and directions, readable from the paths
summon minecraft:text_display 0.5 67 0.5 {Tags:["field_garden_title"],billboard:"center",view_range:0.6f,alignment:"center",background:0,shadow:1b,brightness:{block:15,sky:15},text:{text:"FloraFauna Field Garden",color:"#fff3cf",bold:1b},transformation:{scale:[1.25f,1.25f,1.25f],translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}
setblock -2 64 2 minecraft:spruce_sign[rotation=0]{front_text:{messages:["Start your bond","Blooms ahead","on the left","Craft here"],has_glowing_text:1b,color:"white"},is_waxed:1b}
setblock 2 64 2 minecraft:spruce_sign[rotation=0]{front_text:{messages:["Grow your base","Threadroot ahead","on the right","Supplies here"],has_glowing_text:1b,color:"white"},is_waxed:1b}
setblock 2 64 -8 minecraft:spruce_sign[rotation=0]{front_text:{messages:["North","Recovery","",""],has_glowing_text:1b,color:"white"},back_text:{messages:["Recovery","Garden ahead","",""],has_glowing_text:1b,color:"white"},is_waxed:1b}
setblock 8 64 2 minecraft:spruce_sign[rotation=4]{front_text:{messages:["East","Transport","",""],has_glowing_text:1b,color:"white"},back_text:{messages:["Transport","Garden ahead","",""],has_glowing_text:1b,color:"white"},is_waxed:1b}
setblock -2 64 8 minecraft:spruce_sign[rotation=8]{front_text:{messages:["South","Storage","",""],has_glowing_text:1b,color:"white"},back_text:{messages:["Storage","Garden ahead","",""],has_glowing_text:1b,color:"white"},is_waxed:1b}
setblock -8 64 -2 minecraft:spruce_sign[rotation=12]{front_text:{messages:["West","Creatures","",""],has_glowing_text:1b,color:"white"},back_text:{messages:["Creatures","Garden ahead","",""],has_glowing_text:1b,color:"white"},is_waxed:1b}

# Two raised beds with harvestable plants
fill -7 64 -7 -3 64 -4 minecraft:mud_bricks
fill -6 64 -6 -4 64 -5 minecraft:dirt
setblock -6 65 -5 florafauna:resonant_bloom
setblock -4 65 -5 florafauna:resonant_bloom
setblock -5 65 -6 florafauna:resonant_bloom
setblock -6 65 -6 minecraft:allium
setblock -4 65 -6 minecraft:azure_bluet
setblock -7 65 -7 minecraft:potted_flowering_azalea_bush
setblock -3 65 -7 minecraft:potted_flowering_azalea_bush
setblock -5 64 -3 minecraft:spruce_sign[rotation=0]{front_text:{messages:["Resonant Bloom","Break one bloom","Eat one pollen","Save the other"],has_glowing_text:1b,color:"white"},is_waxed:1b}
fill 3 64 -7 7 64 -4 minecraft:mud_bricks
fill 4 64 -6 6 64 -5 minecraft:dirt
setblock 4 65 -5 florafauna:threadroot
setblock 6 65 -5 florafauna:threadroot
setblock 5 65 -6 florafauna:threadroot
setblock 4 65 -6 minecraft:dandelion
setblock 6 65 -6 minecraft:dandelion
setblock 3 65 -7 minecraft:potted_azalea_bush
setblock 7 65 -7 minecraft:potted_azalea_bush
setblock 4 64 -3 minecraft:spruce_sign[rotation=0]{front_text:{messages:["Craft Threadroot","Spare pollen +","a dandelion","from this bed"],has_glowing_text:1b,color:"white"},is_waxed:1b}
setblock 6 64 -3 minecraft:spruce_sign[rotation=0]{front_text:{messages:["Grow Threadroot","Use bone meal","Pick up roots","to learn recipes"],has_glowing_text:1b,color:"white"},is_waxed:1b}

# The west workbench and a clear apron for placing your chamber
setblock -3 64 3 minecraft:crafting_table
setblock -4 64 3 minecraft:barrel[facing=north]{CustomName:"Bonding Supplies"}
item replace block -4 64 3 container.0 with minecraft:oak_planks 32
item replace block -4 64 3 container.1 with minecraft:white_wool 8
item replace block -4 64 3 container.2 with minecraft:baked_potato 24
item replace block -4 64 3 container.3 with minecraft:iron_pickaxe
setblock -4 65 3 minecraft:spruce_sign[rotation=0]{front_text:{messages:["Cocoon Chamber","Pollen + oak plank","+ white wool","Place it and Bind"],has_glowing_text:1b,color:"white"},back_text:{messages:["Cocoon Chamber","Pollen + oak plank","+ white wool","Place it and Bind"],has_glowing_text:1b,color:"white"},is_waxed:1b}

# Raw ingredients for the living machines, barriers, and the mob bond
setblock 3 64 3 minecraft:barrel[facing=north]{CustomName:"Automation Supplies"}
item replace block 3 64 3 container.0 with minecraft:bone_meal 32
item replace block 3 64 3 container.1 with minecraft:dandelion 8
item replace block 3 64 3 container.2 with minecraft:oak_planks 32
item replace block 3 64 3 container.3 with minecraft:copper_ingot 24
item replace block 3 64 3 container.4 with minecraft:iron_ingot 16
item replace block 3 64 3 container.5 with minecraft:string 16
item replace block 3 64 3 container.6 with minecraft:iron_bars 18
item replace block 3 64 3 container.7 with minecraft:redstone 8
item replace block 3 64 3 container.8 with minecraft:oak_fence 8
item replace block 3 64 3 container.9 with minecraft:stone 8
item replace block 3 64 3 container.10 with minecraft:obsidian 8
item replace block 3 64 3 container.11 with minecraft:diamond 2
item replace block 3 64 3 container.12 with minecraft:leather 8
item replace block 3 64 3 container.13 with minecraft:glass 8
item replace block 3 64 3 container.14 with minecraft:red_mushroom 8
item replace block 3 64 3 container.15 with minecraft:brown_mushroom 8
item replace block 3 64 3 container.16 with minecraft:wheat_seeds 8
item replace block 3 64 3 container.17 with minecraft:stick 8
setblock 3 65 3 minecraft:spruce_sign[rotation=0]{front_text:{messages:["Craft supplies","Take bone meal","for Threadroot","Recipes at table"],has_glowing_text:1b,color:"white"},back_text:{messages:["Craft supplies","Take bone meal","for Threadroot","Recipes at table"],has_glowing_text:1b,color:"white"},is_waxed:1b}

# Seating and low garden trim around the west and east aprons
fill -7 64 3 -7 64 5 minecraft:spruce_stairs[facing=west]
fill 7 64 3 7 64 5 minecraft:spruce_stairs[facing=east]
setblock -7 64 2 minecraft:mud_bricks
setblock -7 65 2 minecraft:potted_azalea_bush
setblock 7 64 2 minecraft:mud_bricks
setblock 7 65 2 minecraft:potted_azalea_bush
fill -7 64 7 -5 64 7 minecraft:flowering_azalea_leaves[persistent=true]
fill 5 64 7 7 64 7 minecraft:flowering_azalea_leaves[persistent=true]
