execute if entity @s[tag=ija-a4-java-managed] run oneblockplus_upgrade_internal
execute unless entity @s[tag=ija-a4-upgrade-java-processed] run function ija-one-block:infinite-block/upgrade/manager_legacy
tag @s remove ija-a4-upgrade-java-processed