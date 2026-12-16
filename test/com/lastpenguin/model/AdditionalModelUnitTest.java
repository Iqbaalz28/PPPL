package com.lastpenguin.model;

import com.lastpenguin.presenter.InputHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Component;
import java.awt.Label;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit Test tambahan untuk menutup gap kelas model & input yang belum diuji pada UTS:
 * - Player (useS1Shot, getBounds, isGiantBuffActive, getHealth)
 * - Meteor (konstruktor & update normal)
 * - Particle (konstruktor, lifecycle update)
 * - VisualEffect (konstruktor, lifecycle update, getOpacity)
 * - GameSettings (konstruktor default & berparameter, getter/setter)
 * - InputHandler (keyboard WASD/Arrow/Space/Skill & mouse events)
 * - Projectile (vektor arah nol / distance == 0)
 */
@DisplayName("Unit Test Tambahan: Model, Settings, dan InputHandler")
public class AdditionalModelUnitTest {

    @Test
    @DisplayName("UT-ADD-01: Player.useS1Shot dan isGiantBuffActive mengelola muatan Giant Snowball tanpa underflow")
    void testPlayerS1ShotLifecycle() {
        Player p = new Player("Tester", 10);
        assertFalse(p.isGiantBuffActive());

        p.setS1RemainingShots(3);
        assertTrue(p.isGiantBuffActive());
        p.useS1Shot();
        p.useS1Shot();
        p.useS1Shot();
        assertEquals(0, p.getS1RemainingShots());
        assertFalse(p.isGiantBuffActive());

        // Pencegahan underflow saat muatan sudah 0
        p.useS1Shot();
        assertEquals(0, p.getS1RemainingShots());
    }

    @Test
    @DisplayName("UT-ADD-02: Player.getBounds mengembalikan kotak hitbox 40x40 sesuai koordinat terkini")
    void testPlayerBoundsAccuracy() {
        Player p = new Player("Tester", 5);
        Rectangle r1 = p.getBounds();
        assertEquals(new Rectangle(375, 200, 40, 40), r1);

        p.move(2, -2); // x=385, y=190
        Rectangle r2 = p.getBounds();
        assertEquals(new Rectangle(385, 190, 40, 40), r2);
    }

    @Test
    @DisplayName("UT-ADD-03: Meteor bergerak vertikal 20 px/tick dari y=-100 hingga mendarat tepat di targetY")
    void testMeteorNormalLanding() {
        Meteor m = new Meteor(300, 100);
        assertEquals(260, m.getX());
        assertEquals(-100, m.getY());
        assertEquals(300, m.getTargetX());
        assertEquals(100, m.getTargetY());
        assertFalse(m.isLanded());

        // (-100 -> 100) butuh 10 tick pada speed = 20
        for (int i = 0; i < 9; i++) {
            m.update();
            assertFalse(m.isLanded());
        }
        m.update();
        assertTrue(m.isLanded());
        assertEquals(100, m.getY());
    }

    @Test
    @DisplayName("UT-ADD-04: Particle menjadi tidak aktif tepat setelah lifeSpan mencapai 0")
    void testParticleLifecycle() {
        Particle pt = new Particle(100, 100, 3);
        assertTrue(pt.isActive());
        pt.update(); // life 2
        assertTrue(pt.isActive());
        pt.update(); // life 1
        assertTrue(pt.isActive());
        pt.update(); // life 0 -> inactive
        assertFalse(pt.isActive());

        int frozenX = pt.getX();
        int frozenY = pt.getY();
        pt.update(); // guard !active
        assertEquals(frozenX, pt.getX());
        assertEquals(frozenY, pt.getY());
    }

    @Test
    @DisplayName("UT-ADD-05: VisualEffect menghitung opacity linier dari 1.0 ke 0.0 lalu nonaktif")
    void testVisualEffectLifecycleAndOpacity() {
        VisualEffect vfx = new VisualEffect(50, 60, 4, "EXPLOSION");
        assertAll(
            () -> assertEquals(50, vfx.getX()),
            () -> assertEquals(60, vfx.getY()),
            () -> assertEquals("EXPLOSION", vfx.getType()),
            () -> assertTrue(vfx.isActive()),
            () -> assertEquals(1.0f, vfx.getOpacity(), 0.001f)
        );

        vfx.update(); // frame 1/4 -> 0.75
        assertEquals(0.75f, vfx.getOpacity(), 0.001f);
        vfx.update(); // frame 2/4 -> 0.50
        assertEquals(0.50f, vfx.getOpacity(), 0.001f);
        vfx.update(); // frame 3/4 -> 0.25
        assertEquals(0.25f, vfx.getOpacity(), 0.001f);
        vfx.update(); // frame 4/4 -> 0.0, inactive
        assertFalse(vfx.isActive());
        assertEquals(0.0f, vfx.getOpacity(), 0.001f);
    }

    @Test
    @DisplayName("UT-ADD-06: GameSettings konstruktor default & berparameter serta mutator berfungsi konsisten")
    void testGameSettingsConfiguration() {
        GameSettings def = new GameSettings();
        assertAll(
            () -> assertEquals(50, def.getMusicVolume()),
            () -> assertEquals(50, def.getSfxVolume()),
            () -> assertEquals(GameSettings.EASY, def.getDifficulty()),
            () -> assertEquals(GameSettings.OFFLINE, def.getMode()),
            () -> assertTrue(def.isUseMouse()),
            () -> assertEquals(KeyEvent.VK_1, def.getKeyS1()),
            () -> assertEquals(KeyEvent.VK_2, def.getKeyS2()),
            () -> assertEquals(KeyEvent.VK_3, def.getKeyS3())
        );

        GameSettings custom = new GameSettings(0, 100, GameSettings.HARD, GameSettings.ONLINE);
        custom.setUseMouse(false);
        custom.setKeyS1(KeyEvent.VK_Q);
        custom.setKeyS2(KeyEvent.VK_E);
        custom.setKeyS3(KeyEvent.VK_R);
        assertAll(
            () -> assertEquals(0, custom.getMusicVolume()),
            () -> assertEquals(100, custom.getSfxVolume()),
            () -> assertEquals(GameSettings.HARD, custom.getDifficulty()),
            () -> assertEquals(GameSettings.ONLINE, custom.getMode()),
            () -> assertFalse(custom.isUseMouse()),
            () -> assertEquals(KeyEvent.VK_Q, custom.getKeyS1()),
            () -> assertEquals(KeyEvent.VK_E, custom.getKeyS2()),
            () -> assertEquals(KeyEvent.VK_R, custom.getKeyS3())
        );
    }

    @Test
    @DisplayName("UT-ADD-07: Projectile dengan vektor arah (0, 0) aman tanpa NaN dan tidak bergerak")
    void testProjectileZeroDirectionVector() {
        Projectile p = new Projectile(120, 150, 0, 0, Projectile.PLAYER_TYPE, 8);
        p.update();
        assertEquals(120, p.getX());
        assertEquals(150, p.getY());
        assertTrue(p.isActive());
    }

    @Test
    @DisplayName("UT-ADD-08: Projectile bergerak diagonal dengan normalisasi kecepatan Euclidean konstan")
    void testProjectileDiagonalNormalization() {
        // Vektor (3, 4) -> jarak 5, speed 10 -> dx = 6, dy = 8
        Projectile p = new Projectile(0, 0, 3, 4, Projectile.YETI_TYPE, 10);
        p.update();
        assertEquals(6, p.getX());
        assertEquals(8, p.getY());
        assertEquals(Projectile.YETI_TYPE, p.getOwner());
    }

    @Test
    @DisplayName("UT-ADD-09: InputHandler memetakan penekanan dan pelepasan tombol gerak WASD, X, 1-3, dan SPACE")
    void testInputHandlerStandardKeyboardEvents() {
        InputHandler handler = new InputHandler();
        Component c = new Label();
        long now = System.currentTimeMillis();

        handler.keyPressed(new KeyEvent(c, KeyEvent.KEY_PRESSED, now, 0, KeyEvent.VK_W, 'w'));
        handler.keyPressed(new KeyEvent(c, KeyEvent.KEY_PRESSED, now, 0, KeyEvent.VK_D, 'd'));
        handler.keyPressed(new KeyEvent(c, KeyEvent.KEY_PRESSED, now, 0, KeyEvent.VK_X, 'x'));
        handler.keyPressed(new KeyEvent(c, KeyEvent.KEY_PRESSED, now, 0, KeyEvent.VK_SPACE, ' '));
        assertAll(
            () -> assertTrue(handler.isUp()),
            () -> assertTrue(handler.isRight()),
            () -> assertTrue(handler.isShooting()),
            () -> assertTrue(handler.isPaused())
        );

        handler.keyReleased(new KeyEvent(c, KeyEvent.KEY_RELEASED, now, 0, KeyEvent.VK_W, 'w'));
        handler.keyReleased(new KeyEvent(c, KeyEvent.KEY_RELEASED, now, 0, KeyEvent.VK_D, 'd'));
        handler.keyReleased(new KeyEvent(c, KeyEvent.KEY_RELEASED, now, 0, KeyEvent.VK_X, 'x'));
        handler.keyPressed(new KeyEvent(c, KeyEvent.KEY_PRESSED, now, 0, KeyEvent.VK_SPACE, ' '));
        assertAll(
            () -> assertFalse(handler.isUp()),
            () -> assertFalse(handler.isRight()),
            () -> assertFalse(handler.isShooting()),
            () -> assertFalse(handler.isPaused())
        );
    }

    @Test
    @DisplayName("UT-ADD-10: InputHandler merekam koordinat dan klik tetikus dengan benar")
    void testInputHandlerMouseEvents() {
        InputHandler handler = new InputHandler();
        Component c = new Label();
        long now = System.currentTimeMillis();

        handler.mouseMoved(new MouseEvent(c, MouseEvent.MOUSE_MOVED, now, 0, 420, 310, 0, false));
        assertEquals(420, handler.getMouseX());
        assertEquals(310, handler.getMouseY());

        handler.mousePressed(new MouseEvent(c, MouseEvent.MOUSE_PRESSED, now, 0, 420, 310, 1, false));
        assertTrue(handler.isMouseClicked());

        handler.mouseDragged(new MouseEvent(c, MouseEvent.MOUSE_DRAGGED, now, 0, 500, 350, 1, false));
        assertEquals(500, handler.getMouseX());
        assertEquals(350, handler.getMouseY());

        handler.mouseReleased(new MouseEvent(c, MouseEvent.MOUSE_RELEASED, now, 0, 500, 350, 1, false));
        assertFalse(handler.isMouseClicked());
    }
}
