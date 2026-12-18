# Original implementation notice retained for source attribution.

tellraw @s [
    {text:"One Block+",color:"gold",bold:true},
    {text:"\n"},
    {
        translate:"one-block-plus.about.version",
        with:["1.0.0","26.1"],
        fallback:"Version: 1.0.0 (Minecraft 26.1)",
        color:"white"
    },
    {text:"\n"},
    {
        translate:"one-block-plus.about.description",
        fallback:"A survival challenge built around an endlessly regenerating block.",
        color:"gray"
    }
]