# --------------------------------------------------
# ОКРУЖАЮЩИЙ ЛАНДШАФТ КИНЕМАТОГРАФИЧЕСКОГО МИРА
# --------------------------------------------------

execute unless dimension one-block-plus:cinematic_world run return 0

# ==================================================
# ЗАПАДНЫЙ ХОЛМИСТЫЙ СКЛОН
# ==================================================

fill -112 49 -24 -73 51 24 minecraft:stone
fill -112 52 -24 -73 52 24 minecraft:grass_block

fill -105 53 -18 -81 57 18 minecraft:stone
fill -105 58 -18 -81 58 18 minecraft:grass_block

fill -97 59 -10 -88 62 10 minecraft:stone
fill -97 63 -10 -88 63 10 minecraft:grass_block

# ==================================================
# ВОСТОЧНЫЙ ХОЛМИСТЫЙ СКЛОН
# ==================================================

fill 42 49 -24 78 51 24 minecraft:stone
fill 42 52 -24 78 52 24 minecraft:grass_block

fill 48 53 -18 72 57 18 minecraft:stone
fill 48 58 -18 72 58 18 minecraft:grass_block

fill 55 59 -10 65 62 10 minecraft:stone
fill 55 63 -10 65 63 10 minecraft:grass_block

# ==================================================
# СЕВЕРО-ЗАПАДНАЯ ГОРНАЯ ГРЯДА
# ==================================================

# Нижний массив.
fill -112 49 -94 -72 54 -55 minecraft:stone
fill -112 55 -94 -72 55 -55 minecraft:dirt
fill -112 56 -94 -72 56 -55 minecraft:grass_block

# Второй уровень.
fill -106 57 -88 -78 62 -61 minecraft:stone
fill -106 63 -88 -78 63 -61 minecraft:dirt
fill -106 64 -88 -78 64 -61 minecraft:grass_block

# Третий уровень.
fill -100 65 -82 -83 69 -66 minecraft:stone
fill -100 70 -82 -83 70 -66 minecraft:dirt
fill -100 71 -82 -83 71 -66 minecraft:grass_block

# Четвёртый уровень.
fill -95 72 -77 -87 76 -70 minecraft:stone
fill -95 77 -77 -87 77 -70 minecraft:dirt
fill -95 78 -77 -87 78 -70 minecraft:grass_block

# Вершина.
fill -92 79 -74 -90 82 -73 minecraft:stone
fill -92 83 -74 -90 83 -73 minecraft:dirt
fill -92 84 -74 -90 84 -73 minecraft:grass_block

fill -91 85 -73 -90 88 -72 minecraft:stone
fill -91 89 -73 -90 89 -72 minecraft:dirt
fill -91 90 -73 -90 90 -72 minecraft:grass_block

# ==================================================
# СЕВЕРО-ВОСТОЧНАЯ ГОРНАЯ ГРЯДА
# ==================================================

fill 30 49 -94 78 54 -55 minecraft:stone
fill 30 55 -94 78 55 -55 minecraft:dirt
fill 30 56 -94 78 56 -55 minecraft:grass_block

fill 36 57 -88 72 62 -61 minecraft:stone
fill 36 63 -88 72 63 -61 minecraft:dirt
fill 36 64 -88 72 64 -61 minecraft:grass_block

fill 42 65 -82 66 69 -66 minecraft:stone
fill 42 70 -82 66 70 -66 minecraft:dirt
fill 42 71 -82 66 71 -66 minecraft:grass_block

fill 47 72 -77 60 76 -70 minecraft:stone
fill 47 77 -77 60 77 -70 minecraft:dirt
fill 47 78 -77 60 78 -70 minecraft:grass_block

fill 51 79 -74 58 82 -72 minecraft:stone
fill 51 83 -74 58 83 -72 minecraft:dirt
fill 51 84 -74 58 84 -72 minecraft:grass_block

fill 53 85 -73 55 88 -73 minecraft:stone
fill 53 89 -73 55 89 -73 minecraft:dirt
fill 53 90 -73 55 90 -73 minecraft:grass_block

# ==================================================
# ЮГО-ЗАПАДНАЯ ГОРНАЯ ГРЯДА
# ==================================================

fill -112 49 55 -72 54 95 minecraft:stone
fill -112 55 55 -72 55 95 minecraft:dirt
fill -112 56 55 -72 56 95 minecraft:grass_block

fill -106 57 61 -78 62 89 minecraft:stone
fill -106 63 61 -78 63 89 minecraft:dirt
fill -106 64 61 -78 64 89 minecraft:grass_block

fill -100 65 67 -83 69 84 minecraft:stone
fill -100 70 67 -83 70 84 minecraft:dirt
fill -100 71 67 -83 71 84 minecraft:grass_block

fill -95 72 72 -87 76 81 minecraft:stone
fill -95 77 72 -87 77 81 minecraft:dirt
fill -95 78 72 -87 78 81 minecraft:grass_block

fill -92 79 75 -90 82 77 minecraft:stone
fill -92 83 75 -90 83 77 minecraft:dirt
fill -92 84 75 -90 84 77 minecraft:grass_block

fill -91 85 76 -90 88 76 minecraft:stone
fill -91 89 76 -90 89 76 minecraft:dirt
fill -91 90 76 -90 90 76 minecraft:grass_block

# ==================================================
# ЮГО-ВОСТОЧНАЯ ГОРНАЯ ГРЯДА
# ==================================================

fill 30 49 55 78 54 95 minecraft:stone
fill 30 55 55 78 55 95 minecraft:dirt
fill 30 56 55 78 56 95 minecraft:grass_block

fill 36 57 61 72 62 89 minecraft:stone
fill 36 63 61 72 63 89 minecraft:dirt
fill 36 64 61 72 64 89 minecraft:grass_block

fill 42 65 67 66 69 84 minecraft:stone
fill 42 70 67 66 70 84 minecraft:dirt
fill 42 71 67 66 71 84 minecraft:grass_block

fill 48 72 72 61 76 81 minecraft:stone
fill 48 77 72 61 77 81 minecraft:dirt
fill 48 78 72 61 78 81 minecraft:grass_block

fill 51 79 75 58 82 78 minecraft:stone
fill 51 83 75 58 83 78 minecraft:dirt
fill 51 84 75 58 84 78 minecraft:grass_block

fill 54 85 76 56 88 77 minecraft:stone
fill 54 89 76 56 89 77 minecraft:dirt
fill 54 90 76 56 90 77 minecraft:grass_block

# ==================================================
# ДЕРЕВЬЯ НА ЗАПАДНЫХ ХОЛМАХ
# ==================================================

place feature minecraft:fancy_oak -108 53 -19
place feature minecraft:oak -78 53 18

place feature minecraft:oak -101 59 -14
place feature minecraft:fancy_oak -84 59 14

# ==================================================
# ДЕРЕВЬЯ НА ВОСТОЧНЫХ ХОЛМАХ
# ==================================================

place feature minecraft:fancy_oak 45 53 -19
place feature minecraft:oak 75 53 18

place feature minecraft:oak 50 59 -14
place feature minecraft:fancy_oak 70 59 14

# ==================================================
# ДЕРЕВЬЯ СЕВЕРО-ЗАПАДНЫХ ГОР
# ==================================================

place feature minecraft:fancy_oak -109 57 -91
place feature minecraft:oak -75 57 -58

place feature minecraft:oak -103 65 -85
place feature minecraft:fancy_oak -80 65 -63

place feature minecraft:oak -98 72 -80
place feature minecraft:oak -84 72 -67

# ==================================================
# ДЕРЕВЬЯ СЕВЕРО-ВОСТОЧНЫХ ГОР
# ==================================================

place feature minecraft:fancy_oak 33 57 -91
place feature minecraft:oak 75 57 -58

place feature minecraft:oak 38 65 -85
place feature minecraft:fancy_oak 70 65 -63

place feature minecraft:oak 44 72 -80
place feature minecraft:oak 65 72 -67

# ==================================================
# ДЕРЕВЬЯ ЮГО-ЗАПАДНЫХ ГОР
# ==================================================

place feature minecraft:fancy_oak -109 57 58
place feature minecraft:oak -75 57 92

place feature minecraft:oak -103 65 64
place feature minecraft:fancy_oak -80 65 86

place feature minecraft:oak -98 72 70
place feature minecraft:oak -84 72 82

# ==================================================
# ДЕРЕВЬЯ ЮГО-ВОСТОЧНЫХ ГОР
# ==================================================

place feature minecraft:fancy_oak 33 57 58
place feature minecraft:oak 75 57 92

place feature minecraft:oak 38 65 64
place feature minecraft:fancy_oak 70 65 86

place feature minecraft:oak 44 72 70
place feature minecraft:oak 65 72 82

# ==================================================
# ОТДЕЛЬНЫЕ ДЕРЕВЬЯ НА ОКРАИНАХ ДЕРЕВНИ
# ==================================================

place feature minecraft:oak -64 49 -40
place feature minecraft:fancy_oak -64 49 40

place feature minecraft:oak 38 49 -40
place feature minecraft:fancy_oak 38 49 40

tellraw @a {"text":"One Block+: горные массивы, холмы и растительность созданы.","color":"green"}