# --------------------------------------------------
# НАЧАЛО КАТАСТРОФЫ
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

# --------------------------------------------------
# ПОМЕЧАЕМ ЖИТЕЛЕЙ ДЕРЕВНИ
# --------------------------------------------------

tag @e[type=minecraft:villager,x=-82,y=-64,z=-64,dx=128,dy=384,dz=128] add oneblockplus_intro_villager

# --------------------------------------------------
# ПАНИКА
# --------------------------------------------------

effect give @e[tag=oneblockplus_intro_villager] minecraft:speed 45 1 true
effect give @e[tag=oneblockplus_intro_villager] minecraft:glowing 8 0 true

# --------------------------------------------------
# УДАЛЯЕМ ОСТАТКИ СТАРОЙ ВОЛНЫ
# --------------------------------------------------

kill @e[tag=oneblockplus_intro_zombie]

# --------------------------------------------------
# ПЕРВАЯ ВОЛНА ЗОМБИ
# --------------------------------------------------

execute as @e[type=minecraft:villager,tag=oneblockplus_intro_villager,limit=10,sort=random] at @s run summon minecraft:zombie ~7 ~1 ~3 {PersistenceRequired:1b,Tags:["oneblockplus_intro_panic_source","oneblockplus_intro_zombie"]}

# --------------------------------------------------
# ВТОРАЯ ВОЛНА ЗОМБИ
# --------------------------------------------------

execute as @e[type=minecraft:villager,tag=oneblockplus_intro_villager,limit=10,sort=random] at @s run summon minecraft:zombie ~-7 ~1 ~-3 {PersistenceRequired:1b,Tags:["oneblockplus_intro_panic_source","oneblockplus_intro_zombie"]}

# --------------------------------------------------
# УСКОРЯЕМ ЗОМБИ
# --------------------------------------------------

effect give @e[tag=oneblockplus_intro_zombie] minecraft:speed 45 1 true
effect give @e[tag=oneblockplus_intro_zombie] minecraft:glowing 8 0 true

# --------------------------------------------------
# ЗВУКОВОЕ ОФОРМЛЕНИЕ
# --------------------------------------------------

execute as @e[tag=oneblockplus_intro_zombie] at @s run playsound minecraft:entity.zombie.ambient master @a ~ ~ ~ 1.0 0.65

playsound minecraft:entity.villager.no master @a -18 70 0 1.4 0.65

# --------------------------------------------------
# ЗАВЕРШЕНИЕ
# --------------------------------------------------

tellraw @a {"text":"One Block+: на деревню напали зомби!","color":"dark_red"}