# Убираем падающие блоки первого метеорита.
kill @e[tag=oneblockplus_meteor_one]

# Вспышка удара.
particle minecraft:explosion_emitter -39 54 -7 0 0 0 0 1 force
particle minecraft:flame -39 54 -7 1.5 1.0 1.5 0.08 100 force
particle minecraft:large_smoke -39 54 -7 1.2 0.8 1.2 0.04 90 force

playsound minecraft:entity.generic.explode master @a -39 54 -7 2.0 0.65
playsound minecraft:entity.lightning_bolt.thunder master @a -39 54 -7 1.0 1.3

# Разрушение крыши первого дома.
fill -45 54 -12 -33 55 -2 minecraft:air replace minecraft:spruce_planks

# Разрушение частей боковых стен.
fill -44 51 -10 -44 53 -4 minecraft:air replace minecraft:oak_planks
fill -34 51 -10 -34 53 -4 minecraft:air replace minecraft:oak_planks