package com.pixelpet.app

import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * محاكاة جدولة المشاهد على JVM: كل مشهد يجب أن ينتهي وحده بلا انتظار مزامنة مفقود،
 * وأن تبقى كل شخصية على الشاشة وبإحداثيات منتهية طوال العرض.
 */
class StickSceneTest {

    @Test
    fun everySceneFinishesOnItsOwn() {
        val d = StickDirector(density = 2f, screenW = 1080)
        d.auto = false
        val dt = 1f / 60f
        for (k in 0 until 25) {
            d.playScene(k)
            var t = 0f
            while (d.actors.any { it.busy } && t < 90f) { d.update(dt); t += dt }
            assertTrue("المشهد $k عُلّق ولم ينته خلال 90 ثانية", d.actors.none { it.busy })
            for ((i, a) in d.actors.withIndex()) {
                assertTrue("المشهد $k شخصية $i: x غير منتهية", a.x.isFinite())
                assertTrue("المشهد $k شخصية $i: خرجت عن الشاشة x=${a.x}", a.x > 0f && a.x < 1080f)
                assertTrue("المشهد $k شخصية $i: pose غير منتهية", a.pose.nSa.isFinite() && a.pose.rot.isFinite())
            }
        }
    }

    @Test
    fun newMovesStaySolvableAndCompleteTheirTurn() {
        val p = SPose()
        val xy = FloatArray(2 * StickSolve.N)
        val moves = listOf(SAnim.STOMP, SAnim.ROLL, SAnim.TOSS, SAnim.DUCK, SAnim.MARCH, SAnim.STRETCH)
        for (a in moves) {
            for (i in 0..40) {
                StickAnims.apply(a, i * 0.05f, p)
                StickSolve.solve(p, xy)
                for (v in xy) assertTrue("$a: قيمة غير منتهية", v.isFinite())
            }
        }
        StickAnims.apply(SAnim.ROLL, 5f, p)
        assertTrue("الشقلبة الأمامية لم تكمل 360: rot=${p.rot}", abs(p.rot - 360f) < 0.01f)
        StickAnims.apply(SAnim.BACKFLIP, 5f, p)
        assertTrue("الشقلبة الخلفية لم تكمل 360: rot=${p.rot}", abs(p.rot + 360f) < 0.01f)
    }
}
