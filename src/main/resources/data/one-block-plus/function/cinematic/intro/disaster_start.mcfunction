# Помечаем жителей деревни.
tag @e[type=minecraft:villager,x=-64,y=48,z=-32,dx=90,dy=8,dz=64] add oneblockplus_intro_villager

# Ускоряем жителей, чтобы паника выглядела заметнее.
effect give @e[tag=oneblockplus_intro_villager] minecraft:speed 45 1 true

# Источники паники возле домов.
summon minecraft:zombie -42 49 -7 {Silent:1b,PersistenceRequired:1b,Tags:["oneblockplus_intro_panic_source"]}
summon minecraft:zombie -26 49 -18 {Silent:1b,PersistenceRequired:1b,Tags:["oneblockplus_intro_panic_source"]}
summon minecraft:zombie -26 49 12 {Silent:1b,PersistenceRequired:1b,Tags:["oneblockplus_intro_panic_source"]}
summon minecraft:zombie -6 49 -12 {Silent:1b,PersistenceRequired:1b,Tags:["oneblockplus_intro_panic_source"]}

playsound minecraft:entity.zombie.ambient master @a -23 49 0 1.0 0.65
playsound minecraft:entity.zombie.ambient master @a -39 49 -7 0.8 0.8