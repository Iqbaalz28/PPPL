package com.lastpenguin.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pengujian Boundary Value Analysis (BVA) Lanjutan (Method 4 dan Method 5)
 * untuk melengkapi syarat 5 method BVA Tugas Besar PPPL bersama 3 method UTS
 * di BoundaryValueAnalysisTest.java:
 *
 * Method 4: Meteor.update() -> Ambang pendaratan y >= targetY (y awal = -100, speed = 20)
 * Method 5: Player.updateTimers() -> Ambang pengurangan cooldown & ghostDuration (batas > 0)
 */
@DisplayName("Boundary Value Analysis Lanjutan (Method 4 & Method 5)")
public class ExtendedBoundaryValueAnalysisTest {

    // =========================================================================
    // METHOD 4: Meteor.update() - Ambang Pendaratan (y awal = -100, speed = 20)
    // =========================================================================

    @Test
    @DisplayName("BVA-M4-01: targetY = -100 (Tepat di posisi spawn y=-100 -> guard y < targetY False)")
    void testBvaMeteorTargetAtSpawnY() {
        Meteor m = new Meteor(200, -100);
        m.update();
        // Perilaku aktual (karakterisasi DEF-009): y=-100 tidak memenuhi y < -100 sehingga tetap di -100 & landed=false
        assertEquals(-100, m.getY());
        assertFalse(m.isLanded(), "Pada implementasi saat ini, targetY == -100 tidak memicu pendaratan (DEF-009)");
    }

    @Test
    @DisplayName("BVA-M4-02: targetY = -99 (Batas bawah valid Min+1 -> mendarat pada 1 tick dengan clamping)")
    void testBvaMeteorTargetJustBelowSpawn() {
        Meteor m = new Meteor(200, -99);
        m.update(); // -100 + 20 = -80 >= -99 -> clamped ke -99, landed = true
        assertEquals(-99, m.getY());
        assertTrue(m.isLanded());
    }

    @Test
    @DisplayName("BVA-M4-03: targetY = -81 (1 px di atas 1-step speed -> mendarat 1 tick, clamped)")
    void testBvaMeteorTargetBelowOneStep() {
        Meteor m = new Meteor(200, -81);
        m.update(); // -100 + 20 = -80 >= -81 -> clamped ke -81
        assertEquals(-81, m.getY());
        assertTrue(m.isLanded());
    }

    @Test
    @DisplayName("BVA-M4-04: targetY = -80 (Tepat 1 langkah speed = 20 -> mendarat tepat di tick 1)")
    void testBvaMeteorTargetExactOneStep() {
        Meteor m = new Meteor(200, -80);
        m.update(); // -100 + 20 = -80 == -80 -> landed = true
        assertEquals(-80, m.getY());
        assertTrue(m.isLanded());
    }

    @Test
    @DisplayName("BVA-M4-05: targetY = -79 (1 px di bawah 1-step -> belum mendarat tick 1, mendarat tick 2)")
    void testBvaMeteorTargetAboveOneStep() {
        Meteor m = new Meteor(200, -79);
        m.update(); // y = -80 < -79 -> belum landed
        assertEquals(-80, m.getY());
        assertFalse(m.isLanded());

        m.update(); // y = -60 >= -79 -> clamped ke -79, landed = true
        assertEquals(-79, m.getY());
        assertTrue(m.isLanded());
    }

    @Test
    @DisplayName("BVA-M4-06: targetY = 600 (Batas maksimum bawah layar arena -> mendarat tepat di 35 tick)")
    void testBvaMeteorTargetMaxArenaY() {
        Meteor m = new Meteor(400, 600);
        for (int i = 0; i < 34; i++) {
            m.update();
            assertFalse(m.isLanded());
        }
        m.update(); // tick ke-35: -100 + 700 = 600
        assertEquals(600, m.getY());
        assertTrue(m.isLanded());
    }

    // =========================================================================
    // METHOD 5: Player.updateTimers() - Ambang Countdown Cooldown & Ghost (> 0)
    // =========================================================================

    @Test
    @DisplayName("BVA-M5-01: Nilai negatif (-1) tidak mengalami pengurangan lebih lanjut")
    void testBvaPlayerTimersNegative() {
        Player p = new Player("TimerBVA", 10);
        p.setCooldownS1(-1);
        p.setCooldownS2(-1);
        p.setCooldownS3(-1);
        p.setGhostDuration(-1);

        p.updateTimers();

        assertAll(
            () -> assertEquals(-1, p.getCooldownS1()),
            () -> assertEquals(-1, p.getCooldownS2()),
            () -> assertEquals(-1, p.getCooldownS3()),
            () -> assertFalse(p.isGhost())
        );
    }

    @Test
    @DisplayName("BVA-M5-02: Nilai tepat pada ambang 0 tetap 0 (tidak underflow negatif)")
    void testBvaPlayerTimersZero() {
        Player p = new Player("TimerBVA", 10);
        p.setCooldownS1(0);
        p.setCooldownS2(0);
        p.setCooldownS3(0);
        p.setGhostDuration(0);

        p.updateTimers();

        assertAll(
            () -> assertEquals(0, p.getCooldownS1()),
            () -> assertEquals(0, p.getCooldownS2()),
            () -> assertEquals(0, p.getCooldownS3()),
            () -> assertFalse(p.isGhost())
        );
    }

    @Test
    @DisplayName("BVA-M5-03: Nilai batas minimum aktif (1) berkurang tepat ke 0 dan menonaktifkan Ghost Mode")
    void testBvaPlayerTimersOne() {
        Player p = new Player("TimerBVA", 10);
        p.setCooldownS1(1);
        p.setCooldownS2(1);
        p.setCooldownS3(1);
        p.setGhostDuration(1);
        assertTrue(p.isGhost());

        p.updateTimers();

        assertAll(
            () -> assertEquals(0, p.getCooldownS1()),
            () -> assertEquals(0, p.getCooldownS2()),
            () -> assertEquals(0, p.getCooldownS3()),
            () -> assertFalse(p.isGhost())
        );
    }

    @Test
    @DisplayName("BVA-M5-04: Nilai batas min+1 (2) berkurang menjadi 1 dan Ghost Mode tetap aktif")
    void testBvaPlayerTimersTwo() {
        Player p = new Player("TimerBVA", 10);
        p.setCooldownS1(2);
        p.setCooldownS2(2);
        p.setCooldownS3(2);
        p.setGhostDuration(2);

        p.updateTimers();

        assertAll(
            () -> assertEquals(1, p.getCooldownS1()),
            () -> assertEquals(1, p.getCooldownS2()),
            () -> assertEquals(1, p.getCooldownS3()),
            () -> assertTrue(p.isGhost())
        );
    }

    @Test
    @DisplayName("BVA-M5-05: Nilai durasi nominal maksimum Ghost (300) habis tepat pada tick ke-300")
    void testBvaPlayerGhostMaxNominal() {
        Player p = new Player("TimerBVA", 10);
        p.setGhostDuration(300);

        for (int i = 0; i < 299; i++) {
            p.updateTimers();
            assertTrue(p.isGhost(), "Ghost harus tetap aktif pada tick " + (i + 1));
        }
        p.updateTimers(); // tick ke-300 -> 0
        assertFalse(p.isGhost(), "Ghost harus berakhir tepat pada tick ke-300");
    }

    @Test
    @DisplayName("BVA-M5-06: Nilai cooldown maksimum S1/S3 (600) & S2 (900) berkurang tepat 1 pada tick pertama")
    void testBvaPlayerCooldownMaxNominal() {
        Player p = new Player("TimerBVA", 10);
        p.setCooldownS1(600);
        p.setCooldownS2(900);
        p.setCooldownS3(600);

        p.updateTimers();

        assertAll(
            () -> assertEquals(599, p.getCooldownS1()),
            () -> assertEquals(899, p.getCooldownS2()),
            () -> assertEquals(599, p.getCooldownS3())
        );
    }
}
