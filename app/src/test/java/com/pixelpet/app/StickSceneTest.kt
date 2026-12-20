package com.pixelpet.app

import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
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
        for (k in 0 until d.sceneCount) {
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
        val moves = listOf(SAnim.STOMP, SAnim.ROLL, SAnim.TOSS, SAnim.DUCK, SAnim.MARCH, SAnim.STRETCH,
            SAnim.TIPTOE, SAnim.PUSHUP, SAnim.ROPE, SAnim.PULL, SAnim.WOBBLE, SAnim.DUSTOFF,
            SAnim.SCRATCH, SAnim.KNEEL,
            SAnim.CARTWHEEL, SAnim.SKIP, SAnim.CRAWL, SAnim.SHIVER, SAnim.KNOCK, SAnim.HOIST,
            SAnim.CLIMB, SAnim.PEER, SAnim.SQUAT, SAnim.TWIRL, SAnim.SNEEZE, SAnim.BACKPEDAL,
            SAnim.LEAP, SAnim.HOPSCOTCH, SAnim.TWIST, SAnim.STUMBLE, SAnim.SHOO, SAnim.LIMBO,
            SAnim.SWIM, SAnim.WADE, SAnim.HULA, SAnim.LIMP, SAnim.WINDMILL, SAnim.SKATE,
            SAnim.CHOP, SAnim.SWEEP, SAnim.PITCH, SAnim.PACE, SAnim.FLINCH, SAnim.SITUP,
            SAnim.ROW, SAnim.BOWL, SAnim.HAMMER, SAnim.PANT, SAnim.HOOK, SAnim.CARRY,
            SAnim.GOLF, SAnim.SERVE, SAnim.DIVE, SAnim.SHOVEL, SAnim.BALANCE, SAnim.YAWN,
            SAnim.SAW, SAnim.CHURN, SAnim.SNOWBALL, SAnim.TIGHTROPE, SAnim.FAN, SAnim.DRIBBLE,
            SAnim.JUGGLE, SAnim.GALLOP, SAnim.DRAG, SAnim.TUCK, SAnim.PAINT, SAnim.BRAKE,
            SAnim.SOW, SAnim.CHISEL, SAnim.SCOOP, SAnim.FLAP, SAnim.MOP, SAnim.STIR,
            SAnim.KNEAD, SAnim.SHARPEN, SAnim.SPRAY, SAnim.PLANT, SAnim.VOLLEY, SAnim.CRANK,
            SAnim.SHIELD, SAnim.HOE, SAnim.SWAT, SAnim.TAPDANCE, SAnim.BUNT, SAnim.TIE,
            SAnim.RAKE, SAnim.CAST, SAnim.WRING, SAnim.POUR, SAnim.BRUSH, SAnim.WHIP,
            SAnim.WEAVE, SAnim.LADDER, SAnim.STAKE, SAnim.POLISH, SAnim.HURDLE, SAnim.DIAL,
            SAnim.KNIT, SAnim.ARCHER, SAnim.BELLRING, SAnim.SIEVE, SAnim.SHELFWIPE, SAnim.GLIDE,
            SAnim.PLUCK, SAnim.CARVE, SAnim.STOKE, SAnim.SKETCH, SAnim.SCOUT, SAnim.CONDUCT,
            SAnim.JAVELIN, SAnim.HARP, SAnim.MILK, SAnim.SKI, SAnim.TRUMPET, SAnim.SHEAR)
        for (a in moves) {
            for (i in 0..40) {
                StickAnims.apply(a, i * 0.05f, p)
                StickSolve.solve(p, xy)
                for (v in xy) assertTrue("$a: قيمة غير منتهية", v.isFinite())
                for (j in 0 until StickSolve.N) {
                    assertTrue("$a: مفصل $j خرج أفقياً x=${xy[2 * j]}", abs(xy[2 * j]) < 900f)
                }
            }
        }
        StickAnims.apply(SAnim.TWIRL, 0.75f, p)
        assertTrue("الدُوار لا يقف على ساق واحدة: lift=${p.lift}", p.lift > 1f)
        StickAnims.apply(SAnim.ROLL, 5f, p)
        assertTrue("الشقلبة الأمامية لم تكمل 360: rot=${p.rot}", abs(p.rot - 360f) < 0.01f)
        StickAnims.apply(SAnim.BACKFLIP, 5f, p)
        assertTrue("الشقلبة الخلفية لم تكمل 360: rot=${p.rot}", abs(p.rot + 360f) < 0.01f)
    }

    @Test
    fun everyPoseKeepsTheKneeWithinTheRule() {
        val p = SPose()
        SAnim.entries.forEach { a ->
            for (i in 0..40) {
                StickAnims.apply(a, i * 0.05f, p)
                assertTrue("$a: ثني الركبة القريبة ${p.nKb} يتجاوز 82°", p.nKb <= 82.01f)
                assertTrue("$a: ثني الركبة البعيدة ${p.fKb} يتجاوز 82°", p.fKb <= 82.01f)
            }
        }
    }

    @Test
    fun noTwoActorsStandOnTheSameSpotAtSceneEnd() {
        // بذور متعددة: تبديل الأدوار لا يجوز أن يُنتج تزاحماً، والبذرة تمنع تقلب النتيجة بين التشغيلات
        val dt = 1f / 60f
        for (seed in 1..4) {
            val d = StickDirector(density = 2f, screenW = 1080, rnd = Random(seed))
            d.auto = false
            for (k in 0 until d.sceneCount) {
                d.playScene(k)
                var t = 0f
                while (d.actors.any { it.busy } && t < 90f) { d.update(dt); t += dt }
                val xs = d.actors.map { it.x }.sorted()
                for (i in 1 until xs.size) {
                    assertTrue("المشهد $k (بذرة $seed): شخصيتان على نفس النقطة x=${xs[i]}", xs[i] - xs[i - 1] > 2f)
                }
            }
        }
    }

    @Test
    fun everySceneStartsWithRoomBetweenActors() {
        // المشهد يبدأ من حيث انتهى سابقه: يجب ألا يبدأ أبداً وشخصيتان ملتصقتان
        val dt = 1f / 60f
        for (seed in 1..2) {
            val d = StickDirector(density = 2f, screenW = 1080, rnd = Random(seed))
            d.auto = false
            for (k in 0 until d.sceneCount) {
                d.playScene(k)
                val xs = d.actors.map { it.x }.sorted()
                for (i in 1 until xs.size) {
                    assertTrue(
                        "المشهد $k (بذرة $seed) يبدأ وشخصيتان متلاصقتان: فرق ${xs[i] - xs[i - 1]}",
                        xs[i] - xs[i - 1] > 30f
                    )
                }
                var t = 0f
                while (d.actors.any { it.busy } && t < 90f) { d.update(dt); t += dt }
            }
        }
    }

    @Test
    fun libraryHas150SolvableDistinctMoves() {
        val p = SPose()
        val xy = FloatArray(2 * StickSolve.N)
        val seen = HashSet<String>()
        for (i in 0 until StickMoves.COUNT) {
            val anim = SAnim.values()[SAnim.M001.ordinal + i]
            for (t in floatArrayOf(0.25f, 0.55f, 0.9f)) {
                StickAnims.apply(anim, t, p)
                StickSolve.solve(p, xy)
                for (v in xy) assertTrue("${StickMoves.name(i)}: قيمة غير منتهية", v.isFinite())
            }
            StickAnims.apply(anim, 0.55f, p)
            seen.add(listOf(p.nSa, p.nEb, p.nHa, p.nKb, p.rot).joinToString(",") { it.toString() })
        }
        assertEquals("مكتبة الحركات فيها حركة مكررة", 150, seen.size)
    }
}
