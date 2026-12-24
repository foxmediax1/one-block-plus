# Убираем последний блок и его отложенные эффекты.
function one-block-plus:cinematic/intro/reveal_one_block_cleanup

# Удаляем временных зомби.
kill @e[tag=oneblockplus_intro_panic_source]

# Удаляем временных эндерменов.
kill @e[tag=oneblockplus_intro_enderman]

# На случай прерывания сцены удаляем метеориты в полёте.
kill @e[type=minecraft:falling_block,tag=oneblockplus_intro_meteor]

# Убираем ускорение с жителей.
effect clear @e[tag=oneblockplus_intro_villager] minecraft:speed

# Убираем временные метки.
tag @e[tag=oneblockplus_intro_villager] remove oneblockplus_intro_villager