execute as @e[type=minecraft:falling_block,tag=oneblockplus_intro_meteor] at @s run particle minecraft:flame ~ ~ ~ 0.15 0.15 0.15 0.025 5 force

execute as @e[type=minecraft:falling_block,tag=oneblockplus_intro_meteor] at @s run particle minecraft:large_smoke ~ ~ ~ 0.12 0.12 0.12 0.01 4 force

# Повторяем, пока хотя бы один метеорит находится в полёте.
execute if entity @e[type=minecraft:falling_block,tag=oneblockplus_intro_meteor] run schedule function one-block-plus:cinematic/intro/meteor_trail 2t replace