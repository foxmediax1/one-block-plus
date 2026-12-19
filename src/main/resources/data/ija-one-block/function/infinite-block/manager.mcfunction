
# Copyright: OneBlock by IJAMinecraft
# https://ijaminecraft.com/map/oneblock/

execute if entity @s[tag=ija-a4-java-managed] run oneblockplus_internal infinite_block_lifecycle
execute unless entity @s[tag=ija-a4-infinite-block-lifecycle-processed] run function ija-one-block:infinite-block/manager_legacy
tag @s remove ija-a4-infinite-block-lifecycle-processed
