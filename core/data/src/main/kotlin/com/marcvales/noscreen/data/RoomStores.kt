package com.marcvales.noscreen.data

import android.content.Context
import com.marcvales.noscreen.domain.PauseRule
import com.marcvales.noscreen.domain.PauseRuleStore
import com.marcvales.noscreen.domain.TimedUnlockStore
import com.marcvales.noscreen.domain.UnlockLength
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant

class Stores(
    val pauseRules: PauseRuleStore,
    val timedUnlocks: TimedUnlockStore,
)

fun openStores(context: Context): Stores {
    val database = NoscreenDatabase.open(context)
    return Stores(RoomPauseRuleStore(database.pauseRules()), RoomTimedUnlockStore(database.timedUnlocks()))
}

internal class RoomPauseRuleStore(
    private val dao: PauseRuleDao,
) : PauseRuleStore {
    override val rule: Flow<PauseRule> = dao.observe().map { it?.toRule() ?: PauseRule() }

    override suspend fun select(packageName: String) = change { select(packageName, it) }

    override suspend fun deselect(packageName: String) = dao.deselect(packageName)

    override suspend fun setWaitSeconds(seconds: Long) = change { setWaitSeconds(it, seconds) }

    override suspend fun setOpensAutomatically(enabled: Boolean) = change { setOpensAutomatically(it, enabled) }

    override suspend fun setUnlockLength(length: UnlockLength) = change { setUnlockMinutes(it, length.toMinutes()) }

    private suspend fun change(update: suspend PauseRuleDao.(Long) -> Unit) = dao.change(PauseRule().toRow(), update)
}

internal class RoomTimedUnlockStore(
    private val dao: TimedUnlockDao,
) : TimedUnlockStore {
    override suspend fun load() = dao.all().associate { it.packageName to Instant.ofEpochMilli(it.endsAt) }

    override suspend fun save(
        packageName: String,
        endsAt: Instant,
    ) = dao.save(packageName, endsAt.toEpochMilli())
}

private fun PauseRuleWithApps.toRule() =
    PauseRule(
        packageNames = apps.map { it.packageName }.toSet(),
        waitSeconds = rule.waitSeconds,
        opensAutomatically = rule.opensAutomatically,
        unlockLength = rule.unlockMinutes?.let(UnlockLength::Minutes) ?: UnlockLength.UntilLeaving,
    )

private fun PauseRule.toRow() =
    PauseRuleRow(
        waitSeconds = waitSeconds,
        opensAutomatically = opensAutomatically,
        unlockMinutes = unlockLength.toMinutes(),
    )

private fun UnlockLength.toMinutes() =
    when (this) {
        UnlockLength.UntilLeaving -> null
        is UnlockLength.Minutes -> count
    }
