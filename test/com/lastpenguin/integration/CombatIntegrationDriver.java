package com.lastpenguin.integration;

import com.lastpenguin.model.Obstacle;
import com.lastpenguin.model.Player;
import com.lastpenguin.model.Projectile;
import com.lastpenguin.model.Yeti;
import java.awt.Rectangle;

/**
 * Test Driver (Test Harness) aktif untuk pengujian integrasi Bottom-Up.
 * Mengoordinasikan interaksi fisik dan matematis antar entitas domain tingkat bawah:
 * Player, Projectile, Obstacle, dan Yeti.
 */
public class CombatIntegrationDriver {

    /**
     * Menstimulasikan tabrakan antara peluru dan rintangan arena.
     * Mengemulasikan logika GamePresenter.handleCombat baris 330-337.
     */
    public boolean simulateProjectileObstacleImpact(Projectile p, Obstacle o) {
        Rectangle pBounds = p.getBounds();
        Rectangle oBounds = new Rectangle(o.getX(), o.getY(), o.getWidth(), o.getHeight());

        if (!o.isHole() && pBounds.intersects(oBounds)) {
            o.takeDamage();
            if (!p.isPiercing()) {
                p.setActive(false);
            }
            return true;
        }
        return false;
    }

    /**
     * Menstimulasikan siklus tempur: tembakan peluru mengenai Yeti.
     * Mengemulasikan logika GamePresenter.checkCollisions baris 395-405.
     */
    public boolean simulatePlayerCombatCycle(Player player, Yeti yeti, Projectile bullet) {
        if (bullet.getBounds().intersects(yeti.getBounds())) {
            yeti.takeDamage(100);
            bullet.setHit(true);
            if (!bullet.isPiercing()) {
                bullet.setActive(false);
            }
            if (!yeti.isAlive()) {
                player.registerKill(100);
            }
            return true;
        }
        return false;
    }

    /**
     * Menstimulasikan pembatasan navigasi pemain akibat rintangan fisik.
     * Mengemulasikan logika GamePresenter.handleMovement baris 166-181.
     */
    public boolean simulatePlayerMovementConstraint(Player player, int dx, int dy, Obstacle obstacle) {
        Rectangle currentBounds = player.getBounds();
        Rectangle nextBounds = new Rectangle(player.getX() + dx * 5, player.getY() + dy * 5, 40, 40);
        Rectangle obsBounds = new Rectangle(obstacle.getX(), obstacle.getY(), obstacle.getWidth(), obstacle.getHeight());

        boolean blocked = false;
        if (nextBounds.intersects(obsBounds)) {
            if (obstacle.isHole()) {
                if (!currentBounds.intersects(obsBounds)) {
                    blocked = true;
                }
            } else {
                blocked = true;
            }
        }

        if (!blocked) {
            player.move(dx, dy);
        }
        return !blocked;
    }
}
