# Загружаем область фиксированной деревни.
forceload add -64 -32 31 47

# Удаляем все временные сущности внутри макета.
# Игроков не затрагиваем.
kill @e[type=!minecraft:player,x=-64,y=24,z=-32,dx=95,dy=71,dz=79]

# --------------------------------------------------
# ОЧИСТКА ТЕРРИТОРИИ
# --------------------------------------------------

fill -64 24 -32 -49 95 -17 minecraft:air
fill -48 24 -32 -33 95 -17 minecraft:air
fill -32 24 -32 -17 95 -17 minecraft:air
fill -16 24 -32 -1 95 -17 minecraft:air
fill 0 24 -32 15 95 -17 minecraft:air
fill 16 24 -32 31 95 -17 minecraft:air

fill -64 24 -16 -49 95 -1 minecraft:air
fill -48 24 -16 -33 95 -1 minecraft:air
fill -32 24 -16 -17 95 -1 minecraft:air
fill -16 24 -16 -1 95 -1 minecraft:air
fill 0 24 -16 15 95 -1 minecraft:air
fill 16 24 -16 31 95 -1 minecraft:air

fill -64 24 0 -49 95 15 minecraft:air
fill -48 24 0 -33 95 15 minecraft:air
fill -32 24 0 -17 95 15 minecraft:air
fill -16 24 0 -1 95 15 minecraft:air
fill 0 24 0 15 95 15 minecraft:air
fill 16 24 0 31 95 15 minecraft:air

fill -64 24 16 -49 95 31 minecraft:air
fill -48 24 16 -33 95 31 minecraft:air
fill -32 24 16 -17 95 31 minecraft:air
fill -16 24 16 -1 95 31 minecraft:air
fill 0 24 16 15 95 31 minecraft:air
fill 16 24 16 31 95 31 minecraft:air

fill -64 24 32 -49 95 47 minecraft:air
fill -48 24 32 -33 95 47 minecraft:air
fill -32 24 32 -17 95 47 minecraft:air
fill -16 24 32 -1 95 47 minecraft:air
fill 0 24 32 15 95 47 minecraft:air
fill 16 24 32 31 95 47 minecraft:air