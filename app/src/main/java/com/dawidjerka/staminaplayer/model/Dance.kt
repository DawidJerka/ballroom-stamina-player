package com.dawidjerka.staminaplayer.model

enum class Dance(val style: DanceStyle) {
    SLOW_WALTZ(DanceStyle.STANDARD),
    TANGO(DanceStyle.STANDARD),
    VIENNESE_WALTZ(DanceStyle.STANDARD),
    SLOW_FOXTROT(DanceStyle.STANDARD),
    QUICKSTEP(DanceStyle.STANDARD),
    SAMBA(DanceStyle.LATIN),
    CHA_CHA(DanceStyle.LATIN),
    RUMBA(DanceStyle.LATIN),
    PASO_DOBLE(DanceStyle.LATIN),
    JIVE(DanceStyle.LATIN)
}
