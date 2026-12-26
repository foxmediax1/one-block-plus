# --------------------------------------------------
# ЖИТЕЛИ ДЕРЕВНИ
# --------------------------------------------------

summon minecraft:villager -39 49 -7
summon minecraft:villager -23 49 -18
summon minecraft:villager -23 49 12
summon minecraft:villager -48 49 12
summon minecraft:villager -3 49 -12

# --------------------------------------------------
# ФЕРМЕР НА ГРЯДКАХ
# --------------------------------------------------

summon minecraft:villager 0 49 -12 {
    PersistenceRequired:1b,
    VillagerData:{
        profession:"minecraft:farmer",
        level:2,
        type:"minecraft:plains"
    },
    Tags:["oneblockplus_intro_farmer"]
}

# --------------------------------------------------
# ЖИТЕЛЬ В РАЙОНЕ ПАСЕКИ
# --------------------------------------------------

summon minecraft:villager -9 49 20 {
    PersistenceRequired:1b,
    VillagerData:{
        profession:"minecraft:farmer",
        level:2,
        type:"minecraft:plains"
    },
    Tags:["oneblockplus_intro_beekeeper"]
}

# --------------------------------------------------
# ПЧЁЛЫ ВОЗЛЕ ПАСЕКИ
# --------------------------------------------------

summon minecraft:bee -48 50 -20
summon minecraft:bee -47 50 -19
summon minecraft:bee -49 50 -19

# --------------------------------------------------
# ЖИВОТНЫЕ В ЗАГОНЕ
# --------------------------------------------------

summon minecraft:cow 14 49 8
summon minecraft:cow 18 49 11

summon minecraft:sheep 14 49 12
summon minecraft:sheep 18 49 8

summon minecraft:chicken 16 49 10
summon minecraft:pig 16 49 12

tellraw @a {"text":"One Block+: жители и животные появились в деревне.","color":"green"}

# --------------------------------------------------
# ФИНАЛЬНЫЕ УКРАШЕНИЯ
# --------------------------------------------------

schedule function one-block-plus:cinematic/intro/build_details_in_dimension 20t replace