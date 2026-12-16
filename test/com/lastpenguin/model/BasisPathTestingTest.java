package com.lastpenguin.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pengujian Basis Path Testing eksplisit (1 test case per jalur independen) untuk 2 modul inti:
 * 1. Player.move(int dx, int dy) -> V(G) = 8 (8 jalur independen, 100% feasible)
 * 2. Yeti.trackPlayer(int playerX, int playerY) -> V(G) = 9 (7 jalur feasible terverifikasi; 2 jalur sintaktik infeasible terdokumentasi)
 */
@DisplayName("Basis Path Testing: Player.move & Yeti.trackPlayer")
public class BasisPathTestingTest {

    // =========================================================================
    // MODUL 1: Player.move(int dx, int dy) — V(G) = 8 (8 Independent Paths)
    // =========================================================================

    @Test
    @DisplayName("BP-M1-P1: 1->14 (!alive True -> early return)")
    void testPlayerMovePath1Dead() {
        Player p = new Player("BP", 10);
        p.die();
        p.move(5, 5);
        assertEquals(375, p.getX());
        assertEquals(200, p.getY());
    }

    @Test
    @DisplayName("BP-M1-P2: 1->2->3->5->6->8->10->12->14 (dx != 0, dalam batas arena)")
    void testPlayerMovePath2HorizontalInBounds() {
        Player p = new Player("BP", 10);
        p.move(1, 0);
        assertEquals(380, p.getX());
        assertEquals(200, p.getY());
        assertEquals(1, p.getLastDx());
        assertEquals(0, p.getLastDy());
    }

    @Test
    @DisplayName("BP-M1-P3: 1->2->3->4->5->6->8->10->12->14 (dx == 0, dy != 0, dalam batas arena)")
    void testPlayerMovePath3VerticalInBounds() {
        Player p = new Player("BP", 10);
        p.move(0, 1);
        assertEquals(375, p.getX());
        assertEquals(205, p.getY());
        assertEquals(0, p.getLastDx());
        assertEquals(1, p.getLastDy());
    }

    @Test
    @DisplayName("BP-M1-P4: 1->2->3->4->6->8->10->12->14 (dx == 0, dy == 0 -> diam)")
    void testPlayerMovePath4Stationary() {
        Player p = new Player("BP", 10);
        p.move(0, 0);
        assertEquals(375, p.getX());
        assertEquals(200, p.getY());
        assertEquals(0, p.getLastDx());
        assertEquals(-1, p.getLastDy());
    }

    @Test
    @DisplayName("BP-M1-P5: 1->2->3->5->6->7->8->10->12->14 (x < 0 -> clamp ke 0)")
    void testPlayerMovePath5ClampLeft() {
        Player p = new Player("BP", 10);
        p.move(-80, 0);
        assertEquals(0, p.getX());
        assertEquals(200, p.getY());
    }

    @Test
    @DisplayName("BP-M1-P6: 1->2->3->5->6->8->9->10->12->14 (x > 750 -> clamp ke 750)")
    void testPlayerMovePath6ClampRight() {
        Player p = new Player("BP", 10);
        p.move(80, 0);
        assertEquals(750, p.getX());
        assertEquals(200, p.getY());
    }

    @Test
    @DisplayName("BP-M1-P7: 1->2->3->4->5->6->8->10->11->12->14 (y < 0 -> clamp ke 0)")
    void testPlayerMovePath7ClampTop() {
        Player p = new Player("BP", 10);
        p.move(0, -50);
        assertEquals(375, p.getX());
        assertEquals(0, p.getY());
    }

    @Test
    @DisplayName("BP-M1-P8: 1->2->3->4->5->6->8->10->12->13->14 (y > 550 -> clamp ke 550)")
    void testPlayerMovePath8ClampBottom() {
        Player p = new Player("BP", 10);
        p.move(0, 80);
        assertEquals(375, p.getX());
        assertEquals(550, p.getY());
    }

    // =========================================================================
    // MODUL 2: Yeti.trackPlayer(int playerX, int playerY) — V(G) = 9
    // =========================================================================

    @Test
    @DisplayName("BP-M2-P1: Yeti mati (!alive True -> early return)")
    void testYetiTrackPath1Dead() {
        Yeti y = new Yeti(200, 200, 2);
        y.takeDamage(50);
        y.trackPlayer(300, 300);
        assertEquals(200, y.getX());
        assertEquals(200, y.getY());
    }

    @Test
    @DisplayName("BP-M2-P2: Target tepat di posisi Yeti (x==playerX, y==playerY -> dx=0, dy=0, BACK)")
    void testYetiTrackPath2SamePosition() {
        Yeti y = new Yeti(200, 200, 2);
        y.trackPlayer(200, 200);
        assertEquals(200, y.getX());
        assertEquals(200, y.getY());
        assertEquals(Yeti.BACK, y.getSpriteIndex() / 3);
    }

    @Test
    @DisplayName("BP-M2-P3: Target dominan di Kanan (x < playerX, y == playerY -> dx=+speed, RIGHT)")
    void testYetiTrackPath3RightDominant() {
        Yeti y = new Yeti(200, 200, 2);
        y.trackPlayer(260, 200);
        assertEquals(202, y.getX());
        assertEquals(200, y.getY());
        assertEquals(Yeti.RIGHT, y.getSpriteIndex() / 3);
    }

    @Test
    @DisplayName("BP-M2-P4: Target dominan di Kiri (x > playerX, y == playerY -> dx=-speed, LEFT)")
    void testYetiTrackPath4LeftDominant() {
        Yeti y = new Yeti(200, 200, 2);
        y.trackPlayer(140, 200);
        assertEquals(198, y.getX());
        assertEquals(200, y.getY());
        assertEquals(Yeti.LEFT, y.getSpriteIndex() / 3);
    }

    @Test
    @DisplayName("BP-M2-P5: Target dominan di Bawah/Depan (x == playerX, y < playerY -> dy=+speed, FRONT)")
    void testYetiTrackPath5FrontDominant() {
        Yeti y = new Yeti(200, 200, 2);
        y.trackPlayer(200, 260);
        assertEquals(200, y.getX());
        assertEquals(202, y.getY());
        assertEquals(Yeti.FRONT, y.getSpriteIndex() / 3);
    }

    @Test
    @DisplayName("BP-M2-P6: Target dominan di Atas/Belakang (x == playerX, y > playerY -> dy=-speed, BACK)")
    void testYetiTrackPath6BackDominant() {
        Yeti y = new Yeti(200, 200, 2);
        y.trackPlayer(200, 140);
        assertEquals(200, y.getX());
        assertEquals(198, y.getY());
        assertEquals(Yeti.BACK, y.getSpriteIndex() / 3);
    }

    @Test
    @DisplayName("BP-M2-P7: Target diagonal kanan-bawah dengan |dy| >= |dx| (dx=+speed, dy=+speed, FRONT)")
    void testYetiTrackPath7DiagonalFront() {
        Yeti y = new Yeti(200, 200, 3);
        y.trackPlayer(220, 280); // |dx|=20, |dy|=80 -> bergerak diagonal, hadap FRONT
        assertEquals(203, y.getX());
        assertEquals(203, y.getY());
        assertEquals(Yeti.FRONT, y.getSpriteIndex() / 3);
    }
}
