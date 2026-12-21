
# ==================================================
# ЖИТЕЛИ
# ==================================================

# Житель около первого дома.
summon minecraft:villager -39 50 -5

# Житель около центральной площади.
summon minecraft:villager -23 50 -14

# Житель возле третьего дома.
summon minecraft:villager -22 50 12

# Житель возле цветочного поля.
summon minecraft:villager -48 49 12

# Ещё один житель около фермы.
summon minecraft:villager -5 50 -12

# ==================================================
# ПЧЁЛЫ
# ==================================================

summon minecraft:bee -55 50 11
summon minecraft:bee -53 50 14
summon minecraft:bee -51 50 10
summon minecraft:bee -49 50 15

# ==================================================
# ЖИВОТНЫЕ
# ==================================================

# Коровы.
summon minecraft:cow 5 49 17
summon minecraft:cow 8 49 19

# Овцы.
summon minecraft:sheep 12 49 16
summon minecraft:sheep 13 49 21

# Куры.
summon minecraft:chicken 5 49 22
summon minecraft:chicken 11 49 23

# Поросёнок.
summon minecraft:pig 14 49 13

# ==================================================
# ЗАВЕРШЕНИЕ ПОДГОТОВКИ
# ==================================================

scoreboard players set #intro oneblockplus-intro-state 2

tellraw @a {"text":"One Block+: деревня подготовлена.","color":"green"}
