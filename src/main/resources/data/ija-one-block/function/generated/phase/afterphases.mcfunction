# Copyright: OneBlock by IJAMinecraft
# https://ijaminecraft.com/map/oneblock/

execute if entity @s[tag=ija-a4-java-managed] run oneblockplus_internal afterphases
execute unless entity @s[tag=ija-a4-afterphases-java-processed] run function ija-one-block:generated/phase/afterphases_legacy
tag @s remove ija-a4-afterphases-java-processed