package com.lastpenguin.integration;

import com.lastpenguin.model.*;
import com.lastpenguin.presenter.GamePresenter;
import com.lastpenguin.presenter.InputHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Component;
import java.awt.Label;
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Suite Pengujian Reproduksi Defect Aktual (Defect Verification Tests).
 *
 * Sesuai prinsip Preserve Existing Project dan No Hallucination:
 * Kode sumber produksi (src/) TIDAK dimodifikasi demi memaksa test lulus.
 * Keempat test case di bawah menguji spesifikasi yang seharusnya benar menurut SRS;
 * kegagalan (FAIL) pada test ini menjadi bukti empiris langsung atas keberadaan
 * DEF-001, DEF-002, DEF-003, dan DEF-009 pada implementasi produksi saat ini.
 */
@DisplayName("Verifikasi Defect Aktual Produksi (Expected FAIL pada Kode Saat Ini)")
public class DefectVerificationTest {

    @Test
    @DisplayName("DEF-001: Pelepasan tombol custom keybinding Skill 1 (VK_Q) harus mereset flag isS1() ke false")
    void testDef001CustomSkillKeyRelease() {
        GameSettings settings = new GameSettings();
        settings.setKeyS1(KeyEvent.VK_Q);

        InputHandler handler = new InputHandler();
        handler.setSettings(settings);
        Component c = new Label();
        long now = System.currentTimeMillis();

        handler.keyPressed(new KeyEvent(c, KeyEvent.KEY_PRESSED, now, 0, KeyEvent.VK_Q, 'q'));
        assertTrue(handler.isS1(), "Saat tombol kustom Q ditekan, isS1() harus true");

        handler.keyReleased(new KeyEvent(c, KeyEvent.KEY_RELEASED, now + 10, 0, KeyEvent.VK_Q, 'q'));
        assertFalse(handler.isS1(),
            "DEF-001 TERBUKTI: InputHandler.keyReleased() tidak me-reset custom keyS1 (VK_Q), sehingga isS1() macet true!");
    }

    @Test
    @DisplayName("DEF-002: Spawning Yeti pada tingkat kesulitan MEDIUM harus menghasilkan speed = 2 (bukan 1)")
    void testDef002MediumDifficultyYetiSpeed() throws Exception {
        Player player = new Player("MedTester", 10);
        GameSettings settings = new GameSettings(100, 100, GameSettings.MEDIUM, GameSettings.OFFLINE);
        GamePanelStub viewStub = new GamePanelStub();
        SoundStub soundStub = new SoundStub();
        GamePresenter presenter = new GamePresenter(player, viewStub, settings, new GameOverCallbackStub());

        Field soundField = GamePresenter.class.getDeclaredField("soundManager");
        soundField.setAccessible(true);
        soundField.set(presenter, soundStub);

        // Pada MEDIUM, spawnRate = 120; panggil update() 121 kali untuk memicu spawn 1 Yeti
        for (int i = 0; i < 121; i++) {
            presenter.update();
        }
        assertFalse(presenter.getYetis().isEmpty(), "Harus ada minimal 1 Yeti yang lahir setelah 121 tick pada MEDIUM");
        int actualSpeed = presenter.getYetis().get(0).getSpeed();
        assertEquals(2, actualSpeed,
            "DEF-002 TERBUKTI: GamePresenter.java:144-145 memberikan difficultyValue=1 pada mode MEDIUM (bukan 2)!");
    }

    @Test
    @DisplayName("DEF-003: Dua proyektil pemain mengenai satu Yeti di frame yang sama hanya boleh mencatat 1 kill (+100 skor)")
    void testDef003DoubleKillRegistrationPrevention() throws Exception {
        Player player = new Player("CollisionTester", 10);
        GameSettings settings = new GameSettings(100, 100, GameSettings.EASY, GameSettings.OFFLINE);
        GamePanelStub viewStub = new GamePanelStub();
        SoundStub soundStub = new SoundStub();
        GamePresenter presenter = new GamePresenter(player, viewStub, settings, new GameOverCallbackStub());

        Field soundField = GamePresenter.class.getDeclaredField("soundManager");
        soundField.setAccessible(true);
        soundField.set(presenter, soundStub);

        presenter.getObstacles().clear();
        // Tambahkan 1 Yeti di (500, 300) dan 2 proyektil pemain yang sama-sama bertabrakan dengannya di tick berikutnya
        presenter.getYetis().add(new Yeti(500, 300, 1));
        presenter.getProjectiles().add(new Projectile(505, 305, 0, 0, Projectile.PLAYER_TYPE, 8));
        presenter.getProjectiles().add(new Projectile(510, 310, 0, 0, Projectile.PLAYER_TYPE, 8));

        presenter.update();

        assertEquals(1, player.getYetiKilled(),
            "DEF-003 TERBUKTI: 1 Yeti yang terkena 2 proyektil pada frame yang sama tercatat sebagai >1 kill!");
        assertEquals(100, player.getScore(),
            "DEF-003 TERBUKTI: Skor digandakan menjadi " + player.getScore() + " untuk 1 Yeti!");
    }

    @Test
    @DisplayName("DEF-009: Meteor dengan targetY <= -100 seharusnya segera berstatus landed agar tidak menggantung")
    void testDef009MeteorNonLandingWhenTargetAtOrAboveSpawn() {
        Meteor m = new Meteor(200, -100);
        m.update();
        assertTrue(m.isLanded(),
            "DEF-009 TERBUKTI: Meteor dengan targetY=-100 tidak pernah mendarat karena kondisi if (y < targetY) bernilai false!");
    }
}
