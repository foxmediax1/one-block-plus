kill @e[tag=oneblockplus_meteor_three]

particle minecraft:explosion_emitter -23 54 12 0 0 0 0 1 force
particle minecraft:flame -23 54 12 1.5 1.0 1.5 0.08 100 force
particle minecraft:large_smoke -23 54 12 1.2 0.8 1.2 0.04 90 force

playsound minecraft:entity.generic.explode master @a -23 54 12 2.0 0.65
playsound minecraft:entity.lightning_bolt.thunder master @a -23 54 12 1.0 1.3

# Разрушение крыши третьего дома.
fill -29 54 7 -17 55 17 minecraft:air replace minecraft:spruce_planks

# Разрушение боковых стен.
fill -28 51 9 -28 53 15 minecraft:air replace minecraft:oak_planks
fill -18 51 9 -18 53 15 minecraft:air replace minecraft:oak_planks