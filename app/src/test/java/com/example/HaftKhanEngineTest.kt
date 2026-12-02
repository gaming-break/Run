package com.example

import com.example.audio.PersianAudioEngine
import com.example.data.HeroCharacter
import com.example.game.BossProjectile
import com.example.game.BossState
import com.example.game.BossType
import com.example.game.EnemyEntity
import com.example.game.EnemyType
import com.example.game.HaftKhanGameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HaftKhanEngineTest {

    @Test
    fun startRun_initializesSurfacesAndScrollsDistance() {
        val engine = HaftKhanGameEngine(PersianAudioEngine())
        engine.startNewRun(HeroCharacter.ROSTAM)

        assertTrue(engine.isRunning)
        assertTrue(engine.surfaces.isNotEmpty())
        assertEquals(3, engine.hearts)

        repeat(30) {
            engine.step(0.016f)
        }

        assertTrue("Distance should advance during run", engine.distanceFloat > 1f)
        assertTrue("Score should advance during run", engine.score > 0)
    }

    @Test
    fun jumpAndSlide_updatePlayerPhysicsAndHitbox() {
        val engine = HaftKhanGameEngine(PersianAudioEngine())
        engine.startNewRun(HeroCharacter.GORDAFARID)
        engine.step(0.016f)

        val standingH = engine.playerHeight
        engine.triggerSlideOrSlam()
        assertTrue("Slide should reduce hitbox height", engine.playerHeight < standingH)

        engine.triggerJump()
        engine.step(0.016f)
        assertFalse("Hero should be airborne after jump", engine.onGround)
        assertTrue("Vertical velocity should be upward", engine.playerVy < 0f)
    }

    @Test
    fun slash_defeatsEnemyAndReflectsBossProjectile() {
        val engine = HaftKhanGameEngine(PersianAudioEngine())
        engine.startNewRun(HeroCharacter.ROSTAM)
        engine.step(0.016f)

        val foe = EnemyEntity(
            id = 999L,
            type = EnemyType.DIV_E_SIAH,
            x = engine.playerX + 18f,
            y = engine.playerY,
            vx = 0f
        )
        engine.enemies.add(foe)

        val boss = BossState(
            type = BossType.AZHDAHA,
            hp = 4,
            x = engine.playerX + 180f,
            y = 130f,
            baseY = 130f
        )
        engine.activeBoss = boss
        val orb = BossProjectile(
            id = 1000L,
            x = engine.playerX + 20f,
            y = engine.playerY + 10f,
            vx = -120f,
            vy = 0f
        )
        engine.projectiles.add(orb)

        engine.triggerSlash()
        engine.step(0.016f)

        assertFalse("Slashed enemy should be defeated", foe.alive)
        assertTrue("Slashed projectile should reflect toward boss", orb.reflected)
        assertTrue("Reflected projectile velocity should move right", orb.vx > 0f)
    }
}
