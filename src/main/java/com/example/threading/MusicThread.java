package com.example.threading;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Interruptible background playback of a WAV (optional {@code sample.wav} in working dir,
 * or an in-memory generated tone).
 * Press Enter in the console to interrupt the music thread.
 */
public final class MusicThread {

    public static void main(String[] args) throws Exception {
        Path wavPath = Path.of("sample.wav");
        AudioInputStream ais;
        if (Files.isReadable(wavPath)) {
            ais = AudioSystem.getAudioInputStream(wavPath.toFile());
        } else {
            ais = buildInMemoryTone();
        }

        Thread player = new Thread(() -> playUntilInterrupted(ais), "music-player");
        player.setDaemon(true);
        player.start();

        System.out.println("Playing in background. Press Enter to stop...");
        System.in.read();
        player.interrupt();
        player.join(2_000);
        System.out.println("Stopped.");
    }

    static AudioInputStream buildInMemoryTone() {
        float sampleRate = 22050f;
        int sampleSizeBits = 16;
        int channels = 1;
        boolean signed = true;
        boolean bigEndian = false;
        AudioFormat format = new AudioFormat(sampleRate, sampleSizeBits, channels, signed, bigEndian);

        float durationSec = 0.25f;
        int frameSize = format.getFrameSize();
        int numFrames = (int) (sampleRate * durationSec);
        byte[] pcm = new byte[numFrames * frameSize];
        for (int i = 0; i < numFrames; i++) {
            double t = i / sampleRate;
            short s = (short) (Short.MAX_VALUE * 0.2 * Math.sin(2 * Math.PI * 440 * t));
            int off = i * frameSize;
            pcm[off] = (byte) (s & 0xff);
            pcm[off + 1] = (byte) ((s >> 8) & 0xff);
        }
        return new AudioInputStream(new ByteArrayInputStream(pcm), format, numFrames);
    }

    private static void playUntilInterrupted(AudioInputStream ais) {
        try (Clip clip = AudioSystem.getClip()) {
            clip.open(ais);
            clip.loop(Clip.LOOP_CONTINUOUSLY);
            clip.start();
            while (!Thread.currentThread().isInterrupted() && clip.isRunning()) {
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            clip.stop();
            clip.flush();
        } catch (LineUnavailableException | IOException e) {
            System.err.println("Audio error: " + e.getMessage());
        }
    }
}
