package com.lastpenguin.integration;

import com.lastpenguin.view.Sound;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Test Stub yang mengemulasikan Sound untuk pengujian integrasi Top-Down.
 * Menetralisasi panggilan AudioSystem dan mencatat riwayat pemutaran efek suara.
 */
public class SoundStub extends Sound {
    private final List<String> playedEffects = new ArrayList<>();
    private final List<String> playedMusic = new ArrayList<>();
    private boolean musicStopped = false;

    @Override
    public void playEffect(String fileName) {
        playedEffects.add(fileName);
    }

    @Override
    public void playMusic(String fileName) {
        playedMusic.add(fileName);
    }

    @Override
    public void stopMusic() {
        this.musicStopped = true;
    }

    public List<String> getPlayedEffects() {
        return Collections.unmodifiableList(playedEffects);
    }

    public boolean hasPlayedEffect(String fileName) {
        return playedEffects.contains(fileName);
    }

    public int getEffectCallCount(String fileName) {
        int count = 0;
        for (String s : playedEffects) {
            if (s.equals(fileName)) count++;
        }
        return count;
    }

    public boolean isMusicStopped() {
        return musicStopped;
    }
}
