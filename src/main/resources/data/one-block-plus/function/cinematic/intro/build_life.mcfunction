# --------------------------------------------------
# ЖИТЕЛИ ДЕРЕВНИ
# --------------------------------------------------

# Жители центральных улиц.
summon minecraft:villager ~-21 ~1 ~-7
summon minecraft:villager ~-5 ~1 ~-18
summon minecraft:villager ~-5 ~1 ~12
summon minecraft:villager ~-30 ~1 ~12
summon minecraft:villager ~15 ~1 ~-12

# --------------------------------------------------
# ЖИТЕЛИ СТАРЫХ ДОМОВ
# --------------------------------------------------

summon minecraft:villager ~-37 ~1 ~-37 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:farmer",level:2,type:"minecraft:plains"}}

summon minecraft:villager ~-37 ~1 ~10 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:shepherd",level:2,type:"minecraft:plains"}}

summon minecraft:villager ~12 ~1 ~39 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:librarian",level:2,type:"minecraft:plains"}}

summon minecraft:villager ~35 ~1 ~-23 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:butcher",level:2,type:"minecraft:plains"}}

summon minecraft:villager ~45 ~1 ~13 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:cartographer",level:2,type:"minecraft:plains"}}

summon minecraft:villager ~4 ~1 ~2 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:farmer",level:2,type:"minecraft:plains"}}

summon minecraft:villager ~-40 ~1 ~-6 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:armorer",level:2,type:"minecraft:plains"}}

summon minecraft:villager ~1 ~1 ~-20 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:butcher",level:2,type:"minecraft:plains"}}

# --------------------------------------------------
# ЖИТЕЛИ ДОБАВЛЕННЫХ ДОМОВ
# --------------------------------------------------

# Житель северо-западного дома.
summon minecraft:villager ~-10 ~1 ~-25 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:cleric",level:2,type:"minecraft:plains"}}

# Житель южного дома.
summon minecraft:villager ~14 ~1 ~38 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:farmer",level:2,type:"minecraft:plains"}}

# Житель восточного дома.
summon minecraft:villager ~50 ~1 ~10 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:fisherman",level:2,type:"minecraft:plains"}}

# --------------------------------------------------
# ДОПОЛНИТЕЛЬНЫЕ ЖИТЕЛИ УЛИЦ
# --------------------------------------------------

summon minecraft:villager ~-14 ~1 ~-9 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:fletcher",level:2,type:"minecraft:plains"}}

summon minecraft:villager ~24 ~1 ~-7 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:cartographer",level:2,type:"minecraft:plains"}}

summon minecraft:villager ~-2 ~1 ~18 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:shepherd",level:2,type:"minecraft:plains"}}

summon minecraft:villager ~41 ~1 ~20 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:armorer",level:2,type:"minecraft:plains"}}

# --------------------------------------------------
# ФЕРМЕР НА ГРЯДКАХ
# --------------------------------------------------

summon minecraft:villager ~18 ~1 ~-12 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:farmer",level:2,type:"minecraft:plains"},Tags:["oneblockplus_intro_farmer"]}

# --------------------------------------------------
# ПЧЕЛОВОД ВОЗЛЕ ПАСЕКИ
# --------------------------------------------------

summon minecraft:villager ~18 ~1 ~23 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:farmer",level:2,type:"minecraft:plains"},Tags:["oneblockplus_intro_beekeeper"]}

# --------------------------------------------------
# ПЧЁЛЫ
# --------------------------------------------------

summon minecraft:bee ~12 ~2 ~20
summon minecraft:bee ~13 ~2 ~22
summon minecraft:bee ~16 ~2 ~23
summon minecraft:bee ~18 ~2 ~25
summon minecraft:bee ~20 ~2 ~23
summon minecraft:bee ~22 ~2 ~24
summon minecraft:bee ~24 ~2 ~23
summon minecraft:bee ~25 ~2 ~27

# Дополнительные пчёлы у цветочной рощи.
summon minecraft:bee ~10 ~2 ~24
summon minecraft:bee ~15 ~2 ~29
summon minecraft:bee ~27 ~2 ~25
summon minecraft:bee ~29 ~2 ~20

# --------------------------------------------------
# КОШКИ
# --------------------------------------------------

summon minecraft:cat ~-4 ~1 ~7 {PersistenceRequired:1b}
summon minecraft:cat ~25 ~1 ~-8 {PersistenceRequired:1b}
summon minecraft:cat ~-35 ~1 ~14 {PersistenceRequired:1b}
summon minecraft:cat ~12 ~1 ~38 {PersistenceRequired:1b}
summon minecraft:cat ~-16 ~1 ~-30 {PersistenceRequired:1b}
summon minecraft:cat ~42 ~1 ~30 {PersistenceRequired:1b}

# --------------------------------------------------
# ЖИВОТНЫЕ В ЗАГОНЕ
# --------------------------------------------------

summon minecraft:cow ~32 ~1 ~8 {PersistenceRequired:1b}
summon minecraft:cow ~36 ~1 ~11 {PersistenceRequired:1b}
summon minecraft:cow ~38 ~1 ~9 {PersistenceRequired:1b}

summon minecraft:sheep ~32 ~1 ~12 {PersistenceRequired:1b}
summon minecraft:sheep ~36 ~1 ~8 {PersistenceRequired:1b}
summon minecraft:sheep ~39 ~1 ~12 {PersistenceRequired:1b}

summon minecraft:chicken ~34 ~1 ~10 {PersistenceRequired:1b}
summon minecraft:chicken ~35 ~1 ~14 {PersistenceRequired:1b}

summon minecraft:pig ~34 ~1 ~12 {PersistenceRequired:1b}
summon minecraft:pig ~39 ~1 ~14 {PersistenceRequired:1b}

# --------------------------------------------------
# ЛОШАДИ И ОСЁЛ ВОЗЛЕ КОНЮШНИ
# --------------------------------------------------

summon minecraft:horse ~-5 ~1 ~40 {PersistenceRequired:1b}
summon minecraft:horse ~-1 ~1 ~41 {PersistenceRequired:1b}
summon minecraft:donkey ~-9 ~1 ~42 {PersistenceRequired:1b}

# --------------------------------------------------
# ДОПОЛНИТЕЛЬНЫЕ ЖИВОТНЫЕ НА ОКРАИНЕ
# --------------------------------------------------

summon minecraft:rabbit ~-38 ~1 ~34 {PersistenceRequired:1b}
summon minecraft:rabbit ~-34 ~1 ~37 {PersistenceRequired:1b}
summon minecraft:fox ~44 ~1 ~-46 {PersistenceRequired:1b}

# --------------------------------------------------
# ЗАЩИТНИК ДЕРЕВНИ
# --------------------------------------------------

summon minecraft:iron_golem ~-8 ~1 ~2 {PersistenceRequired:1b}

# --------------------------------------------------
# ЗАВЕРШЕНИЕ
# --------------------------------------------------

tellraw @a {"text":"One Block+: жители, пчёлы, кошки, лошади и животные появились в деревне.","color":"green"}

function one-block-plus:cinematic/intro/build_details