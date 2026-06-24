package com.saas.backend.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

@RestController
@RequestMapping("/api/stream")
@CrossOrigin(origins = "http://localhost:3000")
public class SseNotificationController {

    // Thread-safe registry holding active browser connections
    private final List<SseEmitter> activeEmitters = new CopyOnWriteArrayList<>();

    @GetMapping(value = "/alerts", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeToLiveIntelligence() {
        SseEmitter emitter = new SseEmitter(300_000L); // 5-minute window timeout
        
        activeEmitters.add(emitter);

        emitter.onCompletion(() -> activeEmitters.remove(emitter));
        emitter.onTimeout(() -> activeEmitters.remove(emitter));
        emitter.onError((e) -> activeEmitters.remove(emitter));

        try {
            // Send initial connection handshake success signal
            emitter.send(SseEmitter.event().name("INIT").data("Neural streaming connection established."));
        } catch (IOException e) {
            activeEmitters.remove(emitter);
        }

        return emitter;
    }

    // Public helper method your RAG engine can call to push data to the UI instantly
    public void broadcastPayload(Object payload) {
        for (SseEmitter emitter : activeEmitters) {
            try {
                emitter.send(SseEmitter.event().data(Objects.requireNonNull(payload)));
            } catch (IOException e) {
                System.out.println("ℹ️ Client detached from SSE pipeline. Cleaning up dead socket stream.");
                activeEmitters.remove(emitter);
            }
        }
    }
}
