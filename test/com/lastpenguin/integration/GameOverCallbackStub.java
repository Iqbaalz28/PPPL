package com.lastpenguin.integration;

/**
 * Test Stub yang mengemulasikan Runnable callback onGameOver.
 * Menggantikan mekanisme persistensi database Main.startGame()
 * untuk memverifikasi bahwa presenter memicu penghentian permainan secara tepat.
 */
public class GameOverCallbackStub implements Runnable {
    private int executionCount = 0;

    @Override
    public void run() {
        executionCount++;
    }

    public int getExecutionCount() {
        return executionCount;
    }

    public boolean isExecuted() {
        return executionCount > 0;
    }
}
