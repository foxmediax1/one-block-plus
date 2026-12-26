particle minecraft:portal -23 52 -14 1.5 1.0 1.5 0.2 80 force
particle minecraft:large_smoke -23 52 -14 1.0 0.8 1.0 0.04 65 force

playsound minecraft:entity.enderman.teleport master @a -23 52 -14 1.8 0.6
playsound minecraft:entity.generic.explode master @a -23 52 -14 1.2 0.8

# Эндермены выбивают переднюю стену второго дома.
fill -27 49 -14 -19 53 -14 minecraft:air replace minecraft:spruce_planks

# Дополнительно повреждают освещение.
execute positioned -20 49 -20 run fill ~ ~ ~ ~ ~3 ~ minecraft:air replace minecraft:oak_fence