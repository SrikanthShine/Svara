package com.svara.streaming.api;

import com.svara.streaming.application.StreamingService;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
@RequestMapping("/api/v1/stream")
public class StreamingController {
    private final StreamingService streamingService;

    public StreamingController(StreamingService streamingService) {
        this.streamingService = streamingService;
    }

    @GetMapping("/{songId}")
    public ResponseEntity<StreamingResponseBody> stream(
            @PathVariable java.util.UUID songId,
            @RequestHeader(value = HttpHeaders.RANGE, required = false) String rangeHeader
    ) throws IOException {
        var target = streamingService.getTarget(songId);
        if (target.redirectUrl() != null) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(target.redirectUrl())
                    .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                    .cacheControl(org.springframework.http.CacheControl.noCache())
                    .build();
        }

        var metadata = target.audioMetadata();
        long fileSize = metadata.size();
        Optional<AudioRange> range = AudioRange.parse(rangeHeader, fileSize);
        if (range.isEmpty()) {
            return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                    .header(HttpHeaders.CONTENT_RANGE, "bytes */" + fileSize)
                    .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                    .build();
        }

        AudioRange requested = range.get();
        HttpStatus status = requested.partial() ? HttpStatus.PARTIAL_CONTENT : HttpStatus.OK;
        StreamingResponseBody body = output -> writeRange(target.audioKey(), requested, output);
        return ResponseEntity.status(status)
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .header(HttpHeaders.CONTENT_LENGTH, Long.toString(requested.length()))
                .header(HttpHeaders.CONTENT_TYPE, MediaType.valueOf("audio/mpeg").toString())
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .header(HttpHeaders.ETAG, metadata.eTag())
                .headers(headers -> {
                    if (requested.partial()) {
                        headers.set(HttpHeaders.CONTENT_RANGE, "bytes " + requested.start() + "-" + requested.end() + "/" + fileSize);
                    }
                })
                .body(body);
    }

    private void writeRange(String audioKey, AudioRange range, OutputStream output) throws IOException {
        try (InputStream input = streamingService.openRange(audioKey, range.start(), range.end())) {
            byte[] buffer = new byte[8192];
            long remaining = range.length();
            while (remaining > 0) {
                int read = input.read(buffer, 0, (int) Math.min(buffer.length, remaining));
                if (read < 0) {
                    throw new IOException("Audio file ended before the requested range was complete");
                }
                output.write(buffer, 0, read);
                remaining -= read;
            }
        }
    }
}
