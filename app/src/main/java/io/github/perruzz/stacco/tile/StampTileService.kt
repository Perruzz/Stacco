package io.github.perruzz.stacco.tile

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.localized
import io.github.perruzz.stacco.domain.DayPhase
import io.github.perruzz.stacco.domain.Engine
import io.github.perruzz.stacco.stacco
import io.github.perruzz.stacco.ui.today.action
import io.github.perruzz.stacco.ui.today.label
import io.github.perruzz.stacco.ui.util.Fmt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

/** How many letters of its label a tile shows on a phone before it cuts it. */
private const val TILE_LETTERS = 14

/** What the tile says it does: the whole [action], or the stamp's [short] name where that would be cut. */
internal fun tileLabel(action: String, short: String): String =
    if (action.length <= TILE_LETTERS || short.length >= action.length) action else short

/** Quick Settings tile: stamp the next badge time without opening the app. */
class StampTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    /**
     * An active tile is only bound when the app asks: just added, it would say "Stamp" and
     * nothing else until the next change of the data. Ask now.
     */
    override fun onTileAdded() {
        super.onTileAdded()
        requestUpdate(this)
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            // Only what the tile shows: a tile left from yesterday (a smart working day) stamps nothing.
            withContext(Dispatchers.Default) { applicationContext.stacco.repository.quickStamp(LocalDateTime.now()) }
            refresh()
        }
    }

    private fun refresh() {
        scope.launch {
            val data = withContext(Dispatchers.Default) { applicationContext.stacco.repository.current() }
            val tile = qsTile ?: return@launch
            val res = localized()
            if (!data.onboardingDone) {
                tile.state = Tile.STATE_UNAVAILABLE
                tile.label = res.getString(R.string.tile_label)
                tile.setSubtitleCompat(null)
                tile.updateTile()
                return@launch
            }
            val s = Engine.snapshot(data)
            val next = s.quickStampSlot
            when {
                !Engine.quickStampsAllowed(s.type) -> {
                    // Smart working, travel, leave: nothing to stamp, and the day says why.
                    tile.state = Tile.STATE_UNAVAILABLE
                    tile.label = res.getString(R.string.tile_label)
                    tile.setSubtitleCompat(s.type?.let { res.getString(it.label) })
                }
                next == null -> {
                    tile.state = Tile.STATE_INACTIVE
                    tile.label = res.getString(R.string.tile_label)
                    tile.setSubtitleCompat(res.getString(R.string.tile_done))
                }
                else -> {
                    val running = s.projection.phase in setOf(DayPhase.MORNING, DayPhase.ON_BREAK, DayPhase.AFTERNOON)
                    tile.state = if (running) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                    tile.label = tileLabel(res.getString(next.action), res.getString(next.label))
                    // A tile has room for a dozen letters: the time first, or it is the part that goes.
                    tile.setSubtitleCompat(
                        when {
                            running -> res.getString(R.string.tile_exit, Fmt.timeDay(s.targetExit))
                            s.shift != null -> "${Fmt.time(s.shift.start)} ${s.shift.name}"
                            else -> res.getString(R.string.tile_ready)
                        },
                    )
                }
            }
            tile.updateTile()
        }
    }

    private fun Tile.setSubtitleCompat(text: String?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) subtitle = text
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        fun requestUpdate(context: Context) {
            runCatching { requestListeningState(context, ComponentName(context, StampTileService::class.java)) }
        }
    }
}
