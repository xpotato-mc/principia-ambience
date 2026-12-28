gamerule doDaylightCycle false
gamerule doWeatherCycle false
time set noon
weather clear
fill ~-6 ~-1 ~-6 ~6 ~-1 ~6 minecraft:stone
setblock ~1 ~ ~ minecraft:campfire
say One fire
schedule function qa:dense 10s
schedule function qa:forest 20s
schedule function qa:rain 34s
schedule function qa:end 47s
