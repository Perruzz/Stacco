package io.github.perruzz.stacco.ui.util

import android.content.res.Resources
import io.github.perruzz.stacco.R
import io.github.perruzz.stacco.domain.BankAlert

/** What a warning of the hour bank says under its title, in the app as in its notification. */
fun BankAlert.advice(res: Resources): String = when (this) {
    is BankAlert.Expiry -> when {
        shifts -> res.getString(R.string.alert_expiry_shifts)
        maxPerDay <= 0 -> res.getString(R.string.alert_expiry_no_flex)
        officeDaysLeft <= 0 -> res.getString(R.string.alert_expiry_last)
        atRisk -> res.getQuantityString(R.plurals.alert_expiry_risk, officeDaysLeft, officeDaysLeft, Fmt.duration(maxPerDay))
        else -> res.getQuantityString(
            R.plurals.alert_expiry_plan,
            daysNeeded,
            daysNeeded,
            Fmt.duration(maxPerDay),
            res.getQuantityString(R.plurals.alert_days_left, officeDaysLeft, officeDaysLeft),
        )
    }
    is BankAlert.Negative ->
        if (officeDaysLeft > 0) {
            res.getQuantityString(R.plurals.alert_negative_plan, officeDaysLeft, Fmt.duration(perDay), officeDaysLeft)
        } else {
            res.getString(R.string.alert_negative_last)
        }
}
