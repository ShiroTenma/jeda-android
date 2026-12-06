package com.jeda.android.qa.simulation

internal enum class PreviewPlan(val label: String, val days: Long) { Monthly("Monthly", 30), Yearly("Yearly", 365) }
internal enum class PreviewOutcome(val label: String) { Success("Successful"), Pending("Payment pending"), Declined("Payment declined"), Cancel("Canceled checkout") }
internal enum class PreviewStatus(val label: String) {
    Free("JEDA Free"), Checkout("Simulated checkout"), Pending("Pending — preview access not active"),
    Declined("Declined — no access granted"), CanceledCheckout("Checkout canceled"),
    Active("Shield+ preview active"), CancelAtEnd("Canceled · preview access until term ends"), Expired("Preview term expired")
}
internal data class PreviewMembership(val status: PreviewStatus = PreviewStatus.Free, val plan: PreviewPlan? = null,
    val endsAt: Long = 0, val setup: Boolean = false, val verificationFailed: Boolean = false) {
    val hasPreviewAccess: Boolean get() = status == PreviewStatus.Active || status == PreviewStatus.CancelAtEnd
    fun begin(choice: PreviewPlan) = if (hasPreviewAccess || status == PreviewStatus.Checkout || status == PreviewStatus.Pending) this
        else PreviewMembership(PreviewStatus.Checkout, choice)
    fun complete(sortedOutcome: PreviewOutcome, now: Long): PreviewMembership {
        val selected = plan ?: return this
        if (status != PreviewStatus.Checkout && status != PreviewStatus.Pending) return this
        return when (sortedOutcome) {
            PreviewOutcome.Success -> copy(status = PreviewStatus.Active, endsAt = now + selected.days, verificationFailed = false)
            PreviewOutcome.Pending -> copy(status = PreviewStatus.Pending)
            PreviewOutcome.Declined -> copy(status = PreviewStatus.Declined)
            PreviewOutcome.Cancel -> copy(status = PreviewStatus.CanceledCheckout)
        }
    }
    fun cancel() = if (status == PreviewStatus.Active) copy(status = PreviewStatus.CancelAtEnd) else this
    fun atTime(day: Long) = if (hasPreviewAccess && day >= endsAt) copy(status = PreviewStatus.Expired, setup = false) else this
    fun restore(verified: Boolean, day: Long): PreviewMembership = atTime(day).copy(verificationFailed = !verified)
}
