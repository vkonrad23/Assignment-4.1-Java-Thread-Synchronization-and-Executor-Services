package com.example.threading;

import org.junit.jupiter.api.Test;

import javax.sound.sampled.AudioInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MusicThreadToneTest {

    @Test
    void inMemoryTone_isMonoPcm() throws Exception {
        try (AudioInputStream ais = MusicThread.buildInMemoryTone()) {
            var format = ais.getFormat();
            assertEquals(22050f, format.getSampleRate());
            assertEquals(16, format.getSampleSizeInBits());
            assertEquals(1, format.getChannels());
        }
    }
}
