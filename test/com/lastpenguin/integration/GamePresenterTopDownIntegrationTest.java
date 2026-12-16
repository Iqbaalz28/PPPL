package com.lastpenguin.integration;

import com.lastpenguin.model.GameSettings;
import com.lastpenguin.model.Obstacle;
import com.lastpenguin.model.Player;
import com.lastpenguin.presenter.GamePresenter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Component;
import java.awt.Label;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Pengujian Integrasi Top-Down: GamePresenter dengan Stub")
public class GamePresenterTopDownIntegrationTest {

    private Player player;
    private GameSettings settings;
    private GamePanelStub viewStub;
    private SoundStub soundStub;
    private GameOverCallbackStub callbackStub;
    private GamePresenter presenter;
    private Component dummyComponent;

    @BeforeEach
    public void setUp() throws Exception {
        player = new Player("TopDownTester", 20);
        settings = new GameSettings(100, 100, GameSettings.EASY, GameSettings.OFFLINE);
        viewStub = new GamePanelStub();
        soundStub = new SoundStub();
        callbackStub = new GameOverCallbackStub();
        dummyComponent = new Label();

        presenter = new GamePresenter(player, viewStub, settings, callbackStub);

        // Injeksi SoundStub ke dalam GamePresenter via refleksi (Non-Destructive)
        Field soundField = GamePresenter.class.getDeclaredField("soundManager");
        soundField.setAccessible(true);
        soundField.set(presenter, soundStub);
    }

    @Test
    @DisplayName("INT-TD-01: Inisialisasi Arena dan Pembangkitan Rintangan Aman")
    public void testInitialObstacleSpawningAndSafeZone() {
        List<Obstacle> obstacles = presenter.getObstacles();
        assertNotNull(obstacles, "Daftar rintangan tidak boleh null");
        assertEquals(5, obstacles.size(), "GamePresenter harus menginisialisasi tepat 5 rintangan awal");

        Rectangle safeZone = new Rectangle(player.getX() - 50, player.getY() - 50, 150, 150);
        for (Obstacle o : obstacles) {
            Rectangle obsRect = new Rectangle(o.getX(), o.getY(), o.getWidth(), o.getHeight());
            assertFalse(obsRect.intersects(safeZone), 
                    "Rintangan tidak boleh berada di dalam zona aman pemain saat inisialisasi");
        }
    }

    @Test
    @DisplayName("INT-TD-02: Sinkronisasi Status Jeda (Pause State Handling)")
    public void testPauseStateHandling() {
        assertEquals(0, viewStub.getUpdatePauseUICount(), "Belum ada panggilan updatePauseUI sebelum loop");

        presenter.getInput().setPaused(true);
        presenter.update();

        assertTrue(viewStub.getUpdatePauseUICount() > 0, "Presenter harus memanggil view.updatePauseUI()");
        assertTrue(viewStub.getLastPauseState(), "ViewStub harus merekam status jeda bernilai true");
        assertTrue(viewStub.getRepaintCount() > 0, "Presenter harus memanggil view.repaint() saat jeda");
    }

    @Test
    @DisplayName("INT-TD-03: Transisi Game Over saat Kematian Pemain")
    public void testGameOverOnPlayerDeath() {
        assertFalse(callbackStub.isExecuted(), "Callback game-over belum boleh dieksekusi saat pemain hidup");

        player.die();
        assertFalse(player.isAlive(), "Pemain harus berstatus mati");

        // Eksekusi update game loop pertama kali setelah mati
        presenter.update();

        assertTrue(soundStub.hasPlayedEffect("sfx_game_over.wav"), 
                "Presenter harus memutar efek suara sfx_game_over.wav melalui SoundStub");
        assertTrue(callbackStub.isExecuted(), "Callback game-over harus dieksekusi");
        assertEquals(1, callbackStub.getExecutionCount(), "Callback game-over harus dieksekusi tepat 1 kali");

        // Eksekusi update berikutnya untuk menguji idempoten (tidak memicu callback berulang)
        presenter.update();
        assertEquals(1, callbackStub.getExecutionCount(), "Callback tidak boleh dipanggil lebih dari 1 kali (Idempoten)");
    }

    @Test
    @DisplayName("INT-TD-04: Transisi Game Over melalui Aksi Surrender")
    public void testSurrenderTransition() {
        assertTrue(player.isAlive(), "Pemain awalnya harus hidup");

        presenter.surrender();

        assertFalse(player.isAlive(), "Pemain harus berstatus mati setelah surrender");
        assertTrue(callbackStub.isExecuted(), "Callback game-over harus dipicu setelah surrender");
        assertTrue(soundStub.hasPlayedEffect("sfx_game_over.wav"), "Efek suara game over harus diputar");
    }

    @Test
    @DisplayName("INT-TD-05: Aktivasi Ghost Mode (Skill 3) dan Sinkronisasi Audio")
    public void testSkillGhostModeActivation() {
        assertEquals(20, player.getRemainingBullets(), "Amunisi awal pemain adalah 20");
        assertFalse(player.isGhost(), "Pemain awalnya tidak dalam mode ghost");

        // Simulasikan penekanan tombol Skill 3 (Key '3')
        KeyEvent keyEvent = new KeyEvent(dummyComponent, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, KeyEvent.VK_3, '3');
        presenter.getInput().keyPressed(keyEvent);

        presenter.update();

        assertEquals(17, player.getRemainingBullets(), "Amunisi pemain harus berkurang 3 setelah aktivasi Skill 3");
        assertTrue(player.isGhost(), "Mode ghost harus aktif pada pemain");
        assertTrue(soundStub.hasPlayedEffect("sfx_skill_ghost.wav"), 
                "SoundStub harus merekam pemutaran efek sfx_skill_ghost.wav");
    }

    @Test
    @DisplayName("INT-TD-06: Aktivasi Giant Snowball (Skill 1) dan Konsumsi Amunisi")
    public void testSkillGiantSnowballActivation() {
        assertEquals(20, player.getRemainingBullets(), "Amunisi awal pemain adalah 20");
        assertFalse(player.isGiantBuffActive(), "Buff giant snowball awalnya tidak aktif");

        // Simulasikan penekanan tombol Skill 1 (Key '1')
        KeyEvent keyEvent = new KeyEvent(dummyComponent, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, KeyEvent.VK_1, '1');
        presenter.getInput().keyPressed(keyEvent);

        presenter.update();

        assertEquals(15, player.getRemainingBullets(), "Amunisi pemain harus berkurang 5 setelah aktivasi Skill 1");
        assertTrue(player.isGiantBuffActive(), "Buff giant snowball harus aktif pada pemain");
        assertEquals(3, player.getS1RemainingShots(), "Pemain harus menerima 3 amunisi bola salju raksasa");
        assertTrue(soundStub.hasPlayedEffect("sfx_keyboard.wav"), 
                "SoundStub harus merekam efek suara aktivasi sfx_keyboard.wav");
    }
}
