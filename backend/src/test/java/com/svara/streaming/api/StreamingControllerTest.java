package com.svara.streaming.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;

import com.svara.streaming.application.StreamingService;
import com.svara.upload.AudioStorageService;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

class StreamingControllerTest {
    private StreamingService streamingService;
    private StreamingController controller;
    private UUID songId;

    @BeforeEach
    void setUp() {
        streamingService = org.mockito.Mockito.mock(StreamingService.class);
        controller = new StreamingController(streamingService);
        songId = UUID.randomUUID();
    }

    @Test
    void returnsRequestedRangeAndOnlyThoseBytes() throws Exception {
        when(streamingService.getTarget(songId)).thenReturn(localTarget());
        when(streamingService.openRange("track.mp3", 2, 4))
                .thenReturn(new ByteArrayInputStream(new byte[] {2, 3, 4}));

        var response = controller.stream(songId, "bytes=2-4");
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        ((StreamingResponseBody) response.getBody()).writeTo(body);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.PARTIAL_CONTENT);
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_RANGE)).isEqualTo("bytes 2-4/6");
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_LENGTH)).isEqualTo("3");
        assertThat(body.toByteArray()).containsExactly(2, 3, 4);
    }

    @Test
    void rejectsUnsatisfiableRanges() throws Exception {
        when(streamingService.getTarget(songId)).thenReturn(localTarget());

        var response = controller.stream(songId, "bytes=6-8");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE);
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_RANGE)).isEqualTo("bytes */6");
    }

    @Test
    void streamsAudioThroughMvcResponseHandler() throws Exception {
        when(streamingService.getTarget(songId)).thenReturn(localTarget());
        when(streamingService.openRange("track.mp3", 2, 4))
                .thenReturn(new ByteArrayInputStream(new byte[] {2, 3, 4}));

        var mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        MvcResult result = mockMvc
                .perform(get("/api/v1/stream/{songId}", songId)
                        .header(HttpHeaders.RANGE, "bytes=2-4"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(result))
                .andExpect(status().isPartialContent())
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes 2-4/6"))
                .andExpect(content().bytes(new byte[] {2, 3, 4}));
    }

    @Test
    void redirectsCuratedAudioToItsVerifiedHost() throws Exception {
        URI source = URI.create("https://upload.wikimedia.org/example.mp3");
        when(streamingService.getTarget(songId))
                .thenReturn(new StreamingService.StreamTarget(source, null, null));

        var response = controller.stream(songId, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FOUND);
        assertThat(response.getHeaders().getLocation()).isEqualTo(source);
    }

    private StreamingService.StreamTarget localTarget() {
        return new StreamingService.StreamTarget(
                null,
                "track.mp3",
                new AudioStorageService.AudioMetadata(6, "\"6-1\"")
        );
    }
}
