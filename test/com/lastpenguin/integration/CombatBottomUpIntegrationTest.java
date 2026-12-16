package com.lastpenguin.integration;

import com.lastpenguin.model.Obstacle;
import com.lastpenguin.model.Player;
import com.lastpenguin.model.Projectile;
import com.lastpenguin.model.Yeti;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Pengujian Integrasi Bottom-Up: Klaster Interaksi Model dengan Driver")
public class CombatBottomUpIntegrationTest {

    private CombatIntegrationDriver driver;

    @BeforeEach
    public void setUp() {
        driver = new CombatIntegrationDriver();
    }

    @Test
    @DisplayName("INT-BU-01: Tabrakan Peluru Biasa terhadap Rintangan Destructible")
    public void testProjectileDestructibleObstacleImpact() {
        // Stimulus: Peluru biasa bergerak menuju rintangan es berdurabilitas HP 30
        Projectile bullet = new Projectile(100, 100, 1, 0, Projectile.PLAYER_TYPE, 8);
        Obstacle iceRock = new Obstacle(100, 100, 80, 80, 30);

        assertTrue(iceRock.isDestructible(), "Rintangan harus berstatus destructible");
        assertEquals(30, iceRock.getHp(), "HP awal rintangan adalah 30");
        assertTrue(bullet.isActive(), "Peluru awalnya harus aktif");

        // Eksekusi stimulus interaksi via Test Driver
        boolean impacted = driver.simulateProjectileObstacleImpact(bullet, iceRock);

        assertTrue(impacted, "Driver harus mendeteksi terjadinya impak");
        assertEquals(29, iceRock.getHp(), "HP rintangan harus berkurang 1 setelah terkena proyektil");
        assertFalse(bullet.isActive(), "Peluru non-piercing harus menjadi tidak aktif setelah menabrak rintangan");
    }

    @Test
    @DisplayName("INT-BU-02: Penetrasi Peluru Raksasa (Piercing) Menembus Rintangan")
    public void testPiercingProjectileThroughObstacle() {
        // Stimulus: Peluru raksasa piercing menabrak rintangan es
        Projectile giantBullet = new Projectile(100, 100, 1, 0, Projectile.PLAYER_TYPE, 8);
        giantBullet.setPiercing(true);
        Obstacle iceSpike = new Obstacle(100, 100, 80, 80, 15);

        assertEquals(15, iceSpike.getHp(), "HP awal rintangan duri es adalah 15");

        // Eksekusi stimulus interaksi via Test Driver
        boolean impacted = driver.simulateProjectileObstacleImpact(giantBullet, iceSpike);

        assertTrue(impacted, "Driver harus mendeteksi impak proyektil");
        assertEquals(14, iceSpike.getHp(), "HP rintangan harus berkurang 1");
        assertTrue(giantBullet.isActive(), "Peluru piercing harus tetap aktif untuk menembus target berikutnya");
    }

    @Test
    @DisplayName("INT-BU-03: Interaksi Peluru Melintasi Lubang Kawah Meteor")
    public void testProjectilePassingOverHole() {
        // Stimulus: Peluru biasa melintas di atas koordinat lubang kawah meteor (isHole = true)
        Projectile bullet = new Projectile(200, 200, 1, 0, Projectile.PLAYER_TYPE, 8);
        Obstacle meteorHole = new Obstacle(200, 200, 160, 100, true, 300);

        assertTrue(meteorHole.isHole(), "Rintangan harus berupa lubang kawah");

        // Eksekusi interaksi via Test Driver
        boolean impacted = driver.simulateProjectileObstacleImpact(bullet, meteorHole);

        assertFalse(impacted, "Peluru tidak boleh menabrak lubang kawah");
        assertTrue(bullet.isActive(), "Peluru harus tetap aktif melintas bebas di atas lubang");
    }

    @Test
    @DisplayName("INT-BU-04: Siklus Tempur Lengkap: Tembakan Pemain, Eliminasi Yeti, dan Skor")
    public void testPlayerCombatCycleWithYetiKillAndScoring() {
        Player player = new Player("Marksman", 10);
        Yeti yeti = new Yeti(300, 200, 1); // Posisi Yeti di (300, 200), HP 50

        // Pemain menembakkan 1 peluru ke arah Yeti
        player.useBullet();
        assertEquals(9, player.getRemainingBullets(), "Amunisi pemain harus berkurang 1");

        Projectile bullet = new Projectile(300, 200, 1, 0, Projectile.PLAYER_TYPE, 8);

        assertEquals(0, player.getScore(), "Skor awal pemain adalah 0");
        assertEquals(0, player.getYetiKilled(), "Jumlah pembunuhan awal adalah 0");
        assertTrue(yeti.isAlive(), "Yeti awalnya harus hidup");

        // Eksekusi siklus tempur via Test Driver
        boolean hit = driver.simulatePlayerCombatCycle(player, yeti, bullet);

        assertTrue(hit, "Driver harus mendeteksi tembakan mengenai Yeti");
        assertTrue(bullet.isHit(), "Proyektil harus berstatus hit");
        assertFalse(bullet.isActive(), "Peluru standar harus dinonaktifkan");
        assertFalse(yeti.isAlive(), "Yeti harus mati setelah menerima damage fatal (100 >= 50)");
        assertEquals(100, player.getScore(), "Pemain harus menerima hadiah 100 poin");
        assertEquals(1, player.getYetiKilled(), "Statistik Yeti killed pemain harus bertambah 1");
    }

    @Test
    @DisplayName("INT-BU-05: Pembatasan Navigasi Pemain Terhadang Rintangan Solid")
    public void testPlayerMovementBlockedBySolidObstacle() {
        Player player = new Player("Navigator", 10);
        // Atur posisi pemain secara eksplisit dengan memindahkan dari titik awal (375, 200)
        // Posisi awal Player adalah x=375, y=200
        int startX = player.getX();
        int startY = player.getY();

        // Rintangan padat tepat di depan pemain di arah kanan (X = 378, Y = 200, W = 80, H = 80)
        Obstacle solidRock = new Obstacle(startX + 4, startY, 80, 80);

        // Stimulus Driver: Pemain mencoba bergerak ke kanan (dx = 1, dy = 0)
        boolean canMove = driver.simulatePlayerMovementConstraint(player, 1, 0, solidRock);

        assertFalse(canMove, "Pergerakan harus diblokir oleh rintangan solid");
        assertEquals(startX, player.getX(), "Koordinat X pemain tidak boleh bergeser saat terblokir");
        assertEquals(startY, player.getY(), "Koordinat Y pemain tidak boleh berubah");
    }

    @Test
    @DisplayName("INT-BU-06: Pergerakan Bebas Pemain saat Tidak Ada Hambatan")
    public void testPlayerMovementAllowedWhenNoObstacle() {
        Player player = new Player("Explorer", 10);
        int startX = player.getX();
        int startY = player.getY();

        // Rintangan terletak jauh di luar jangkauan (X = 700, Y = 500)
        Obstacle farObstacle = new Obstacle(700, 500, 80, 80);

        // Stimulus Driver: Pemain bergerak ke kanan (dx = 1, dy = 0)
        boolean canMove = driver.simulatePlayerMovementConstraint(player, 1, 0, farObstacle);

        assertTrue(canMove, "Pergerakan harus diizinkan bila tidak ada hambatan");
        assertEquals(startX + 5, player.getX(), "Koordinat X pemain harus bertambah 5 piksel");
    }

    @Test
    @DisplayName("INT-BU-07: Interaksi Kawah Meteor terhadap Pemain di Luar Lubang")
    public void testPlayerMovementPreventedFromEnteringMeteorHole() {
        Player player = new Player("HoleAvoider", 10);
        int startX = player.getX();
        int startY = player.getY();

        // Lubang kawah meteor tepat di depan pemain (berjarak 41 piksel agar di luar bounds awal 40px)
        // currentBounds: [startX, startX + 40] -> tidak menyentuh [startX + 41, ...]
        // nextBounds saat dx=1: [startX + 5, startX + 45] -> menyentuh [startX + 41, ...]
        Obstacle hole = new Obstacle(startX + 41, startY, 160, 100, true, 300);

        // Pemain berada di luar lubang, mencoba melangkah masuk
        boolean canMove = driver.simulatePlayerMovementConstraint(player, 1, 0, hole);

        assertFalse(canMove, "Pemain di luar kawah tidak boleh dapat menembus ke dalam lubang");
        assertEquals(startX, player.getX(), "Pemain harus tetap di posisi luar kawah");
    }
}
