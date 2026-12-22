package dev.tachyon.sentinel.ui.settings

import dev.tachyon.sentinel.data.Action
import kotlin.test.Test
import kotlin.test.assertEquals

class GestureMapTest {
    private val options = listOf(Action.INDEX, Action.SIGNALS, Action.NONE)

    @Test fun tappingAnActionStepsToTheNextChoice() = assertEquals(Action.SIGNALS, nextAction(Action.INDEX, options))

    @Test fun afterTheLastChoiceItGoesRoundAgain() = assertEquals(Action.INDEX, nextAction(Action.NONE, options))
}
