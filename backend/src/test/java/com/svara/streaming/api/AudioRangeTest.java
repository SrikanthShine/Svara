package com.svara.streaming.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AudioRangeTest {
    @Test
    void parsesExplicitAndSuffixRanges() {
        assertThat(AudioRange.parse("bytes=10-19", 100))
                .contains(new AudioRange(10, 19, true));
        assertThat(AudioRange.parse("bytes=-12", 100))
                .contains(new AudioRange(88, 99, true));
        assertThat(AudioRange.parse(null, 100))
                .contains(new AudioRange(0, 99, false));
    }

    @Test
    void rejectsMalformedMultipleAndUnsatisfiableRanges() {
        assertThat(AudioRange.parse("bytes=100-110", 100)).isEmpty();
        assertThat(AudioRange.parse("bytes=0-5,10-15", 100)).isEmpty();
        assertThat(AudioRange.parse("bytes=-0", 100)).isEmpty();
        assertThat(AudioRange.parse("items=0-1", 100)).isEmpty();
    }
}
