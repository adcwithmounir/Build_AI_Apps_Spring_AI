package com.studywithbobby;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class VoiceService {

    private static final Logger log = LoggerFactory.getLogger(VoiceService.class);

    private final TextToSpeechModel textToSpeechModel;
    private final TranscriptionModel transcriptionModel;

    public VoiceService(TextToSpeechModel textToSpeechModel, TranscriptionModel transcriptionModel) {
        this.textToSpeechModel = textToSpeechModel;
        this.transcriptionModel = transcriptionModel;
    }

    public byte[] speak(String text) {
        byte[] audio = textToSpeechModel.call(text);
        log.info("Speech: {} characters -> {} KB of MP3", text.length(), audio.length / 1024);
        return audio;
    }

    public String transcribe(MultipartFile recording) {
        String text = transcriptionModel.transcribe(recording.getResource()).strip();
        log.info("Transcription: {} KB of audio -> \"{}\"", recording.getSize() / 1024, text);
        return text;
    }
}
