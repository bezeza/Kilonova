package com.supernova.launcher.fork.island

import android.graphics.drawable.Drawable

// Where a running clock counts from, on the elapsedRealtime scale.
class IslandClock(val base: Long, val down: Boolean)

// How an item looks. `short` is the capsule's word; title and text are the card's.
@Suppress("LongParameterList") // named at every call
class IslandFace(
    val icon: Drawable?,
    val picture: Drawable? = null,
    val short: String,
    val title: String = "",
    val text: String = "",
    val clock: IslandClock? = null,
    val percent: Int? = null
)

// A button of the card. One with `reply` takes a typed text first. `icon` is a
// drawable resource shown in place of the label, 0 for none.
class IslandAction(
    val label: String,
    val icon: Int = 0,
    val reply: ((String) -> Unit)? = null,
    val run: () -> Unit = {}
)

@Suppress("LongParameterList") // named at every call
class IslandItem(
    override val key: String,
    override val kind: IslandKind,
    override val since: Long,
    override val until: Long?,
    val face: IslandFace,
    val actions: List<IslandAction> = emptyList(),
    val open: (() -> Unit)? = null
) : IslandEntry
