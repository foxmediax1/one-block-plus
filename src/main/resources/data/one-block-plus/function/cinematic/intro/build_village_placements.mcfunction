# --------------------------------------------------
# СТРОИТЕЛЬСТВО ДЕРЕВНИ ПО ВЫБРАННОМУ БИОМУ
# --------------------------------------------------

# Адаптация покрытия площадки.
$fill ~-46 ~ ~-48 ~65 ~ ~47 $(ground) replace minecraft:grass_block

# ==================================================
# ЖИЛЫЕ ДОМА
# ==================================================

$place template minecraft:village/$(style)/houses/$(style)_small_house_1 ~-40 ~1 ~-26

$place template minecraft:village/$(style)/houses/$(style)_medium_house_1 ~-20 ~1 ~-43 clockwise_90

$place template minecraft:village/$(style)/houses/$(style)_small_house_2 ~4 ~1 ~-38

$place template minecraft:village/$(style)/houses/$(style)_small_house_5 ~40 ~1 ~-16 counterclockwise_90

$place template minecraft:village/$(style)/houses/$(style)_small_house_3 ~-43 ~1 ~-44 180

$place template minecraft:village/$(style)/houses/$(style)_small_house_4 ~-43 ~1 ~4 clockwise_90

# ==================================================
# НОВЫЕ ДОМА В РАНЕЕ ПУСТЫХ УЧАСТКАХ
# ==================================================

$place template minecraft:village/$(style)/houses/$(style)_small_house_5 ~-10 ~1 ~-31 clockwise_90

$place template minecraft:village/$(style)/houses/$(style)_small_house_2 ~14 ~1 ~42 180

$place template minecraft:village/$(style)/houses/$(style)_small_house_1 ~54 ~1 ~10 counterclockwise_90

# ==================================================
# ПРОФЕССИОНАЛЬНЫЕ ПОСТРОЙКИ
# ==================================================

$place template $(butcher) ~26 ~1 ~-31 180

$place template $(cartographer) ~38 ~1 ~7

$place template $(mason) ~28 ~1 ~29 clockwise_90

$place template minecraft:village/$(style)/houses/$(style)_fletcher_house_1 ~-27 ~1 ~26 180

$place template minecraft:village/$(style)/houses/$(style)_library_1 ~4 ~1 ~30 180

$place template minecraft:village/$(style)/houses/$(style)_tannery_1 ~-44 ~1 ~35

$place template $(tool) ~49 ~1 ~-43 180

$place template $(weapon) ~50 ~1 ~30 clockwise_90

$place template minecraft:village/$(style)/houses/$(style)_animal_pen_1 ~-8 ~1 ~37

# ==================================================
# ГЛАВНЫЕ ДОРОГИ
# ==================================================

$fill ~0 ~ ~-42 ~0 ~ ~40 $(road)

$fill ~-40 ~ ~0 ~56 ~ ~0 $(road)

# ==================================================
# ОТВЕТВЛЕНИЯ К СТАРЫМ ДОМАМ
# ==================================================

$fill ~-36 ~ ~-24 ~0 ~ ~-24 $(road)

$fill ~-20 ~ ~-39 ~0 ~ ~-39 $(road)

$fill ~4 ~ ~-38 ~4 ~ ~-24 $(road)

$fill ~0 ~ ~-22 ~28 ~ ~-22 $(road)

$fill ~36 ~ ~-5 ~40 ~ ~-5 $(road)

$fill ~48 ~ ~0 ~48 ~ ~10 $(road)

$fill ~30 ~ ~26 ~30 ~ ~29 $(road)

$fill ~-20 ~ ~0 ~-20 ~ ~27 $(road)

$fill ~-20 ~ ~27 ~30 ~ ~27 $(road)

# ==================================================
# ДОРОЖКИ К ДОПОЛНИТЕЛЬНЫМ ЗДАНИЯМ
# ==================================================

$fill ~-40 ~ ~14 ~-44 ~ ~14 $(road)

$fill ~-44 ~ ~14 ~-44 ~ ~16 $(road)

$fill ~0 ~ ~-42 ~49 ~ ~-42 $(road)

$fill ~49 ~ ~-43 ~49 ~ ~-42 $(road)

$fill ~30 ~ ~27 ~50 ~ ~27 $(road)

$fill ~50 ~ ~27 ~50 ~ ~30 $(road)

$fill ~-44 ~ ~20 ~-44 ~ ~35 $(road)

$fill ~0 ~ ~35 ~-8 ~ ~35 $(road)

$fill ~-8 ~ ~35 ~-8 ~ ~37 $(road)

# ==================================================
# ДОРОЖКИ К НОВЫМ ДОМАМ
# ==================================================

# Дом в северо-западной части.
$fill ~-10 ~ ~-30 ~-10 ~ ~-25 $(road)

# Дом в южной части.
$fill ~14 ~ ~28 ~14 ~ ~38 $(road)

# Дом в восточной части.
$fill ~48 ~ ~10 ~51 ~ ~10 $(road)

# ==================================================
# ЦЕНТРАЛЬНАЯ ПЛОЩАДЬ
# ==================================================

fill ~-4 ~ ~-4 ~4 ~ ~4 minecraft:gravel

fill ~-3 ~1 ~-2 ~-3 ~4 ~-2 minecraft:oak_fence

setblock ~-3 ~5 ~-2 minecraft:lantern

fill ~0 ~1 ~-31 ~0 ~4 ~-31 minecraft:oak_fence

setblock ~0 ~5 ~-31 minecraft:lantern

tellraw @a {"text":"One Block+: все дома деревни размещены.","color":"green"}