# --------------------------------------------------
# ЖИТЕЛИ ДЕРЕВНИ
# --------------------------------------------------

summon minecraft:villager ~-21 ~1 ~-7
summon minecraft:villager ~-5 ~1 ~-18
summon minecraft:villager ~-5 ~1 ~12
summon minecraft:villager ~-30 ~1 ~12
summon minecraft:villager ~15 ~1 ~-12

# --------------------------------------------------
# ФЕРМЕР НА ГРЯДКАХ
# --------------------------------------------------

summon minecraft:villager ~18 ~1 ~-12 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:farmer",level:2,type:"minecraft:plains"},Tags:["oneblockplus_intro_farmer"]}

# --------------------------------------------------
# ЖИТЕЛЬ В РАЙОНЕ ПАСЕКИ
# --------------------------------------------------

summon minecraft:villager ~9 ~1 ~20 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:farmer",level:2,type:"minecraft:plains"},Tags:["oneblockplus_intro_beekeeper"]}

# --------------------------------------------------
# ПЧЁЛЫ ВОЗЛЕ ПАСЕКИ
# --------------------------------------------------

summon minecraft:bee ~-30 ~2 ~-20
summon minecraft:bee ~-29 ~2 ~-19
summon minecraft:bee ~-31 ~2 ~-19

# --------------------------------------------------
# ЖИВОТНЫЕ В ЗАГОНЕ
# --------------------------------------------------

summon minecraft:cow ~32 ~1 ~8
summon minecraft:cow ~36 ~1 ~11

summon minecraft:sheep ~32 ~1 ~12
summon minecraft:sheep ~36 ~1 ~8

summon minecraft:chicken ~34 ~1 ~10
summon minecraft:pig ~34 ~1 ~12

tellraw @a {"text":"One Block+: жители и животные появились в деревне.","color":"green"}

# --------------------------------------------------
# ФИНАЛЬНЫЕ УКРАШЕНИЯ
# --------------------------------------------------

schedule function one-block-plus:cinematic/intro/build_details_in_dimension 20t replace