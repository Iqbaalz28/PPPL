package com.lastpenguin.integration;

import com.lastpenguin.view.GamePanel;
import java.awt.Graphics;

/**
 * Test Stub yang mengemulasikan GamePanel untuk pengujian integrasi Top-Down.
 * Menetralisasi rendering grafis Swing dan mencatat interaksi pemanggilan
 * dari GamePresenter.
 */
public class GamePanelStub extends GamePanel {
    private int repaintCount = 0;
    private int updatePauseUICount = 0;
    private boolean lastPauseState = false;
    private boolean requestFocusCalled = false;

    public GamePanelStub() {
        super(e -> {}, e -> {}, e -> {});
    }

    @Override
    public void updatePauseUI(boolean isPaused) {
        this.updatePauseUICount++;
        this.lastPauseState = isPaused;
    }

    @Override
    public void repaint() {
        this.repaintCount++;
    }

    @Override
    public boolean requestFocusInWindow() {
        this.requestFocusCalled = true;
        return true;
    }

    @Override
    protected void paintComponent(Graphics g) {
        // Bypass visual rendering to avoid Swing AWT dependencies
    }

    public int getRepaintCount() { return repaintCount; }
    public int getUpdatePauseUICount() { return updatePauseUICount; }
    public boolean getLastPauseState() { return lastPauseState; }
    public boolean isRequestFocusCalled() { return requestFocusCalled; }
}
