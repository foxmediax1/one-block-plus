kill @e[tag=oneblockplus_meteor_two]

particle minecraft:explosion_emitter -23 54 -18 0 0 0 0 1 force
particle minecraft:flame -23 54 -18 1.5 1.0 1.5 0.08 100 force
particle minecraft:large_smoke -23 54 -18 1.2 0.8 1.2 0.04 90 force

playsound minecraft:entity.generic.explode master @a -23 54 -18 2.0 0.65
playsound minecraft:entity.lightning_bolt.thunder master @a -23 54 -18 1.0 1.3

# Разрушение крыши второго дома.
fill -29 54 -23 -17 55 -13 minecraft:air replace minecraft:dark_oak_planks

# Разрушение боковых стен.
fill -28 51 -21 -28 53 -15 minecraft:air replace minecraft:spruce_planks
fill -18 51 -21 -18 53 -15 minecraft:air replace minecraft:spruce_planks