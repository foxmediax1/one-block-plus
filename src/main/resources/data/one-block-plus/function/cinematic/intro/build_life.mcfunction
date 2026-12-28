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
# ЖИТЕЛИ ДОПОЛНИТЕЛЬНЫХ ДОМОВ
# --------------------------------------------------

# Житель северо-западного жилого дома.
summon minecraft:villager ~-37 ~1 ~-37 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:farmer",level:2,type:"minecraft:plains"}}

# Пастух возле своего дома.
summon minecraft:villager ~-37 ~1 ~10 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:shepherd",level:2,type:"minecraft:plains"}}

# Библиотекарь.
summon minecraft:villager ~12 ~1 ~39 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:librarian",level:2,type:"minecraft:plains"}}

# Житель возле мясной лавки.
summon minecraft:villager ~35 ~1 ~-23 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:butcher",level:2,type:"minecraft:plains"}}

# Картограф возле восточного дома.
summon minecraft:villager ~45 ~1 ~13 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:cartographer",level:2,type:"minecraft:plains"}}

# Житель центральной площади.
summon minecraft:villager ~4 ~1 ~2 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:farmer",level:2,type:"minecraft:plains"}}

# --------------------------------------------------
# НОВЫЕ ЖИТЕЛИ ДВУХ ДОПОЛНИТЕЛЬНЫХ ДОМОВ
# --------------------------------------------------

# Бронник возле своего дома.
summon minecraft:villager ~-40 ~1 ~-6 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:armorer",level:2,type:"minecraft:plains"}}

# Мясник возле второй мясной лавки.
summon minecraft:villager ~1 ~1 ~-20 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:butcher",level:2,type:"minecraft:plains"}}

# --------------------------------------------------
# ФЕРМЕР НА ГРЯДКАХ
# --------------------------------------------------

summon minecraft:villager ~18 ~1 ~-12 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:farmer",level:2,type:"minecraft:plains"},Tags:["oneblockplus_intro_farmer"]}

# --------------------------------------------------
# ПЧЕЛОВОД ВОЗЛЕ ПАСЕКИ
# --------------------------------------------------

summon minecraft:villager ~18 ~1 ~23 {PersistenceRequired:1b,VillagerData:{profession:"minecraft:farmer",level:2,type:"minecraft:plains"},Tags:["oneblockplus_intro_beekeeper"]}

# --------------------------------------------------
# ПЧЁЛЫ ВОЗЛЕ УЛЬЕВ
# --------------------------------------------------

summon minecraft:bee ~12 ~2 ~20
summon minecraft:bee ~13 ~2 ~22

summon minecraft:bee ~16 ~2 ~23
summon minecraft:bee ~18 ~2 ~25

summon minecraft:bee ~20 ~2 ~23
summon minecraft:bee ~22 ~2 ~24

summon minecraft:bee ~24 ~2 ~23
summon minecraft:bee ~25 ~2 ~27

# --------------------------------------------------
# КОШКИ В ДЕРЕВНЕ
# --------------------------------------------------

# Кошка возле центральной площади.
summon minecraft:cat ~-4 ~1 ~7 {PersistenceRequired:1b}

# Кошка возле торговой зоны.
summon minecraft:cat ~25 ~1 ~-8 {PersistenceRequired:1b}

# Кошка возле западных домов.
summon minecraft:cat ~-35 ~1 ~14 {PersistenceRequired:1b}

# Кошка возле библиотеки.
summon minecraft:cat ~12 ~1 ~38 {PersistenceRequired:1b}

# --------------------------------------------------
# ЖИВОТНЫЕ В ЗАГОНЕ
# --------------------------------------------------

summon minecraft:cow ~32 ~1 ~8
summon minecraft:cow ~36 ~1 ~11

summon minecraft:sheep ~32 ~1 ~12
summon minecraft:sheep ~36 ~1 ~8

summon minecraft:chicken ~34 ~1 ~10
summon minecraft:pig ~34 ~1 ~12

# --------------------------------------------------
# ЗАВЕРШЕНИЕ
# --------------------------------------------------

tellraw @a {"text":"One Block+: жители, кошки, пчёлы и животные появились в деревне.","color":"green"}

function one-block-plus:cinematic/intro/build_details