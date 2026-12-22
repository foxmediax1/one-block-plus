# Появление эндерменов.
summon minecraft:enderman -47 49 -8 {PersistenceRequired:1b,Tags:["oneblockplus_intro_enderman"]}
summon minecraft:enderman -31 49 -18 {PersistenceRequired:1b,Tags:["oneblockplus_intro_enderman"]}
summon minecraft:enderman -31 49 12 {PersistenceRequired:1b,Tags:["oneblockplus_intro_enderman"]}
summon minecraft:enderman -5 49 -8 {PersistenceRequired:1b,Tags:["oneblockplus_intro_enderman"]}

# Подсветка для зрелищности.
effect give @e[tag=oneblockplus_intro_enderman] minecraft:glowing 45 0 true

# Эффекты появления.
particle minecraft:portal -47 50 -8 0.6 1.0 0.6 0.25 55 force
particle minecraft:portal -31 50 -18 0.6 1.0 0.6 0.25 55 force
particle minecraft:portal -31 50 12 0.6 1.0 0.6 0.25 55 force
particle minecraft:portal -5 50 -8 0.6 1.0 0.6 0.25 55 force

playsound minecraft:entity.enderman.teleport master @a -47 50 -8 1.5 0.65
playsound minecraft:entity.enderman.teleport master @a -31 50 -18 1.5 0.65
playsound minecraft:entity.enderman.teleport master @a -31 50 12 1.5 0.65
playsound minecraft:entity.enderman.teleport master @a -5 50 -8 1.5 0.65