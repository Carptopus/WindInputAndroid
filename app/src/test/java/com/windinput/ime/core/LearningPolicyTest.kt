package com.windinput.ime.core

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.windinput.ime.keyboard.KeyAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningPolicyTest {

    private val text = InputType.TYPE_CLASS_TEXT

    @Test
    fun syntheticEnterCommitsWithoutLearningOrLeavingIncognito() {
        for (incognito in listOf(false, true)) {
            val engine = FakeSession()
            var paused = incognito
            val session = object : ImeSession by engine {
                override fun setLearningSuspended(on: Boolean) {
                    paused = on
                }
            }
            val commits = mutableListOf<UiEvent.Edits>()
            engine.listener = { event ->
                if (event is UiEvent.Edits) {
                    assertTrue(paused)
                    commits.add(event)
                }
            }
            session.keyPressed(KeyAction.Text('x'), false)
            session.settleRawInput(incognito)
            assertEquals(listOf(UiEvent.Edits(listOf(EditOp.Commit("x")))), commits)
            assertEquals(incognito, paused)
        }
    }

    @Test
    fun appRequestSuspendsEvenInPlainText() {
        assertTrue(suspendsLearning(text, EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING))
    }

    @Test
    fun passwordFieldsSuspend() {
        for (v in listOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
        )) {
            assertTrue("变体 $v", suspendsLearning(text or v, 0))
        }
        assertTrue(suspendsLearning(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD, 0))
    }

    /** 普通框必须是 false：开关不落盘，靠每个框显式复位 */
    @Test
    fun ordinaryFieldsLearn() {
        assertFalse(suspendsLearning(text, 0))
        assertFalse(suspendsLearning(text or InputType.TYPE_TEXT_VARIATION_URI, 0))
        assertFalse(suspendsLearning(InputType.TYPE_CLASS_NUMBER, 0))
        assertFalse(suspendsLearning(0, 0))
    }
}
