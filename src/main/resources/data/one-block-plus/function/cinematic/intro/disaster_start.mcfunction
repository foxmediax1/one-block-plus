# --------------------------------------------------
# НАЧАЛО КАТАСТРОФЫ
# --------------------------------------------------

# Страховые проверки: катастрофа запускается
# исключительно в измерении вступительной сцены.

execute unless dimension one-block-plus:cinematic_world run return 0

# --------------------------------------------------
# ПОМЕЧАЕМ ВСЕХ ЖИТЕЛЕЙ ДЕРЕВНИ
# --------------------------------------------------

# Область поиска соответствует радиусу обнаружения
# построек стандартной деревни вокруг центра (-18, 0).

tag @e[
    type=minecraft:villager,
    x=-82,
    y=-64,
    z=-64,
    dx=128,
    dy=384,
    dz=128
] add oneblockplus_intro_villager

# Ускоряем жителей: они начинают убегать от угроз.
effect give @e[tag=oneblockplus_intro_villager] minecraft:speed 45 1 true

# Короткая подсветка для визуального акцента паники.
effect give @e[tag=oneblockplus_intro_villager] minecraft:glowing 8 0 true

# --------------------------------------------------
# ПОЯВЛЕНИЕ ИСТОЧНИКОВ ПАНИКИ
# --------------------------------------------------

# Зомби появляются возле реальных жителей,
# а не в заранее заданных координатах старых домов.
#
# Позиция каждого моба вычисляется относительно
# выбранного жителя. Высота также берётся от него.

execute as @e[
    type=minecraft:villager,
    tag=oneblockplus_intro_villager,
    limit=6,
    sort=random
] at @s run summon minecraft:zombie ~6 ~1 ~6 {
    PersistenceRequired:1b,
    Tags:["oneblockplus_intro_panic_source"]
}

# --------------------------------------------------
# ЗВУКОВОЕ ОФОРМЛЕНИЕ
# --------------------------------------------------

# Звуки возле появившихся угроз.
execute as @e[tag=oneblockplus_intro_panic_source] at @s run playsound minecraft:entity.zombie.ambient master @a ~ ~ ~ 1.0 0.65

# Дополнительный общий тревожный звук.
playsound minecraft:entity.villager.no master @a -18 70 0 1.4 0.65

# --------------------------------------------------
# ЗАВЕРШЕНИЕ
# --------------------------------------------------

tellraw @a {
    "text":"One Block+: катастрофа началась...",
    "color":"dark_red"
}