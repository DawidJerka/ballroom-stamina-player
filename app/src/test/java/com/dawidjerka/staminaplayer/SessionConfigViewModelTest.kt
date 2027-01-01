package com.dawidjerka.staminaplayer

import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.DanceStyle
import com.dawidjerka.staminaplayer.ui.SessionConfigViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionConfigViewModelTest {
    private val vm = SessionConfigViewModel()
    private val state get() = vm.uiState.value
    private fun config(dance: Dance) = state.dances.single { it.dance == dance }

    @Test
    fun `standard starts with five enabled dances in tournament order`() {
        assertEquals(DanceStyle.STANDARD, state.style)
        assertEquals(15, state.breakSeconds)
        assertEquals(
            listOf(Dance.SLOW_WALTZ, Dance.TANGO, Dance.VIENNESE_WALTZ, Dance.SLOW_FOXTROT, Dance.QUICKSTEP),
            state.dances.map { it.dance }
        )
        assertTrue(state.dances.all { it.enabled && it.durationSeconds == 90 && it.tempo == 1f })
    }

    @Test
    fun `switching styles keeps separate edits and a shared break`() {
        vm.setTempo(Dance.TANGO, 0.85f)
        vm.setBreak(25)
        vm.selectStyle(DanceStyle.LATIN)
        vm.setEnabled(Dance.JIVE, false)
        vm.selectStyle(DanceStyle.STANDARD)
        vm.selectStyle(DanceStyle.STANDARD)
        assertEquals(0.85f, config(Dance.TANGO).tempo)
        vm.selectStyle(DanceStyle.LATIN)
        assertFalse(config(Dance.JIVE).enabled)
        assertEquals(25, state.breakSeconds)
    }

    @Test
    fun `session includes only enabled dances of the selected style in order`() {
        vm.selectStyle(DanceStyle.LATIN)
        vm.setEnabled(Dance.RUMBA, false)
        vm.setBreak(0)
        val session = requireNotNull(state.sessionOrNull())
        assertEquals(DanceStyle.LATIN, session.style)
        assertEquals(0, session.breakDurationSeconds)
        assertEquals(
            listOf(Dance.SAMBA, Dance.CHA_CHA, Dance.PASO_DOBLE, Dance.JIVE),
            session.dances.map { it.dance }
        )
    }

    @Test
    fun `empty selection prevents start and makes sync a no-op`() {
        state.dances.forEach { vm.setEnabled(it.dance, false) }
        val empty = state
        vm.syncDuration()
        vm.syncTempo()
        assertEquals(empty, state)
        assertFalse(state.canStart)
        assertNull(state.sessionOrNull())
        vm.setEnabled(Dance.TANGO, true)
        assertTrue(state.canStart)
    }

    @Test
    fun `duration sync skips disabled dances and preserves tempo`() {
        vm.setEnabled(Dance.SLOW_WALTZ, false)
        vm.setDuration(Dance.TANGO, 150)
        vm.setTempo(Dance.QUICKSTEP, 0.8f)
        vm.syncDuration()
        assertTrue(state.dances.filter { it.enabled }.all { it.durationSeconds == 150 })
        assertEquals(90, config(Dance.SLOW_WALTZ).durationSeconds)
        assertEquals(0.8f, config(Dance.QUICKSTEP).tempo)
        vm.selectStyle(DanceStyle.LATIN)
        assertTrue(state.dances.all { it.durationSeconds == 90 })
    }

    @Test
    fun `tempo sync uses first enabled dance and preserves duration`() {
        vm.setEnabled(Dance.SLOW_WALTZ, false)
        vm.setTempo(Dance.TANGO, 0.95f)
        vm.setDuration(Dance.QUICKSTEP, 30)
        vm.syncTempo()
        assertTrue(state.dances.filter { it.enabled }.all { it.tempo == 0.95f })
        assertEquals(1f, config(Dance.SLOW_WALTZ).tempo)
        assertEquals(30, config(Dance.QUICKSTEP).durationSeconds)
    }

    @Test
    fun `invalid ranges and unsupported increments leave state unchanged`() {
        val initial = state
        listOf(-5, 3, 35).forEach(vm::setBreak)
        listOf(25, 32, 155).forEach { vm.setDuration(Dance.TANGO, it) }
        listOf(0.75f, 0.87f, 1.05f).forEach { vm.setTempo(Dance.TANGO, it) }
        assertEquals(initial, state)
    }

    @Test
    fun `editing tempo keeps duration and previous snapshot intact`() {
        vm.setDuration(Dance.TANGO, 120)
        val previous = state
        vm.setTempo(Dance.TANGO, 0.9f)
        assertEquals(120, config(Dance.TANGO).durationSeconds)
        assertEquals(0.9f, config(Dance.TANGO).tempo)
        assertEquals(1f, previous.dances.single { it.dance == Dance.TANGO }.tempo)
    }
}
