package zed.rainxch.ipa.presentation

sealed interface IpaEvent {
    data class OnMessage(
        val message: String,
    ) : IpaEvent
}