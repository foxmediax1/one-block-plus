# Удаляем временных зомби.
kill @e[tag=oneblockplus_intro_panic_source]

# Удаляем временных эндерменов.
kill @e[tag=oneblockplus_intro_enderman]

# Убираем ускорение с жителей.
effect clear @e[tag=oneblockplus_intro_villager] minecraft:speed

# Убираем временные метки.
tag @e[tag=oneblockplus_intro_villager] remove oneblockplus_intro_villager