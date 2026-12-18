# Original implementation notice retained for source attribution.

tellraw @s [
    {text:"One Block+",color:"gold",bold:true},
    {translate:"one-block-plus.message.loaded",fallback:" is ready!",color:"green"},
    {text:"\n ➡ ",color:"gray"},
    {
        translate:"one-block-plus.message.open_settings",
        fallback:"Click to open settings.",
        color:"gray",
        click_event:{
            action:"run_command",
            command:"trigger ija-a4-trigger set 1"
        },
        hover_event:{
            action:"show_text",
            value:{
                translate:"one-block-plus.message.open_settings_hover",
                fallback:"Open settings."
            }
        }
    }
]