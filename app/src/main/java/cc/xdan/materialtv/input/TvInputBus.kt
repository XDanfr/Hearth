package cc.xdan.materialtv.input

import android.view.KeyEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

enum class TvNav {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    CONFIRM,
    LONG_CONFIRM,
    BACK,
    MENU,
    SEARCH,
    PREV_TAB,
    NEXT_TAB,
    PREV_PAGE,
    NEXT_PAGE,
    HOME,
}

/**
 * Pure state machine handling short-press vs long-press (hold) for Confirm/OK.
 * Kept separate from Android KeyEvent so it can be unit-tested cleanly.
 */
class ConfirmHoldDetector(
    private val holdThresholdMs: Long = 450L,
    private val onEmit: (TvNav) -> Unit,
) {
    private var isDown = false
    private var longFired = false
    private var timerJob: Job? = null

    fun onKeyDown(scope: CoroutineScope, repeatCount: Int) {
        if (repeatCount > 0) return
        if (isDown) return
        isDown = true
        longFired = false
        timerJob?.cancel()
        timerJob = scope.launch {
            delay(holdThresholdMs)
            if (isDown && !longFired) {
                longFired = true
                onEmit(TvNav.LONG_CONFIRM)
            }
        }
    }

    fun onKeyUp() {
        timerJob?.cancel()
        timerJob = null
        if (isDown && !longFired) {
            onEmit(TvNav.CONFIRM)
        }
        isDown = false
        longFired = false
    }

    fun cancel() {
        timerJob?.cancel()
        timerJob = null
        isDown = false
        longFired = false
    }
}

class TvInputBus(private val scope: CoroutineScope) {
    private val _events = MutableSharedFlow<TvNav>(extraBufferCapacity = 32)
    val events: SharedFlow<TvNav> = _events.asSharedFlow()

    /** Set to true while a native Android AppWidget or EditText needs raw key events. */
    @Volatile
    var passThroughMode: Boolean = false

    private val confirmDetector = ConfirmHoldDetector { emit(it) }

    fun emit(nav: TvNav) {
        _events.tryEmit(nav)
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        if (passThroughMode) {
            confirmDetector.cancel()
            return false
        }
        val code = event.keyCode
        val isConfirm = code == KeyEvent.KEYCODE_DPAD_CENTER ||
            code == KeyEvent.KEYCODE_ENTER ||
            code == KeyEvent.KEYCODE_NUMPAD_ENTER ||
            code == KeyEvent.KEYCODE_BUTTON_A

        if (isConfirm) {
            return when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    confirmDetector.onKeyDown(scope, event.repeatCount)
                    true
                }
                KeyEvent.ACTION_UP -> {
                    confirmDetector.onKeyUp()
                    true
                }
                else -> true
            }
        }

        if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_ESCAPE || code == KeyEvent.KEYCODE_BUTTON_B) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                emit(TvNav.BACK)
            }
            return true
        }

        if (event.action != KeyEvent.ACTION_DOWN) return false

        val mapped: TvNav? = when (code) {
            KeyEvent.KEYCODE_DPAD_UP -> TvNav.UP
            KeyEvent.KEYCODE_DPAD_DOWN -> TvNav.DOWN
            KeyEvent.KEYCODE_DPAD_LEFT -> TvNav.LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> TvNav.RIGHT
            KeyEvent.KEYCODE_MENU,
            KeyEvent.KEYCODE_INFO,
            KeyEvent.KEYCODE_BUTTON_X,
            -> TvNav.LONG_CONFIRM
            KeyEvent.KEYCODE_BUTTON_START -> TvNav.MENU
            KeyEvent.KEYCODE_SEARCH,
            KeyEvent.KEYCODE_BUTTON_Y,
            -> TvNav.SEARCH
            KeyEvent.KEYCODE_BUTTON_L1,
            KeyEvent.KEYCODE_CHANNEL_DOWN,
            KeyEvent.KEYCODE_MEDIA_PREVIOUS,
            -> TvNav.PREV_TAB
            KeyEvent.KEYCODE_BUTTON_R1,
            KeyEvent.KEYCODE_CHANNEL_UP,
            KeyEvent.KEYCODE_MEDIA_NEXT,
            -> TvNav.NEXT_TAB
            KeyEvent.KEYCODE_BUTTON_L2,
            KeyEvent.KEYCODE_PAGE_UP,
            -> TvNav.PREV_PAGE
            KeyEvent.KEYCODE_BUTTON_R2,
            KeyEvent.KEYCODE_PAGE_DOWN,
            -> TvNav.NEXT_PAGE
            else -> null
        }
        return if (mapped != null) {
            emit(mapped)
            true
        } else {
            false
        }
    }
}
