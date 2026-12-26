package com.voidwalls.app.engine

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.voidwalls.app.data.prefs.VoidPreferences

/**
 * One vocabulary for every interaction. Each kind maps to a sound and a haptic, so a tap
 * on a card, a pager snap, or a successful "Set wallpaper" always feels the same.
 */
enum class Fx(val sfx: Sfx?) {
    TAP(Sfx.TAP),
    TICK(Sfx.TICK),
    SWITCH(Sfx.SWITCH),
    OPEN(Sfx.OPEN),
    CLOSE(Sfx.CLOSE),
    STASH(Sfx.STASH),
    UNSTASH(Sfx.UNSTASH),
    SHUFFLE(Sfx.SHUFFLE),
    SUCCESS(Sfx.SUCCESS),
    ERROR(Sfx.ERROR),
    COMMAND(Sfx.COMMAND),
    PEEK(Sfx.PEEK),
    TOGGLE_ON(Sfx.TOGGLE_ON),
    TOGGLE_OFF(Sfx.TOGGLE_OFF),

    /** Haptic only: for continuous gestures (pager snaps, drag thresholds). */
    DETENT(null),
}

class HapticEngine(context: Context, private val prefs: VoidPreferences) {
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }.getOrNull()?.takeIf { it.hasVibrator() }

    private val richPrimitives: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vibrator?.let {
        it.areAllPrimitivesSupported(
            VibrationEffect.Composition.PRIMITIVE_CLICK,
            VibrationEffect.Composition.PRIMITIVE_TICK,
            VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
            VibrationEffect.Composition.PRIMITIVE_THUD,
        )
    } == true

    private val effects = HashMap<Fx, VibrationEffect?>()

    fun perform(fx: Fx) {
        if (!prefs.hapticsEnabled.value) return
        val v = vibrator ?: return
        val effect = effects.getOrPut(fx) { build(fx) } ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
            } else {
                v.vibrate(effect)
            }
        }
    }

    private fun build(fx: Fx): VibrationEffect? {
        if (richPrimitives && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val c = VibrationEffect.startComposition()
            when (fx) {
                Fx.TAP -> c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.55f)
                Fx.TICK, Fx.DETENT -> c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.6f)
                Fx.SWITCH -> c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.7f)
                Fx.OPEN -> c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.45f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.5f, 10)
                Fx.CLOSE -> c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.7f)
                Fx.STASH -> c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.8f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1f, 70)
                Fx.UNSTASH -> c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.8f)
                Fx.SHUFFLE -> c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.5f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.7f, 35)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.85f, 40)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1f, 50)
                Fx.SUCCESS -> c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.7f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1f, 90)
                Fx.ERROR -> c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.9f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.9f, 110)
                Fx.COMMAND -> c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.6f)
                Fx.PEEK -> c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.8f)
                Fx.TOGGLE_ON -> c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.6f)
                Fx.TOGGLE_OFF -> c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.8f)
            }
            return runCatching { c.compose() }.getOrNull()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val id = when (fx) {
                Fx.TICK, Fx.DETENT, Fx.CLOSE, Fx.UNSTASH, Fx.TOGGLE_OFF -> VibrationEffect.EFFECT_TICK
                Fx.STASH, Fx.SUCCESS, Fx.SHUFFLE -> VibrationEffect.EFFECT_DOUBLE_CLICK
                Fx.ERROR, Fx.PEEK -> VibrationEffect.EFFECT_HEAVY_CLICK
                else -> VibrationEffect.EFFECT_CLICK
            }
            return VibrationEffect.createPredefined(id)
        }

        val ms = when (fx) {
            Fx.TICK, Fx.DETENT -> 6L
            Fx.ERROR, Fx.PEEK -> 28L
            Fx.SUCCESS, Fx.STASH -> 18L
            else -> 10L
        }
        return VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)
    }
}

/** Sound + haptic in one call. */
class Feedback(private val sound: SoundEngine, private val haptics: HapticEngine) {
    operator fun invoke(fx: Fx) {
        haptics.perform(fx)
        fx.sfx?.let(sound::play)
    }
}
