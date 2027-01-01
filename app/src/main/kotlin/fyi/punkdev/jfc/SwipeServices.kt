package fyi.punkdev.jfc

import android.content.Intent
import android.os.Bundle
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.speech.RecognitionService
import android.speech.SpeechRecognizer

/** Android keeps this running while JFC is the assistant. It does nothing, and everything starts with the swipe. */
class SwipeAssistantService : VoiceInteractionService()

class SwipeSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(arguments: Bundle?): VoiceInteractionSession = SwipeSession(this)
}

/** Android rejects an assistant that names no speech recogniser, so this one refuses every request. */
class RefusingRecognitionService : RecognitionService() {
    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) {
        listener?.error(SpeechRecognizer.ERROR_CLIENT)
    }

    override fun onCancel(listener: Callback?) = Unit

    override fun onStopListening(listener: Callback?) = Unit
}
