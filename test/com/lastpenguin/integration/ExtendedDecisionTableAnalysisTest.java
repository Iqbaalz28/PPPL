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
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pengujian Decision Table Analysis Lanjutan (Method 4 & Method 5)
 * untuk melengkapi syarat 5 method Decision Table Tugas Besar PPPL bersama 3 method UTS
 * di DecisionTableAnalysisTest.java:
 *
 * Method 4: GamePresenter.handleSkills() — Aktivasi Skill 1 (Giant Snowball)
 *   Kondisi: C1 = input.isS1(), C2 = (cooldownS1 == 0), C3 = (remainingBullets >= 5) -> 2^3 = 8 Rule
 *
 * Method 5: GamePresenter.handleMovement() — Pemblokiran Navigasi Rintangan & Lubang Meteor
 *   Kondisi: C1 = nextBounds.intersects(obs), C2 = obs.isHole(), C3 = currentBounds.intersects(obs) -> 6 Rule Feasible
 */
@DisplayName("Decision Table Analysis Lanjutan (Method 4 & Method 5)")
public class ExtendedDecisionTableAnalysisTest {

    private Player player;
    private GameSettings settings;
    private GamePanelStub viewStub;
    private SoundStub soundStub;
    private GameOverCallbackStub callbackStub;
    private GamePresenter presenter;
    private Component dummyComponent;

    @BeforeEach
    void setUp() throws Exception {
        player = new Player("DecisionTester", 10);
        settings = new GameSettings(100, 100, GameSettings.EASY, GameSettings.OFFLINE);
        viewStub = new GamePanelStub();
        soundStub = new SoundStub();
        callbackStub = new GameOverCallbackStub();
        dummyComponent = new Label();

        presenter = new GamePresenter(player, viewStub, settings, callbackStub);
        Field soundField = GamePresenter.class.getDeclaredField("soundManager");
        soundField.setAccessible(true);
        soundField.set(presenter, soundStub);
    }

    private void pressKey(int keyCode, char keyChar) {
        presenter.getInput().keyPressed(
            new KeyEvent(dummyComponent, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, keyCode, keyChar)
        );
    }

    // =========================================================================
    // METHOD 4: GamePresenter.handleSkills() — Skill 1 (Giant Snowball) [8 Rules]
    // Formula: if (input.isS1() && player.getCooldownS1() == 0 && player.getRemainingBullets() >= 5)
    // =========================================================================

    @Test
    @DisplayName("DT-M4-R1: C1=T (isS1), C2=T (cd==0), C3=T (ammo>=5) -> Skill 1 AKTIF (ammo-5, shots=3, cd=600)")
    void testDtSkill1Rule1AllTrue() {
        player.setCooldownS1(0); // awal 10 peluru (>=5)
        pressKey(KeyEvent.VK_1, '1');
        presenter.update();

        assertEquals(5, player.getRemainingBullets());
        assertEquals(3, player.getS1RemainingShots());
        assertEquals(600, player.getCooldownS1());
        assertTrue(soundStub.hasPlayedEffect("sfx_keyboard.wav"));
    }

    @Test
    @DisplayName("DT-M4-R2: C1=T (isS1), C2=T (cd==0), C3=F (ammo<5) -> Tidak aktif (amunisi tidak cukup)")
    void testDtSkill1Rule2InsufficientAmmo() {
        player.addBullets(-6); // sisa 4 (<5)
        player.setCooldownS1(0);
        pressKey(KeyEvent.VK_1, '1');
        presenter.update();

        assertEquals(4, player.getRemainingBullets());
        assertEquals(0, player.getS1RemainingShots());
        assertEquals(0, player.getCooldownS1());
        assertFalse(soundStub.hasPlayedEffect("sfx_keyboard.wav"));
    }

    @Test
    @DisplayName("DT-M4-R3: C1=T (isS1), C2=F (cd>0), C3=T (ammo>=5) -> Tidak aktif (sedang cooldown)")
    void testDtSkill1Rule3OnCooldown() {
        player.setCooldownS1(100); // akan menjadi 99 saat updateTimers() sebelum handleSkills()
        pressKey(KeyEvent.VK_1, '1');
        presenter.update();

        assertEquals(10, player.getRemainingBullets());
        assertEquals(0, player.getS1RemainingShots());
        assertEquals(99, player.getCooldownS1());
        assertFalse(soundStub.hasPlayedEffect("sfx_keyboard.wav"));
    }

    @Test
    @DisplayName("DT-M4-R4: C1=T (isS1), C2=F (cd>0), C3=F (ammo<5) -> Tidak aktif")
    void testDtSkill1Rule4CooldownAndLowAmmo() {
        player.addBullets(-7); // sisa 3
        player.setCooldownS1(50);
        pressKey(KeyEvent.VK_1, '1');
        presenter.update();

        assertEquals(3, player.getRemainingBullets());
        assertEquals(0, player.getS1RemainingShots());
        assertEquals(49, player.getCooldownS1());
    }

    @Test
    @DisplayName("DT-M4-R5: C1=F (!isS1), C2=T (cd==0), C3=T (ammo>=5) -> Tidak aktif (tombol tidak ditekan)")
    void testDtSkill1Rule5NotPressed() {
        player.setCooldownS1(0);
        presenter.update();

        assertEquals(10, player.getRemainingBullets());
        assertEquals(0, player.getS1RemainingShots());
        assertEquals(0, player.getCooldownS1());
    }

    @Test
    @DisplayName("DT-M4-R6: C1=F (!isS1), C2=T (cd==0), C3=F (ammo<5) -> Tidak aktif")
    void testDtSkill1Rule6NotPressedLowAmmo() {
        player.addBullets(-8); // sisa 2
        presenter.update();

        assertEquals(2, player.getRemainingBullets());
        assertEquals(0, player.getS1RemainingShots());
    }

    @Test
    @DisplayName("DT-M4-R7: C1=F (!isS1), C2=F (cd>0), C3=T (ammo>=5) -> Tidak aktif, cooldown berkurang 1")
    void testDtSkill1Rule7NotPressedOnCooldown() {
        player.setCooldownS1(20);
        presenter.update();

        assertEquals(10, player.getRemainingBullets());
        assertEquals(0, player.getS1RemainingShots());
        assertEquals(19, player.getCooldownS1());
    }

    @Test
    @DisplayName("DT-M4-R8: C1=F (!isS1), C2=F (cd>0), C3=F (ammo<5) -> Tidak aktif, cooldown berkurang 1")
    void testDtSkill1Rule8AllFalse() {
        player.addBullets(-10); // sisa 0
        player.setCooldownS1(10);
        presenter.update();

        assertEquals(0, player.getRemainingBullets());
        assertEquals(0, player.getS1RemainingShots());
        assertEquals(9, player.getCooldownS1());
    }

    // =========================================================================
    // METHOD 5: GamePresenter.handleMovement() — Obstacle & Hole Blocking [6 Rules]
    // Formula:
    //   if (nextBounds.intersects(obsBounds)) {
    //     if (o.isHole()) { if (!currentBounds.intersects(obsBounds)) blocked = true; }
    //     else { blocked = true; }
    //   }
    // =========================================================================

    private void setSingleObstacle(Obstacle obs) {
        presenter.getObstacles().clear();
        presenter.getObstacles().add(obs);
    }

    @Test
    @DisplayName("DT-M5-R1: C1=T (next tabrak), C2=T (hole), C3=T (player sudah di dalam hole) -> BOLEH KELUAR")
    void testDtMovementRule1InsideHoleCanEscape() {
        // Player di (375, 200, 40x40); hole meliputi (350, 180, 160x102) -> currentBounds intersects hole
        setSingleObstacle(new Obstacle(350, 180, 160, 102, true, 300));
        pressKey(KeyEvent.VK_RIGHT, 'd');
        presenter.update();

        assertEquals(380, player.getX(), "Pemain yang terlanjur di dalam lubang harus tetap bisa bergerak keluar");
    }

    @Test
    @DisplayName("DT-M5-R2: C1=T (next tabrak), C2=T (hole), C3=F (player di luar hole) -> DIBLOKIR MASUK")
    void testDtMovementRule2OutsideHoleBlocked() {
        // Player (375..415); hole di x=416 -> current tidak intersects, next (380..420) intersects
        setSingleObstacle(new Obstacle(416, 180, 160, 102, true, 300));
        pressKey(KeyEvent.VK_RIGHT, 'd');
        presenter.update();

        assertEquals(375, player.getX(), "Pemain dari luar lubang harus diblokir memasuki kawah meteor");
    }

    @Test
    @DisplayName("DT-M5-R3: C1=T (next tabrak), C2=F (solid), C3=T (overlap solid) -> DIBLOKIR")
    void testDtMovementRule3SolidOverlapBlocked() {
        setSingleObstacle(new Obstacle(390, 200, 80, 80, 15));
        pressKey(KeyEvent.VK_RIGHT, 'd');
        presenter.update();

        assertEquals(375, player.getX(), "Rintangan solid harus memblokir pergerakan");
    }

    @Test
    @DisplayName("DT-M5-R4: C1=T (next tabrak), C2=F (solid), C3=F (di luar solid) -> DIBLOKIR")
    void testDtMovementRule4SolidOutsideBlocked() {
        setSingleObstacle(new Obstacle(416, 200, 80, 80, 30));
        pressKey(KeyEvent.VK_RIGHT, 'd');
        presenter.update();

        assertEquals(375, player.getX(), "Pemain harus diblokir saat melangkah ke rintangan solid di depannya");
    }

    @Test
    @DisplayName("DT-M5-R5: C1=F (next tidak tabrak), C2=T (hole jauh), C3=F -> BERGERAK BEBAS")
    void testDtMovementRule5NoIntersectHoleAllowed() {
        setSingleObstacle(new Obstacle(600, 400, 160, 102, true, 300));
        pressKey(KeyEvent.VK_RIGHT, 'd');
        presenter.update();

        assertEquals(380, player.getX(), "Pemain bergerak bebas bila tidak bersinggungan dengan lubang");
    }

    @Test
    @DisplayName("DT-M5-R6: C1=F (next tidak tabrak), C2=F (solid jauh), C3=F -> BERGERAK BEBAS")
    void testDtMovementRule6NoIntersectSolidAllowed() {
        setSingleObstacle(new Obstacle(600, 400, 80, 80, 30));
        pressKey(KeyEvent.VK_RIGHT, 'd');
        presenter.update();

        assertEquals(380, player.getX(), "Pemain bergerak bebas bila tidak bersinggungan dengan rintangan solid");
    }
}
