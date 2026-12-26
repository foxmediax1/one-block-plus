# --------------------------------------------------
# НАЧАЛО КАТАСТРОФЫ
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

# --------------------------------------------------
# ПОМЕЧАЕМ ВСЕХ ЖИТЕЛЕЙ ДЕРЕВНИ
# --------------------------------------------------

tag @e[type=minecraft:villager,x=-82,y=-64,z=-64,dx=128,dy=384,dz=128] add oneblockplus_intro_villager

# Ускоряем жителей: они начинают убегать от угроз.
effect give @e[tag=oneblockplus_intro_villager] minecraft:speed 45 1 true

# Короткая подсветка для визуального акцента паники.
effect give @e[tag=oneblockplus_intro_villager] minecraft:glowing 8 0 true

# --------------------------------------------------
# ПОЯВЛЕНИЕ ИСТОЧНИКОВ ПАНИКИ
# --------------------------------------------------

execute as @e[type=minecraft:villager,tag=oneblockplus_intro_villager,limit=6,sort=random] at @s run summon minecraft:zombie ~6 ~1 ~6 {PersistenceRequired:1b,Tags:["oneblockplus_intro_panic_source"]}

# --------------------------------------------------
# ЗВУКОВОЕ ОФОРМЛЕНИЕ
# --------------------------------------------------

execute as @e[tag=oneblockplus_intro_panic_source] at @s run playsound minecraft:entity.zombie.ambient master @a ~ ~ ~ 1.0 0.65

playsound minecraft:entity.villager.no master @a -18 70 0 1.4 0.65

# --------------------------------------------------
# ЗАВЕРШЕНИЕ
# --------------------------------------------------

tellraw @a {"text":"One Block+: катастрофа началась...","color":"dark_red"}