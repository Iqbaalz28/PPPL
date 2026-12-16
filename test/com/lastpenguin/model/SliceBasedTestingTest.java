package com.lastpenguin.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pengujian Slice-Based Testing (Program Slicing: Static & Dynamic Slicing)
 * sesuai referensi perkuliahan PPPL_07.pdf (hlm. 29-34), PPPL_08.pdf (hlm. 6-8),
 * dan Jorgensen & DeVries (2021).
 *
 * Catatan Audit Terminologi:
 * Instruksi Tugas Besar menyebut "slide-based testing"; berdasarkan audit materi kuliah
 * resmi dosen pengampu (PPPL_07 & PPPL_08), istilah tersebut merujuk pada teknik
 * Slice-Based Testing (Program Slicing S(v, n)).
 */
@DisplayName("Slice-Based Testing (Program Slicing S(v, n))")
public class SliceBasedTestingTest {

    // =========================================================================
    // TARGET 1: Player.move(int dx, int dy) — Slices S(x, 46), S(y, 46), S(lastDx, 41)
    // =========================================================================

    @Test
    @DisplayName("SL-M1-01: Dynamic Slice S(x, 46) saat alive=true, dx=10, dy=0 (tanpa clamping)")
    void testSlicePlayerXNormal() {
        Player p = new Player("Slice", 10);
        p.move(10, 0); // baris dieksekusi utk x: 34(F), 35, 43(F), 44(F)
        assertEquals(425, p.getX());
    }

    @Test
    @DisplayName("SL-M1-02: Dynamic Slice S(x, 46) saat alive=true, dx=-100 (memicu clamping x=0 baris 43)")
    void testSlicePlayerXClampedLow() {
        Player p = new Player("Slice", 10);
        p.move(-100, 0); // baris dieksekusi utk x: 34(F), 35, 43(T -> x=0), 44(F)
        assertEquals(0, p.getX());
    }

    @Test
    @DisplayName("SL-M1-03: Dynamic Slice S(y, 46) saat alive=true, dy=100 (memicu clamping y=550 baris 46)")
    void testSlicePlayerYClampedHigh() {
        Player p = new Player("Slice", 10);
        p.move(0, 100); // baris dieksekusi utk y: 34(F), 36, 45(F), 46(T -> y=550)
        assertEquals(550, p.getY());
    }

    @Test
    @DisplayName("SL-M1-04: Dynamic Slice S(lastDx, 41) & S(lastDy, 41) berubah hanya ketika dx!=0 || dy!=0")
    void testSlicePlayerFacingDirection() {
        Player p = new Player("Slice", 10);
        p.move(0, 0); // baris 38 False -> lastDx=0, lastDy=-1 tidak tersentuh
        assertEquals(0, p.getLastDx());
        assertEquals(-1, p.getLastDy());

        p.move(-1, 1); // baris 38 True -> baris 39-40 dieksekusi
        assertEquals(-1, p.getLastDx());
        assertEquals(1, p.getLastDy());
    }

    @Test
    @DisplayName("SL-M1-05: Dynamic Slice S(x, 46) saat alive=false hanya mengeksekusi guard baris 34")
    void testSlicePlayerDeadEarlyExit() {
        Player p = new Player("Slice", 10);
        p.die();
        p.move(99, 99); // hanya baris 34(T) -> return
        assertEquals(375, p.getX());
        assertEquals(200, p.getY());
    }

    // =========================================================================
    // TARGET 2: Yeti.trackPlayer(int playerX, int playerY) — Slices S(x,50), S(y,51), S(direction,48)
    // =========================================================================

    @Test
    @DisplayName("SL-M2-01: Static/Dynamic Slice S(x, 50) saat x < playerX (baris 34, 36, 38, 50)")
    void testSliceYetiXIncrement() {
        Yeti y = new Yeti(100, 100, 3);
        y.trackPlayer(250, 100);
        assertEquals(103, y.getX());
    }

    @Test
    @DisplayName("SL-M2-02: Static/Dynamic Slice S(y, 51) saat y > playerY (baris 34, 36, 41, 42, 51)")
    void testSliceYetiYDecrement() {
        Yeti y = new Yeti(100, 200, 2);
        y.trackPlayer(100, 50);
        assertEquals(198, y.getY());
    }

    @Test
    @DisplayName("SL-M2-03: Slice S(direction, 48) membuktikan assignment baris 38-42 selalu ditimpa baris 44-48 (DEF-010)")
    void testSliceYetiDirectionOverwriteProof() {
        Yeti y = new Yeti(100, 100, 2);
        // Baris 38 set direction=RIGHT, lalu baris 41 set direction=FRONT,
        // namun baris 44-45 (|200-100| > |110-100|) menimpa akhir menjadi RIGHT
        y.trackPlayer(200, 110);
        assertEquals(Yeti.RIGHT, y.getSpriteIndex() / 3);

        // Sebaliknya bila |dy| == |dx| (tie), cabang else baris 46-47 memaksa FRONT
        Yeti yTie = new Yeti(100, 100, 2);
        yTie.trackPlayer(150, 150);
        assertEquals(Yeti.FRONT, yTie.getSpriteIndex() / 3);
    }

    @Test
    @DisplayName("SL-M2-04: Dynamic Slice S(animationStep, 76) memverifikasi pergantian frame tepat setelah 13 tick")
    void testSliceYetiAnimationCounterThreshold() {
        Yeti y = new Yeti(100, 100, 1);
        // animationStep awal = 1, animationCounter awal = 0
        for (int i = 0; i < 12; i++) {
            y.trackPlayer(200, 100); // counter: 1..12 (tidak > 12 -> step tetap 1)
            assertEquals(1, y.getSpriteIndex() % 3);
        }
        // Tick ke-13: counter = 13 > 12 -> animationStep naik ke 2, counter reset ke 0
        y.trackPlayer(200, 100);
        assertEquals(2, y.getSpriteIndex() % 3);
    }

    @Test
    @DisplayName("SL-M2-05: Dynamic Slice S(animationStep, 76) wrap-around dari step 2 kembali ke step 0")
    void testSliceYetiAnimationWrapAround() {
        Yeti y = new Yeti(100, 100, 1);
        // 13 tick -> step 2; 13 tick berikutnya (total 26) -> step 3 > 2 -> wrap ke 0
        for (int i = 0; i < 26; i++) {
            y.trackPlayer(200, 100);
        }
        assertEquals(0, y.getSpriteIndex() % 3);
    }
}
