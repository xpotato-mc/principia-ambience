gamerule doDaylightCycle false
gamerule doWeatherCycle false
weather clear
time set 6000
execute at @p run fillbiome ~-9 ~-3 ~-9 ~9 ~10 ~9 minecraft:plains
say minecraft:plains 6000
schedule function qa:phase1 9s
schedule function qa:phase2 18s
schedule function qa:phase3 27s
schedule function qa:phase4 36s
schedule function qa:phase5 45s
schedule function qa:phase6 54s
schedule function qa:phase7 63s
schedule function qa:phase8 72s
