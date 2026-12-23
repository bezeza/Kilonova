package com.supernova.launcher.fork.drawer

import android.transition.ChangeBounds
import android.transition.TransitionManager
import android.view.View
import android.view.ViewGroup
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.animation.AnimationSet
import android.view.animation.DecelerateInterpolator
import android.view.animation.LayoutAnimationController
import android.view.animation.OvershootInterpolator
import android.view.animation.TranslateAnimation

// The island's movements, after the recording the owner sent: the card flows from one letter's size and place
// into the next one's, what it holds changing at once.
internal object IslandMotion {

    private const val MORPH_MS = 250L
    private const val ARRIVE_MS = 200L
    private const val ITEM_MS = 180L
    private const val ITEM_DELAY = 0.12f
    private const val FROM_SCALE = 0.85f
    private const val TENSION = 2f
    // However many apps there are, the last one starts within this.
    private const val CASCADE_MS = 200f
    private const val ITEM_RISE = 0.4f

    private fun curve(motion: LetterMotion) =
        if (motion == LetterMotion.SPRING) OvershootInterpolator(TENSION) else DecelerateInterpolator()

    // Call before the card's size or place is changed.
    fun morph(island: ViewGroup, card: View, motion: LetterMotion) {
        TransitionManager.endTransitions(island)
        val change = ChangeBounds().addTarget(card).setDuration(MORPH_MS).setInterpolator(curve(motion))
        TransitionManager.beginDelayedTransition(island, change)
    }

    // The first showing: out of the side the letter is on.
    fun arrive(card: View, motion: LetterMotion, place: LetterIsland.Place) {
        card.animate().cancel()
        card.alpha = 0f
        card.scaleX = FROM_SCALE
        card.scaleY = FROM_SCALE
        card.post {
            val beside = place.spot == LetterPlace.LETTER
            card.pivotX = if (!beside) card.width / 2f else if (place.left) 0f else card.width.toFloat()
            card.pivotY = when (place.spot) {
                LetterPlace.LETTER, LetterPlace.CENTER -> card.height / 2f
                LetterPlace.BOTTOM -> card.height.toFloat()
                LetterPlace.TOP -> 0f
            }
            card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(ARRIVE_MS)
                .setInterpolator(curve(motion)).start()
        }
    }

    fun cascade(grid: ViewGroup, apps: Int) {
        val item = AnimationSet(true).apply {
            addAnimation(AlphaAnimation(0f, 1f))
            addAnimation(
                TranslateAnimation(
                    Animation.RELATIVE_TO_SELF, 0f, Animation.RELATIVE_TO_SELF, 0f,
                    Animation.RELATIVE_TO_SELF, ITEM_RISE, Animation.RELATIVE_TO_SELF, 0f
                )
            )
            duration = ITEM_MS
        }
        // The delay is a share of one item's time.
        val delay = minOf(ITEM_DELAY, CASCADE_MS / ITEM_MS / maxOf(apps - 1, 1))
        grid.layoutAnimation = LayoutAnimationController(item, delay)
        grid.scheduleLayoutAnimation()
    }
}
