package com.supernova.launcher.fork.welcome

// What of the fork's welcome is due when the launcher comes to the front: the short card of what is new, once for
// each [NEWS], for a fresh install as for an update. The long tour is no longer put up by itself: the card offers it,
// and it is in About.
internal object WelcomePlan {

    // Raise it when a release has news worth the card again.
    const val NEWS = 4

    enum class Step { NEWS_CARD }

    // Nothing before the first run is over.
    fun due(onboardingDone: Boolean, newsSeen: Int): Step? =
        Step.NEWS_CARD.takeIf { onboardingDone && newsSeen < NEWS }
}
