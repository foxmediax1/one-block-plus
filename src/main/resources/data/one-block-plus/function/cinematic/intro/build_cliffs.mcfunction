
# ==================================================
# ФОРМИРОВАНИЕ ЕСТЕСТВЕННОГО КОНТУРА ОСТРОВА
# Центр острова: X -16, Z 0
# Убираем прямоугольные выступы по краям
# ==================================================

# Северная оконечность
fill -46 36 28 14 48 28 minecraft:air

fill -46 36 27 -28 48 27 minecraft:air
fill -4 36 27 14 48 27 minecraft:air
fill -46 36 -27 -28 48 -27 minecraft:air
fill -4 36 -27 14 48 -27 minecraft:air

# Северо-восточные и северо-западные края
fill -46 36 25 -37 48 25 minecraft:air
fill 5 36 25 14 48 25 minecraft:air
fill -46 36 -25 -37 48 -25 minecraft:air
fill 5 36 -25 14 48 -25 minecraft:air

fill -46 36 26 -33 48 26 minecraft:air
fill 1 36 26 14 48 26 minecraft:air
fill -46 36 -26 -33 48 -26 minecraft:air
fill 1 36 -26 14 48 -26 minecraft:air

# Боковые части северной зоны
fill -52 36 23 -43 48 23 minecraft:air
fill 11 36 23 20 48 23 minecraft:air
fill -52 36 -23 -43 48 -23 minecraft:air
fill 11 36 -23 20 48 -23 minecraft:air

fill -52 36 24 -40 48 24 minecraft:air
fill 8 36 24 20 48 24 minecraft:air
fill -52 36 -24 -40 48 -24 minecraft:air
fill 8 36 -24 20 48 -24 minecraft:air

# Средние боковые края
fill -52 36 22 -43 48 22 minecraft:air
fill 11 36 22 20 48 22 minecraft:air
fill -52 36 -22 -43 48 -22 minecraft:air
fill 11 36 -22 20 48 -22 minecraft:air

fill -52 36 21 -46 48 21 minecraft:air
fill 14 36 21 20 48 21 minecraft:air
fill -52 36 -21 -46 48 -21 minecraft:air
fill 14 36 -21 20 48 -21 minecraft:air

fill -52 36 20 -47 48 20 minecraft:air
fill 15 36 20 20 48 20 minecraft:air
fill -52 36 -20 -47 48 -20 minecraft:air
fill 15 36 -20 20 48 -20 minecraft:air

fill -52 36 19 -48 48 19 minecraft:air
fill 16 36 19 20 48 19 minecraft:air
fill -52 36 -19 -48 48 -19 minecraft:air
fill 16 36 -19 20 48 -19 minecraft:air

fill -52 36 18 -50 48 18 minecraft:air
fill 18 36 18 20 48 18 minecraft:air
fill -52 36 -18 -50 48 -18 minecraft:air
fill 18 36 -18 20 48 -18 minecraft:air

# Сужение контура возле северной части центра
fill -58 36 17 -50 48 17 minecraft:air
fill 18 36 17 26 48 17 minecraft:air
fill -58 36 -17 -50 48 -17 minecraft:air
fill 18 36 -17 26 48 -17 minecraft:air

fill -58 36 16 -52 48 16 minecraft:air
fill 20 36 16 26 48 16 minecraft:air
fill -58 36 -16 -52 48 -16 minecraft:air
fill 20 36 -16 26 48 -16 minecraft:air

# Боковые скругления
fill -58 36 15 -53 48 15 minecraft:air
fill 21 36 15 26 48 15 minecraft:air
fill -58 36 -15 -53 48 -15 minecraft:air
fill 21 36 -15 26 48 -15 minecraft:air

fill -58 36 14 -54 48 14 minecraft:air
fill 22 36 14 26 48 14 minecraft:air
fill -58 36 -14 -54 48 -14 minecraft:air
fill 22 36 -26 26 48 -26 minecraft:air

# Крайние боковые углы
fill -58 36 13 -54 48 13 minecraft:air
fill 22 36 13 26 48 13 minecraft:air
fill -58 36 -13 -54 48 -13 minecraft:air
fill 22 36 -13 26 48 -13 minecraft:air

fill -58 36 12 -55 48 12 minecraft:air
fill 23 36 12 26 48 12 minecraft:air
fill -58 36 -12 -55 48 -12 minecraft:air
fill 23 36 -12 26 48 -12 minecraft:air

fill -58 36 11 -56 48 11 minecraft:air
fill 24 36 11 26 48 11 minecraft:air
fill -58 36 -11 -56 48 -11 minecraft:air
fill 24 36 -11 26 48 -11 minecraft:air

fill -58 36 10 -56 48 10 minecraft:air
fill 24 36 10 26 48 10 minecraft:air
fill -58 36 -10 -56 48 -10 minecraft:air
fill 24 36 -10 26 48 -10 minecraft:air

fill -58 36 9 -57 48 9 minecraft:air
fill 25 36 9 26 48 9 minecraft:air
fill -58 36 -9 -57 48 -9 minecraft:air
fill 25 36 -9 26 48 -9 minecraft:air

fill -58 36 8 -57 48 8 minecraft:air
fill 25 36 8 26 48 8 minecraft:air
fill -58 36 -8 -57 48 -8 minecraft:air
fill 25 36 -8 26 48 -8 minecraft:air

fill -58 36 7 -58 48 7 minecraft:air
fill 26 36 7 26 48 7 minecraft:air
fill -58 36 -7 -58 48 -7 minecraft:air
fill 26 36 -7 26 48 -7 minecraft:air

# ==================================================
# КАМЕННЫЕ ВЫСТУПЫ ПОД ОСТРОВОМ
# ==================================================

# Западная сторона
fill -58 33 -5 -55 35 -2 minecraft:stone
fill -57 31 3 -54 35 6 minecraft:andesite
fill -56 34 8 -53 35 10 minecraft:tuff
fill -57 32 -11 -54 35 -8 minecraft:stone

# Восточная сторона
fill 23 34 -4 26 35 0 minecraft:andesite
fill 22 31 5 25 35 8 minecraft:stone
fill 22 33 -12 25 35 -9 minecraft:tuff

# Северные скальные выступы
fill -23 33 -28 -20 35 -25 minecraft:stone
fill -8 32 -27 -5 35 -24 minecraft:andesite
fill 2 34 -26 5 35 -23 minecraft:tuff

# Южные скальные выступы
fill -33 33 22 -30 35 25 minecraft:stone
fill -17 31 24 -14 35 27 minecraft:andesite
fill -2 34 23 1 35 26 minecraft:tuff

# Нижние каменные фрагменты
fill -48 30 -3 -46 32 0 minecraft:stone
fill -42 32 12 -39 34 14 minecraft:andesite
fill 14 30 -5 17 32 -2 minecraft:tuff
fill 8 32 10 11 34 12 minecraft:stone

tellraw @a {"text":"One Block+: контур и скальные выступы острова сформированы.","color":"green"}
