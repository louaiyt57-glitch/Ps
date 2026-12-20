package com.pixelpet.app

import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.math.exp
import android.graphics.Color
import kotlin.math.min
import kotlin.random.Random

/** خطوة في سيناريو شخصية واحدة. */
class Step(
    val kind: Kind,
    val x: Float = 0f,
    val anim: SAnim = SAnim.IDLE,
    val dur: Float = 0f,
    val emote: SEmote = SEmote.NONE,
    val prop: SProp = SProp.NONE,
    val block: Int = 0,
    val name: String = "",
    val n: Int = 0,
    val run: Boolean = false,
    val mx: Float = Float.NaN,
    val call: (() -> Unit)? = null
) {
    enum class Kind { GO, PLAY, FACETO, SYNC, WAIT, CALL, UNTIL }
}

class StickActor(val id: Int, val color: SColor) {
    /** طباع الشخصية الثابت: يختار إيماءاته وأدواره في المشاهد. */
    val persona = SPersona.fromId(id)
    var x = 0f                  // مركز الأرض أفقياً (بكسل)
    var facing = 1
    var anim = SAnim.IDLE
    var animT = 0f
    var prop = SProp.NONE
    var block = 0
    var emote = SEmote.NONE
    var emoteT = 0f
    private var emoteDur = 0f
    var dragging = false
    var weapon = SProp.NONE
    private var dashFrom = 0f
    private var dashTo = Float.NaN
    val pose = SPose()               // الوضعية المعروضة (ممزوجة بسلاسة)
    private val target = SPose()
    var phase = Random.nextFloat() * 5f
    var facingVis = 1f               // اتجاه مرئي يلتف تدريجياً
    private var vel = 0f

    private val queue = ArrayDeque<Step>()
    private var cur: Step? = null
    private var timer = 0f
    private var arrived = false

    val busy get() = cur != null || queue.isNotEmpty()

    fun clear() { queue.clear(); cur = null; weapon = SProp.NONE; dashTo = Float.NaN; prop = SProp.NONE; block = 0; emote = SEmote.NONE }
    fun add(s: Step) { queue.add(s) }

    fun switchTo(a: SAnim) {
        if (a != anim) {
            anim = a; animT = 0f
            // دوران كامل (شقلبة) عاد إلى زاويه الأصلي: صفّره كي لا يلفّ الجسم عكسياً عند الحركة التالية
            val turns = kotlin.math.round(ch[10] / 360f)
            if (turns != 0f && abs(ch[10] - 360f * turns) < 3f) { ch[10] = 0f; chV[10] = 0f }
        }
    }
    /** الرموز فوق الرأس ملغاة: المعنى يُفهم من حركة الجسم فقط. */
    fun showEmote(e: SEmote, dur: Float) { }

    // ───── تنعيم المفاصل: زنبرك مخمَّد حرجياً بسرعة متصلة (بدون قفزات ولا توقفات حادة) ─────
    private val ch = FloatArray(13)
    private val chV = FloatArray(13)
    private val tg = FloatArray(13)
    private var facingV = 0f

    private fun damp(i: Int, goal: Float, smooth: Float, dt: Float) {
        val om = 2f / smooth
        val x = om * dt
        val e = 1f / (1f + x + 0.48f * x * x + 0.235f * x * x * x)
        val change = ch[i] - goal
        val temp = (chV[i] + om * change) * dt
        chV[i] = (chV[i] - om * temp) * e
        ch[i] = goal + (change + temp) * e
    }

    private fun smoothPose(dt: Float) {
        // الإزاحة العشوائية للحركات الدائمة فقط (وقوف/سير/عدو): الحركات ذات المدة
        // تدخل وتخرج في نافذة زمنية ثابتة، فإزاحتها تُنهيها قبل أن ينتهي دورها ويقف الجسد بلا حركة
        val phased = anim == SAnim.IDLE || anim == SAnim.WALK || anim == SAnim.RUN
        StickAnims.apply(anim, animT + (if (phased) phase else 0f), target)
        val sn = anim.snappy
        val st = if (sn) 0.028f else 0.07f
        val t = target
        tg[0] = t.lean; tg[1] = t.head; tg[2] = t.nSa; tg[3] = t.nEb; tg[4] = t.fSa; tg[5] = t.fEb
        tg[6] = t.nHa; tg[7] = t.nKb; tg[8] = t.fHa; tg[9] = t.fKb; tg[10] = t.rot; tg[11] = t.lift; tg[12] = t.dx
        // خطوات فرعية: الحركة تبقى ناعمة حتى لو انخفض معدل الفريمات
        val n = kotlin.math.ceil(dt / 0.011f).toInt().coerceIn(1, 10)
        val h = dt / n
        for (k in 0 until n) {
            for (i in 0..9) damp(i, tg[i], st, h)
            damp(10, tg[10], if (sn) 0.05f else 0.09f, h)
            damp(11, tg[11], 0.045f, h)
            damp(12, tg[12], 0.07f, h)
            val om = 2f / 0.09f; val x = om * h
            val e = 1f / (1f + x + 0.48f * x * x + 0.235f * x * x * x)
            val change = facingVis - facing
            val temp = (facingV + om * change) * h
            facingV = (facingV - om * temp) * e
            facingVis = facing + (change + temp) * e
        }
        val p = pose
        p.lean = ch[0]; p.head = ch[1]; p.nSa = ch[2]; p.nEb = ch[3]; p.fSa = ch[4]; p.fEb = ch[5]
        p.nHa = ch[6]; p.nKb = ch[7]; p.fHa = ch[8]; p.fKb = ch[9]; p.rot = ch[10]; p.lift = ch[11]; p.dx = ch[12]
        p.front = target.front; p.thumb = target.thumb
    }

    fun update(dt: Float, d: StickDirector) {
        step(dt, d)
        smoothPose(dt)
    }

    private fun step(dt: Float, d: StickDirector) {
        animT += dt
        if (emote != SEmote.NONE) { emoteT += dt; if (emoteT > emoteDur) emote = SEmote.NONE }
        if (dragging) { switchTo(SAnim.CARRIED); vel = 0f; return }
        if (cur == null) {
            cur = queue.poll()
            cur?.let { begin(it, d) }
        }
        val s = cur ?: run {
            // لا شيء مجدول: وقفة هادئة
            switchTo(SAnim.IDLE); prop = weapon; vel *= 0.8f; return
        }
        when (s.kind) {
            Step.Kind.GO -> {
                val dx = s.x - x
                val sp = (if (s.run) 150f else 64f) * d.density
                val sgn = if (dx > 0) 1 else -1
                if (abs(dx) > 3f) facing = sgn
                // تسارع عند البدء وتباطؤ قبل الوصول
                val want = sgn * min(sp, maxOf(abs(dx) * 5f, 14f * d.density))
                vel += (want - vel) * (1f - exp(-dt * 7f))
                switchTo(if (s.run) SAnim.RUN else SAnim.WALK)
                animT -= dt * (1f - (abs(vel) / sp).coerceIn(0.25f, 1.2f))   // سرعة الخطوات تتبع السرعة
                if (abs(dx) <= 1.5f + abs(vel) * dt * 0.5f && abs(dx) < 6f) { x = s.x; vel = 0f; finish() }
                else x += vel * dt
            }
            Step.Kind.PLAY, Step.Kind.WAIT -> {
                vel *= exp(-dt * 10f)
                timer += dt
                if (!dashTo.isNaN()) {
                    val u = (timer / s.dur).coerceIn(0f, 1f)
                    val e = 1f - (1f - u) * (1f - u) * (1f - u)
                    x = dashFrom + (dashTo - dashFrom) * e
                }
                if (timer >= s.dur) { if (!dashTo.isNaN()) x = dashTo; dashTo = Float.NaN; finish() }
            }
            Step.Kind.CALL -> finish()
            Step.Kind.UNTIL -> { vel *= exp(-dt * 10f); if (d.arrivedCount(s.name) >= s.n) finish() }
            Step.Kind.FACETO -> { if (abs(s.x - x) > 2f) facing = if (s.x > x) 1 else -1; finish() }
            Step.Kind.SYNC -> {
                if (!arrived) { arrived = true; d.arrive(s.name) }
                switchTo(SAnim.IDLE)
                if (d.arrivedCount(s.name) >= s.n) finish()
            }
        }
    }

    private fun begin(s: Step, d: StickDirector) {
        timer = 0f; arrived = false
        when (s.kind) {
            Step.Kind.PLAY -> {
                switchTo(s.anim); animT = 0f
                prop = if (s.prop != SProp.NONE) s.prop else weapon; block = s.block
                if (!s.mx.isNaN()) { dashFrom = x; dashTo = s.mx } else dashTo = Float.NaN
                if (s.emote != SEmote.NONE) showEmote(s.emote, minOf(s.dur, 2.6f))
            }
            Step.Kind.WAIT -> { switchTo(SAnim.IDLE); prop = weapon; block = 0 }
            Step.Kind.UNTIL -> {
                switchTo(s.anim); prop = weapon
                if (s.emote != SEmote.NONE) showEmote(s.emote, 2.6f)
            }
            Step.Kind.CALL -> s.call?.invoke()
            else -> prop = weapon
        }
    }

    private fun finish() { cur = null }
}

/**
 * المخرج: يوزّع سيناريوهات اجتماعية على الشخصيات الخمس (بدون كلام) ويتعامل مع لمس المستخدم.
 */
class StickDirector(val density: Float, var screenW: Int, private val rnd: Random = Random) {
    val actors = List(5) { StickActor(it, SColor.values()[it]) }
    private val sync = HashMap<String, Int>()
    private var gap = 1.5f
    private var lastScene = -1
    var auto = true

    private val sp get() = 46f * density           // التباعد المريح بين الشخصيات
    private val SCENE_COUNT = 97                   // 0..96: كل المشاهد بما فيها القتال
    private val SCENE_SOFT = 81                    // بلا القتال: 12..14 تُستثنى داخل startScene
    /** عدد المشاهد، يقرأه الاختبار كي لا يفوته مشهد جديد. */
    val sceneCount get() = SCENE_COUNT
    private val cx get() = screenW / 2f
    private fun lo() = screenW * 0.1f
    private fun hi() = screenW * 0.9f
    private fun clampX(v: Float) = v.coerceIn(lo(), hi())

    init { layoutInitial() }

    fun layoutInitial() {
        val span = hi() - lo()
        actors.forEachIndexed { i, a -> a.x = lo() + span * (i + 0.5f) / 5f; a.facing = if (i % 2 == 0) 1 else -1 }
    }

    /** تغيّر مقاس الشاشة (دوران): ألغِ المشهد الجاري وأعد التوزيع قبل أن يقود عرضاً قديماً. */
    fun relayout() {
        reset()
        gap = 1.2f
        layoutInitial()
    }

    fun arrive(name: String) { sync[name] = (sync[name] ?: 0) + 1 }
    fun arrivedCount(name: String) = sync[name] ?: 0

    // ───── مؤثرات القتال ─────
    val fx = StickFx(density)
    var fights = true
    var shake = 0f
    private var hitStopT = 0f
    private var slowT = 0f
    private var slowK = 1f
    fun hit(shakePx: Float, stop: Float) { shake = maxOf(shake, shakePx * density); hitStopT = maxOf(hitStopT, stop) }
    fun slowmo(sec: Float, k: Float) { slowT = sec; slowK = k }

    fun update(dt: Float) {
        fx.update(dt)
        shake *= exp(-dt * 9f)
        if (hitStopT > 0f) { hitStopT -= dt; return }
        var sdt = dt
        if (slowT > 0f) { slowT -= dt; sdt = dt * slowK }
        for (a in actors) a.update(sdt, this)
        if (actors.none { it.busy || it.dragging }) {
            gap -= dt
            if (gap <= 0f && auto) startScene()
        }
    }

    // ───── أدوات بناء الخطوات ─────
    private fun StickActor.go(x: Float, run: Boolean = false) = add(Step(Step.Kind.GO, x = clampX(x), run = run))
    private fun StickActor.play(a: SAnim, dur: Float, e: SEmote = SEmote.NONE, p: SProp = SProp.NONE, b: Int = 0) =
        add(Step(Step.Kind.PLAY, anim = a, dur = dur, emote = e, prop = p, block = b))
    private fun StickActor.wait(d: Float) = add(Step(Step.Kind.WAIT, dur = d))
    private fun StickActor.face(x: Float) = add(Step(Step.Kind.FACETO, x = x))
    private fun StickActor.sync(name: String, n: Int) = add(Step(Step.Kind.SYNC, name = name, n = n))

    private fun reset() { for (a in actors) a.clear(); sync.clear() }

    /** يختار مشهداً جديداً مختلفاً عن السابق. */
    fun startScene() {
        reset()
        gap = rnd.nextFloat() * 2f + 1.5f
        var k: Int
        do { k = rnd.nextInt(if (fights) SCENE_COUNT else SCENE_SOFT) }
        while (k == lastScene || (!fights && k in 12..14))
        lastScene = k
        playScene(k)
    }

    /** يفرض تباعداً أدنى قبل كل مشهد: مشهدٌ يبدأ وشخصيتان على موضع واحد يبدو مكسوراً. */
    private fun separate() {
        val need = sp * 0.8f
        val order = actors.sortedBy { it.x }
        var last = lo() - need
        for (a in order) {
            if (a.x - last < need) a.x = (last + need).coerceAtMost(hi())
            last = a.x
        }
        // بعد الدفع قد يلتصق أحدهم بالحافة، فنعيد الرصف من اليمين إلى اليسار بلا تجاوزها
        var next = hi() + need
        for (a in order.asReversed()) {
            if (next - a.x < need) a.x = (next - need).coerceAtLeast(lo())
            next = a.x
        }
    }

    fun playScene(k: Int) {
        // مجموعات المزامنة خاصة بالمشهد: بقايا مشهد سابق كانت تُنهي بوابات SYNC فوراً
        sync.clear()
        separate()
        val sh = actors.shuffled(rnd)
        when (k) {
            0 -> sceneGreet(sh)
            1 -> sceneHighFives(sh)
            2 -> sceneHug(sh)
            3 -> sceneDance(sh)
            4 -> sceneChase(sh)
            5 -> sceneMine(sh)
            6 -> sceneStrength(sh)
            7 -> sceneSleep(sh)
            8 -> sceneScare(sh)
            9 -> sceneBow(sh)
            10 -> sceneIdea(sh)
            11 -> sceneConga(sh)
            12, 13 -> sceneDuel(sh)
            14 -> sceneBossRush(sh)
            15 -> sceneTraining(sh)
            16 -> sceneFlipShow(sh)
            17 -> sceneCalm(sh)
            18 -> sceneTug(sh)
            19 -> sceneLeapfrog(sh)
            20 -> sceneRescue(sh)
            21 -> sceneStrut(sh)
            22 -> sceneDiamond(sh)
            23 -> sceneParade(sh)
            24 -> sceneRollOff(sh)
            25 -> sceneLibrary(sh)
            26 -> sceneCharge(sh)
            27 -> sceneWave(sh)
            28 -> sceneRelay(sh)
            29 -> sceneJuggle(sh)
            30 -> sceneStorm(sh)
            31 -> sceneCircus(sh)
            32 -> sceneCold(sh)
            33 -> sceneSkills(sh)
            34 -> sceneClimb(sh)
            35 -> sceneYoga(sh)
            36 -> sceneSneeze(sh)
            37 -> sceneLimbo(sh)
            38 -> sceneHop(sh)
            39 -> sceneBees(sh)
            40 -> sceneSwim(sh)
            41 -> sceneSkate(sh)
            42 -> sceneChop(sh)
            43 -> sceneSweep(sh)
            44 -> scenePitch(sh)
            45 -> sceneLimp(sh)
            46 -> sceneRow(sh)
            47 -> sceneForge(sh)
            48 -> sceneBowl(sh)
            49 -> sceneGolf(sh)
            50 -> sceneServe(sh)
            51 -> sceneDive(sh)
            52 -> sceneSawmill(sh)
            53 -> sceneSnowball(sh)
            54 -> scenePlayground(sh)
            55 -> sceneCaravan(sh)
            56 -> sceneMural(sh)
            57 -> sceneStunts(sh)
            58 -> sceneQuarry(sh)
            59 -> sceneField(sh)
            60 -> sceneKitchen(sh)
            61 -> sceneBakery(sh)
            62 -> sceneWorkshop(sh)
            63 -> sceneGarden(sh)
            64 -> sceneCourt(sh)
            65 -> sceneBaseball(sh)
            66 -> sceneFarm(sh)
            67 -> sceneCobbler(sh)
            68 -> sceneTap(sh)
            69 -> sceneLaundry(sh)
            70 -> scenePond(sh)
            71 -> sceneTea(sh)
            72 -> sceneSalon(sh)
            73 -> sceneWeave(sh)
            74 -> sceneOrchard(sh)
            75 -> sceneFence(sh)
            76 -> sceneShoeShine(sh)
            77 -> sceneKnitters(sh)
            78 -> sceneArchery(sh)
            79 -> sceneBelfry(sh)
            80 -> sceneWindHill(sh)
            81 -> sceneBerryPick(sh)
            82 -> sceneCarvers(sh)
            83 -> sceneCampfire(sh)
            84 -> sceneScoutHill(sh)
            85 -> sceneBikeShop(sh)
            86 -> scenePottery(sh)
            87 -> sceneBoxes(sh)
            88 -> sceneKitePark(sh)
            89 -> sceneConcert(sh)
            90 -> sceneFencingHall(sh)
            91 -> sceneWeldingShop(sh)
            92 -> scenePaddleFestival(sh)
            93 -> sceneJavelinField(sh)
            94 -> sceneHarpSalon(sh)
            95 -> sceneDairyFarm(sh)
            96 -> sceneSkiSlope(sh)
            else -> sceneBowl(sh)
        }
    }

    private fun gatherSpots(n: Int): List<Float> = List(n) { cx + (it - (n - 1) / 2f) * sp }

    /** مواضع الجمهور: يمين ويسار المركز بمسافات متزايدة، فلا يقف اثنان على نقطة واحدة. */
    private fun crowdSpots(n: Int): List<Float> = List(n) { i ->
        val step = i / 2 + 1
        val side = if (i % 2 == 0) 1f else -1f
        clampX(cx + side * (86f + 40f * step) * density)
    }

    private fun gatherAll(sh: List<StickActor>, name: String) {
        val spots = gatherSpots(sh.size)
        sh.forEachIndexed { i, a -> a.go(spots[i]); a.face(cx); a.sync(name, sh.size) }
    }

    // ───── مشاهد القتال ─────
    private fun StickActor.call(f: () -> Unit) = add(Step(Step.Kind.CALL, call = f))
    private fun StickActor.until(name: String, n: Int, a: SAnim, e: SEmote = SEmote.NONE) =
        add(Step(Step.Kind.UNTIL, anim = a, emote = e, name = name, n = n))
    private fun StickActor.dash(a: SAnim, dur: Float, mx: Float, e: SEmote = SEmote.NONE) =
        add(Step(Step.Kind.PLAY, anim = a, dur = dur, mx = clampX(mx), emote = e))

    private val cyan = Color.parseColor("#4DD0E1")
    private val gold = Color.parseColor("#FFC107")
    private val orange = Color.parseColor("#FF6D00")
    private fun chest() = 32f * density

    /** تبادل ضربة واحدة بين مهاجم ومدافع (الاتجاه dir: +1 المهاجم يواجه اليمين). */
    private fun exchange(att: StickActor, de: StickActor, ax: Float, dx: Float, dir: Float, kind: Int, n: Int) {
        val co = 27f * density
        val hx = dx - dir * 8f * density
        val tag = "r$n"
        att.sync(tag, 2); de.sync(tag, 2)
        att.face(dx); de.face(ax)
        when (kind) {
            0 -> { // ضربة سيف
                att.play(SAnim.WINDUP, 0.32f)
                att.dash(SAnim.LUNGE, 0.16f, dx - dir * co)
                att.call { fx.speedLines(att.x, chest(), dir); fx.slash(att.x + dir * 8f * density, chest(), dir, 36f * density, 75f, -45f, cyan); fx.impact(hx, chest(), dir, 1f, cyan); hit(3f, 0.06f) }
                att.play(SAnim.SLASH, 0.42f)
                att.dash(SAnim.SHUFFLE, 0.5f, ax)
                de.play(SAnim.FSTANCE, 0.48f)
                de.dash(SAnim.HIT, 0.55f, dx + dir * 34f * density, SEmote.SWEAT)
                de.dash(SAnim.SHUFFLE, 0.5f, dx)
            }
            1 -> { // صدّ بالسيف
                att.play(SAnim.WINDUP, 0.32f)
                att.dash(SAnim.LUNGE, 0.16f, dx - dir * co)
                att.call { fx.slash(att.x + dir * 8f * density, chest(), dir, 36f * density, 75f, -45f, Color.WHITE); fx.impact(hx, chest(), dir, 1.4f, gold); fx.groundWave(hx, 40f * density, gold); hit(2f, 0.09f) }
                att.dash(SAnim.HIT, 0.4f, dx - dir * (co + 20f * density), SEmote.EXCL)
                att.dash(SAnim.SHUFFLE, 0.5f, ax)
                de.play(SAnim.FSTANCE, 0.48f)
                de.dash(SAnim.BLOCK, 0.5f, dx + dir * 12f * density, SEmote.NONE)
                de.dash(SAnim.SHUFFLE, 0.5f, dx)
            }
            2 -> { // ركلة
                att.dash(SAnim.LUNGE, 0.2f, dx - dir * (co + 10f * density))
                att.call { fx.speedLines(att.x, chest(), dir); fx.impact(hx - dir * 4f * density, 22f * density, dir, 1.15f, orange); hit(4f, 0.07f) }
                att.play(SAnim.KICK, 0.45f)
                att.dash(SAnim.SHUFFLE, 0.5f, ax)
                de.play(SAnim.FSTANCE, 0.2f)
                de.dash(SAnim.HIT, 0.6f, dx + dir * 40f * density, SEmote.ANGER)
                de.dash(SAnim.SHUFFLE, 0.5f, dx)
            }
            2 + 1 -> { // كومبو ثلاثي
                att.play(SAnim.WINDUP, 0.25f)
                att.dash(SAnim.LUNGE, 0.14f, dx - dir * co)
                att.call { fx.slash(att.x + dir * 8f * density, chest(), dir, 36f * density, 75f, -45f, cyan); fx.impact(hx, chest(), dir, 1f, cyan); hit(2f, 0.05f) }
                att.play(SAnim.SLASH, 0.26f)
                att.call { fx.slash(att.x + dir * 8f * density, chest(), dir, 38f * density, -40f, 80f, Color.WHITE); fx.impact(hx, chest(), dir, 1.1f, cyan); hit(3f, 0.05f) }
                att.play(SAnim.WINDUP, 0.2f)
                att.play(SAnim.SLASH, 0.3f)
                att.call { fx.slash(att.x + dir * 8f * density, chest(), dir, 42f * density, 95f, -60f, gold); fx.impact(hx, chest(), dir, 1.7f, gold); hit(6f, 0.1f); slowmo(0.5f, 0.35f) }
                att.play(SAnim.SLASH, 0.3f)
                att.dash(SAnim.SHUFFLE, 0.55f, ax)
                de.play(SAnim.FSTANCE, 0.39f)
                de.dash(SAnim.HIT, 0.3f, dx + dir * 8f * density)
                de.dash(SAnim.HIT, 0.4f, dx + dir * 16f * density, SEmote.EXCL)
                de.dash(SAnim.HIT, 0.7f, dx + dir * 44f * density, SEmote.SWEAT)
                de.dash(SAnim.SHUFFLE, 0.5f, dx)
            }
            else -> { // قفزة وضربة أرضية
                att.dash(SAnim.SLAM, 0.62f, dx - dir * co)
                att.call { fx.groundWave(att.x + dir * 14f * density, 70f * density, orange); fx.impact(hx, chest(), dir, 1.5f, orange); fx.crack(att.x, 55f * density); hit(7f, 0.1f) }
                att.play(SAnim.SLASH, 0.4f)
                att.dash(SAnim.SHUFFLE, 0.55f, ax)
                de.play(SAnim.FSTANCE, 0.62f)
                de.dash(SAnim.HIT, 0.65f, dx + dir * 36f * density, SEmote.EXCL)
                de.dash(SAnim.SHUFFLE, 0.5f, dx)
            }
        }
    }

    private fun sceneDuel(sh: List<StickActor>) {
        val half = minOf(62f * density, (hi() - lo()) * 0.2f)
        val a = sh[0]; val b = sh[1]
        val spec = sh.drop(2)
        val lx = cx - half; val rx = cx + half
        a.weapon = SProp.SWORD; b.weapon = SProp.SWORD
        // وضعية البداية والتحدّي
        a.go(lx); b.go(rx); a.face(rx); b.face(lx)
        a.sync("st", 5); b.sync("st", 5)
        a.play(SAnim.FSTANCE, 1.0f, SEmote.ANGER); b.play(SAnim.FSTANCE, 1.0f, SEmote.ANGER)
        val sx = listOf(lo() + 16f * density, hi() - 16f * density, lo() + 58f * density)
        spec.forEachIndexed { i, o ->
            o.go(sx[i]); o.face(cx); o.sync("st", 5)
            o.play(SAnim.POINT, 1.0f)
        }
        // جولات متبادلة
        val rounds = rnd.nextInt(3, 5)
        for (n in 0 until rounds) {
            val aAtt = n % 2 == 0
            val att = if (aAtt) a else b; val de = if (aAtt) b else a
            val ax = if (aAtt) lx else rx; val dx = if (aAtt) rx else lx
            exchange(att, de, ax, dx, if (aAtt) 1f else -1f, rnd.nextInt(5), n)
        }
        // اللحظة الحاسمة
        val winnerIsA = rnd.nextBoolean()
        val w = if (winnerIsA) a else b; val l = if (winnerIsA) b else a
        val wx = if (winnerIsA) lx else rx; val lx0 = if (winnerIsA) rx else lx
        val dir = if (winnerIsA) 1f else -1f
        val fin = rnd.nextInt(3)
        spec.forEach { o -> o.until("fin", 1, SAnim.CHEER, SEmote.STAR) }
        w.sync("pre", 2); l.sync("pre", 2)
        w.face(lx0); l.face(wx)
        w.call { arrive("fin") }
        val landX = clampX(lx0 + dir * 120f * density)
        when (fin) {
            0 -> { // شعاع طاقة
                w.call { fx.aura(wx, cyan, 1.7f); fx.screenFlash(0.2f, 0.4f, cyan) }
                w.play(SAnim.CHARGE, 1.7f, SEmote.ANGER)
                w.call {
                    fx.beam(w.x + dir * 12f * density, chest(), dir, 700f * density, cyan, 1.3f)
                    fx.explosion(l.x, chest(), 1.5f, cyan); hit(14f, 0.14f); slowmo(0.9f, 0.3f); arrive("bm")
                }
                w.play(SAnim.BEAM, 1.3f)
                l.play(SAnim.SCARED, 1.75f, SEmote.EXCL)
                l.dash(SAnim.FLYBACK, 0.95f, landX)
            }
            1 -> { // ضربة أرضية ضخمة
                w.call { fx.aura(wx, gold, 1.0f); fx.screenFlash(0.15f, 0.3f, gold) }
                w.play(SAnim.CHARGE, 1.0f, SEmote.ANGER)
                w.dash(SAnim.SLAM, 0.62f, lx0 - dir * 30f * density)
                w.call {
                    fx.explosion(l.x, chest(), 1.3f, orange); fx.groundWave(w.x, 160f * density, orange)
                    fx.crack(w.x, 120f * density); fx.slash(w.x + dir * 8f * density, chest(), dir, 50f * density, 100f, -60f, Color.WHITE)
                    hit(16f, 0.15f); slowmo(0.9f, 0.3f); arrive("bm")
                }
                w.play(SAnim.SLASH, 0.5f)
                l.play(SAnim.SCARED, 1.62f, SEmote.EXCL)
                l.dash(SAnim.FLYBACK, 0.95f, landX)
            }
            else -> { // مئة ضربة بالسرعة
                w.call { fx.aura(wx, Color.WHITE, 0.6f) }
                w.play(SAnim.CHARGE, 0.6f, SEmote.ANGER)
                for (k in 0 until 5) {
                    val side = if (k % 2 == 0) -1f else 1f
                    w.add(Step(Step.Kind.FACETO, x = lx0))
                    w.dash(SAnim.LUNGE, 0.1f, lx0 + side * 30f * density)
                    w.add(Step(Step.Kind.FACETO, x = lx0))
                    w.call {
                        val face = if (lx0 > w.x) 1f else -1f
                        fx.slash(w.x + face * 6f * density, chest(), face, 34f * density, 70f - 30f * (k % 3), -40f + 25f * (k % 2), if (k % 2 == 0) cyan else Color.WHITE)
                        fx.impact(lx0, chest(), face, 0.9f, cyan); hit(2f, 0.04f)
                    }
                    w.play(SAnim.SLASH, 0.2f)
                }
                w.call {
                    fx.slash(l.x, chest(), 1f, 50f * density, 120f, -120f, Color.WHITE)
                    fx.slash(l.x, chest(), -1f, 50f * density, 120f, -120f, gold)
                    fx.explosion(l.x, chest(), 1.4f, gold); hit(14f, 0.14f); slowmo(0.9f, 0.3f); arrive("bm")
                }
                w.play(SAnim.SLASH, 0.5f)
                l.play(SAnim.BLOCK, 2.3f, SEmote.EXCL)
                l.dash(SAnim.FLYBACK, 0.95f, landX)
            }
        }
        w.play(SAnim.VICTORY, 2.0f, SEmote.STAR)
        l.play(SAnim.KOED, 2.0f, SEmote.SPARK)
        l.play(SAnim.GETUP, 0.8f)
        l.face(w.x)
        w.go(landX - dir * 28f * density)
        w.sync("up", 2); l.sync("up", 2)
        w.face(landX); l.face(wx)
        w.play(SAnim.HIGHFIVE, 1.3f, SEmote.HEART); l.play(SAnim.HIGHFIVE, 1.3f, SEmote.HEART)
        spec.forEach { o ->
            o.play(SAnim.SCARED, 2.0f, SEmote.EXCL)
            o.until("up", 2, SAnim.CLAP, SEmote.NONE)
            o.play(SAnim.CHEER, 1.6f, SEmote.HEART)
        }
    }

    private fun sceneBossRush(sh: List<StickActor>) {
        val boss = sh[0]
        val atk = sh.drop(1)
        val side = listOf(-1f, -1f, 1f, 1f)
        val dist = listOf(52f, 98f, 52f, 98f)
        boss.weapon = SProp.SWORD
        boss.go(cx); boss.sync("go", 5)
        boss.play(SAnim.FSTANCE, 0.6f, SEmote.ANGER)
        atk.forEachIndexed { i, o ->
            o.weapon = SProp.SWORD
            val spot = clampX(cx + side[i] * dist[i] * density * 1.2f)
            o.go(spot); o.face(cx); o.sync("go", 5)
            o.play(SAnim.FSTANCE, 0.6f, SEmote.EXCL)
        }
        // موجة الهجمات
        atk.forEachIndexed { i, o ->
            val sx = cx + side[i] * dist[i] * density * 1.2f
            val dir = -side[i]
            val bx = cx
            o.wait(0.1f + i * 0.45f)
            o.play(SAnim.WINDUP, 0.3f)
            o.dash(SAnim.LUNGE, 0.16f, bx + side[i] * (28f + (if (i > 1) 0f else 0f)) * density)
            o.call {
                fx.slash(o.x - side[i] * 8f * density, chest(), dir, 34f * density, 75f, -45f, if (i % 2 == 0) cyan else gold)
                fx.impact(bx + side[i] * 6f * density, chest(), dir, 1.2f, gold); hit(3f, 0.07f)
            }
            o.dash(SAnim.HIT, 0.45f, sx, SEmote.EXCL)
            o.dash(SAnim.SHUFFLE, 0.3f, sx)
        }
        for (i in 0 until 4) {
            boss.wait(if (i == 0) 0.7f + 0.2f else 0.33f)
            boss.add(Step(Step.Kind.FACETO, x = cx + side[i] * 50f * density))
            boss.play(SAnim.BLOCK, 0.12f)
        }
        boss.play(SAnim.FSTANCE, 0.1f)
        // الانفجار
        boss.sync("n", 5); atk.forEach { it.sync("n", 5) }
        boss.call { fx.aura(cx, Color.parseColor("#E040FB"), 1.5f); fx.screenFlash(0.2f, 0.5f, Color.parseColor("#E040FB")) }
        boss.play(SAnim.CHARGE, 1.5f, SEmote.ANGER)
        boss.call {
            fx.explosion(boss.x, chest(), 1.6f, Color.parseColor("#E040FB"))
            fx.groundWave(boss.x, 230f * density, Color.parseColor("#E040FB")); fx.groundWave(boss.x, 150f * density, Color.WHITE)
            hit(16f, 0.16f); slowmo(0.9f, 0.3f)
        }
        boss.play(SAnim.SPINATK, 0.8f, SEmote.SPARK)
        boss.play(SAnim.VICTORY, 2.6f, SEmote.STAR)
        atk.forEachIndexed { i, o ->
            val from = clampX(cx + side[i] * dist[i] * density * 1.2f)
            o.play(SAnim.SCARED, 1.5f, SEmote.EXCL)
            o.dash(SAnim.FLYBACK, 0.95f, clampX(from + side[i] * (82f + 30f * (i / 2)) * density))
            o.play(SAnim.KOED, 1.5f, SEmote.SPARK)
            o.play(SAnim.GETUP, 0.8f)
        }
        boss.sync("u", 5); atk.forEach { it.sync("u", 5) }
        (atk + boss).forEach { it.play(SAnim.CHEER, 2.0f, SEmote.HEART) }
    }

    private fun sceneGreet(sh: List<StickActor>) {
        gatherAll(sh, "g")
        sh.forEach { it.play(SAnim.WAVE, 2.2f, SEmote.NONE); it.wait(0.2f) }
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.STAR) }
    }

    private fun sceneHighFives(sh: List<StickActor>) {
        val pairs = listOf(sh[0] to sh[1], sh[2] to sh[3])
        pairs.forEachIndexed { i, (a, b) ->
            val m = clampX(cx + (if (i == 0) -1 else 1) * 90f * density)
            a.go(m - 18f * density); b.go(m + 18f * density)
            a.face(b.x); b.face(a.x)
            a.sync("p$i", 2); b.sync("p$i", 2)
            a.play(SAnim.HIGHFIVE, 1.0f, SEmote.SPARK); b.play(SAnim.HIGHFIVE, 1.0f, SEmote.SPARK)
            a.play(SAnim.JUMP, 0.8f); b.play(SAnim.JUMP, 0.8f)
        }
        val e = sh[4]
        e.go(cx); e.play(SAnim.CLAP, 2.5f, SEmote.STAR)
    }

    private fun sceneHug(sh: List<StickActor>) {
        val a = sh[0]; val b = sh[1]
        val m = clampX(cx)
        a.go(m - 12f * density); b.go(m + 12f * density)
        a.add(Step(Step.Kind.FACETO, x = m + 12f * density)); b.add(Step(Step.Kind.FACETO, x = m - 12f * density))
        a.sync("h", 2); b.sync("h", 2)
        a.play(SAnim.HUG, 2.6f, SEmote.HEART); b.play(SAnim.HUG, 2.6f, SEmote.HEART)
        sh.drop(2).forEachIndexed { i, o ->
            o.go(clampX(m + (if (o.x < m) -1f else 1f) * (70f + 40f * i) * density))
            o.face(m); o.play(SAnim.CLAP, 2.8f, SEmote.HEART)
        }
    }

    private fun sceneDance(sh: List<StickActor>) {
        gatherAll(sh, "d")
        sh.forEachIndexed { i, a -> a.play(SAnim.DANCE, 5f, if (i % 2 == 0) SEmote.NOTE else SEmote.NONE) }
        sh.forEach { it.play(SAnim.CHEER, 1.2f, SEmote.STAR) }
    }

    private fun sceneChase(sh: List<StickActor>) {
        val tagger = sh[0]; val runner = sh[1]
        val far = if (runner.x < cx) hi() else lo()
        tagger.face(runner.x); tagger.play(SAnim.POINT, 0.9f, SEmote.EXCL)
        runner.play(SAnim.SCARED, 0.9f, SEmote.SWEAT)
        runner.go(far, run = true)
        tagger.go(far - (if (far > cx) 1f else -1f) * 46f * density, run = true)
        tagger.play(SAnim.JUMP, 0.8f, SEmote.ANGER)
        runner.play(SAnim.LAUGH, 1.8f)
        for (o in sh.drop(2)) { o.face(runner.x); o.play(SAnim.LAUGH, 3.5f, SEmote.NONE) }
    }

    private fun sceneMine(sh: List<StickActor>) {
        val miner = sh[0]
        val x = clampX(cx - 60f * density)
        miner.go(x); miner.face(x + 100f)
        miner.play(SAnim.MINE, 4f, SEmote.NONE, SProp.PICKAXE, 3)
        miner.play(SAnim.JUMP, 0.8f, SEmote.STAR, SProp.NONE)
        miner.play(SAnim.CHEER, 2.2f, SEmote.STAR, SProp.DIAMOND)
        for (o in sh.drop(1)) {
            o.go(x + (o.id + 1) * 38f * density); o.face(x)
            o.play(SAnim.THINK, 3.5f)
            o.play(SAnim.CHEER, 2.8f, SEmote.STAR)
        }
    }

    private fun sceneStrength(sh: List<StickActor>) {
        val a = sh[0]; val b = sh[1]
        a.go(cx - 40f * density); b.go(cx + 40f * density)
        a.face(b.x); b.face(a.x); a.sync("s", 2); b.sync("s", 2)
        a.play(SAnim.FLEX, 2.4f, SEmote.NONE); b.play(SAnim.FLEX, 2.4f, SEmote.NONE)
        a.play(SAnim.FLEX, 1.4f, SEmote.ANGER); b.play(SAnim.SHRUG, 1.4f, SEmote.QUEST)
        a.play(SAnim.CHEER, 1.6f, SEmote.STAR); b.play(SAnim.TIRED, 1.6f, SEmote.SWEAT)
        sh.drop(2).forEachIndexed { i, o ->
            val side = if (i % 2 == 0) -1f else 1f
            o.go(clampX(cx + side * (86f + 30f * i) * density)); o.face(cx); o.play(SAnim.CLAP, 6f, SEmote.NONE)
        }
    }

    private fun sceneSleep(sh: List<StickActor>) {
        val spots = gatherSpots(5)
        sh.forEachIndexed { i, a -> a.go(spots[i]); a.face(cx) }
        sh.forEach { it.play(SAnim.TIRED, 1.2f, SEmote.NONE) }
        sh.forEachIndexed { i, a ->
            if (i == 0) { a.play(SAnim.LOOKAROUND, 5.5f, SEmote.QUEST) }
            else { a.play(SAnim.SIT, 1.2f); a.play(SAnim.SLEEP, 4.3f, SEmote.ZZZ) }
        }
        sh[0].play(SAnim.SHRUG, 1.2f, SEmote.QUEST)
    }

    private fun sceneScare(sh: List<StickActor>) {
        val seer = sh[0]
        seer.play(SAnim.POINT, 1.0f, SEmote.EXCL)
        for (o in sh.drop(1)) { o.play(SAnim.SCARED, 1.4f, SEmote.EXCL) }
        for (o in sh) {
            val left = o.x < cx
            val edge = if (left) lo() else hi()
            val inward = if (left) 1f else -1f
            o.go(edge + inward * (10f + o.id * 26f) * density, run = true)
        }
        sh.forEach { it.play(SAnim.SCARED, 0.8f, SEmote.SWEAT) }
        sh.forEach { it.play(SAnim.LAUGH, 2.2f) }
    }

    private fun sceneBow(sh: List<StickActor>) {
        val star = sh[0]
        star.go(cx)
        for (o in sh.drop(1)) { o.go(cx + (if (o.id % 2 == 0) -1 else 1) * (60f + 20f * o.id) * density); o.face(cx) }
        star.play(SAnim.BOW, 1.6f, SEmote.NONE)
        star.play(SAnim.WAVE, 1.6f, SEmote.HEART)
        for (o in sh.drop(1)) { o.wait(0.4f); o.play(SAnim.CLAP, 3.2f, SEmote.STAR); o.play(SAnim.CHEER, 1.4f, SEmote.HEART) }
    }

    private fun sceneIdea(sh: List<StickActor>) {
        val th = sh[0]
        th.play(SAnim.THINK, 2.6f, SEmote.QUEST)
        th.play(SAnim.JUMP, 0.8f, SEmote.BULB)
        val tx = clampX(cx)
        th.go(tx)
        th.sync("i", 5)
        th.play(SAnim.POINT, 1.6f, SEmote.EXCL)
        th.play(SAnim.THUMBS, 1.6f, SEmote.CHECK)
        for (o in sh.drop(1)) {
            o.go(tx + (if (o.x < tx) -1 else 1) * (40f + 26f * o.id) * density); o.face(tx)
            o.sync("i", 5)
            o.play(SAnim.NOD, 1.6f, SEmote.QUEST)
            o.play(SAnim.THUMBS, 1.6f, SEmote.CHECK)
        }
    }

    private fun sceneConga(sh: List<StickActor>) {
        val left = sh[0].x > cx
        val xs = if (left) lo() else hi()
        val xe = if (left) hi() else lo()
        val inward = if (xs < cx) 1f else -1f
        sh.forEachIndexed { i, a ->
            a.go(xs + inward * i * 34f * density); a.face(xe)
        }
        sh.forEachIndexed { i, a ->
            a.wait(i * 0.45f)
            a.go(xe - inward * i * 34f * density, run = false)
            a.play(SAnim.DANCE, 1.6f, if (i == 0) SEmote.NOTE else SEmote.NONE)
        }
    }

    // ───── مشاهد سينمائية جديدة: إيقاع محسوب (ترقّب → ضربة → متابعة) بلا رموز ولا كلام ─────

    /** تدريب: المدرب الشجاع يدرّب الخجول على ضربة مركّبة، والباقي يسخّن حسب طباعه. */
    private fun sceneTraining(sh: List<StickActor>) {
        val coach = sh.firstOrNull { it.persona == SPersona.BRAVE } ?: sh[0]
        val pupil = sh.firstOrNull { it !== coach && it.persona == SPersona.SHY } ?: sh.first { it !== coach }
        val others = sh.filter { it !== coach && it !== pupil }
        val cxL = cx - 34f * density; val cxR = cx + 34f * density
        coach.go(cxL); pupil.go(cxR); coach.face(cxR); pupil.face(cxL)
        placeByOrder(others, crowdSpots(others.size), cx)
        coach.sync("tr", 5); pupil.sync("tr", 5); others.forEach { it.sync("tr", 5) }
        // التسخين حسب الطباع
        others.forEach { o ->
            when (o.persona) {
                SPersona.JOVIAL -> o.play(SAnim.HANDSTAND, 2.2f)
                SPersona.COOL -> o.play(SAnim.MEDITATE, 4f)
                else -> o.play(SAnim.SHRUG, 2.4f)
            }
            o.play(SAnim.LOOKAROUND, 1.6f)
        }
        // ترقّب المدرب ثم العرض
        coach.play(SAnim.PROWL, 1.8f)
        coach.play(SAnim.WINDUP, 0.3f)
        coach.play(SAnim.COMBO, 0.5f)
        coach.call { fx.impact(pupil.x, chest() + 8f * density, 0.7f, 0.8f, gold) }
        pupil.play(SAnim.FSTANCE, 2.4f)
        // مزامنة ثنائية: لا يسبق أحدهما الآخر في التمرين
        coach.sync("d1", 2); pupil.sync("d1", 2)
        pupil.play(SAnim.DODGE, 0.28f)
        pupil.play(SAnim.BLOCK, 0.9f)
        coach.play(SAnim.BLOCK, 1f)
        coach.sync("d2", 2); pupil.sync("d2", 2)
        // الدور: الخجول يبادر
        pupil.play(SAnim.PROWL, 1.5f)
        pupil.play(SAnim.COMBO, 0.5f)
        pupil.call { fx.impact(coach.x, chest() + 8f * density, 0.7f, 0.8f, cyan) }
        pupil.sync("r", 2); coach.sync("r", 2)
        coach.play(SAnim.NOD, 1.4f)
        pupil.play(SAnim.VICTORY, 2.2f)
        others.forEach { it.play(SAnim.CHEER, 2f) }
        others.forEach { it.play(SAnim.CLAP, 1.6f) }
    }

    /** عرض بهلواني: المرح يقود عرض شقلبات، والعابس يتشنج ثم يضحك. */
    private fun sceneFlipShow(sh: List<StickActor>) {
        val star = sh.firstOrNull { it.persona == SPersona.JOVIAL } ?: sh[0]
        val grump = sh.firstOrNull { it.persona == SPersona.GRUMPY && it !== star }
        val crowd = sh.filter { it !== star }
        star.go(cx); placeByOrder(crowd, crowdSpots(crowd.size), cx)
        star.sync("fs", 5); crowd.forEach { it.sync("fs", 5) }
        star.play(SAnim.BOW, 1.2f)
        crowd.forEach { it.play(SAnim.CLAP, 1.2f) }
        star.play(SAnim.BACKFLIP, 0.62f)
        star.call { fx.impact(cx, chest() - 20f * density, 0f, 0.9f, gold); hit(2f, 0.05f) }
        crowd.forEach { it.play(SAnim.CHEER, 1.6f) }
        star.play(SAnim.HANDSTAND, 2f)
        star.play(SAnim.SLIDE, 0.5f)
        star.play(SAnim.RISE, 0.9f)
        star.play(SAnim.BOW, 1.2f)
        crowd.forEach { it.play(SAnim.CLAP, 1.8f) }
        grump?.let { g ->
            g.play(SAnim.TENSE, 1.4f)
            g.play(SAnim.LAUGH, 1.8f)
        }
        crowd.forEach { it.play(SAnim.CHEER, 1.6f) }
    }

    /** هدوء جماعي: تأمل يقطعه العابس، جاره يربّت عليه فيعود الهدوء ثم تصفيق هادئ. */
    private fun sceneCalm(sh: List<StickActor>) {
        val spots = gatherSpots(sh.size).sorted()
        val plan = sh.sortedBy { it.x }.zip(spots).toMap()
        plan.forEach { (a, x) -> a.go(x); a.face(cx) }
        val grump = sh.firstOrNull { it.persona == SPersona.GRUMPY } ?: sh.last()
        val gx = plan[grump] ?: cx
        val neighbor = sh.filter { it !== grump }.minByOrNull { abs((plan[it] ?: cx) - gx) } ?: sh.first()
        sh.forEach { it.sync("cm", 5) }
        sh.forEach { if (it !== grump) it.play(SAnim.MEDITATE, 4.5f) }
        grump.play(SAnim.MEDITATE, 1.2f)
        grump.play(SAnim.TENSE, 1.6f)
        grump.sync("p", 2)
        neighbor.go(grump.x + (if (neighbor.x < grump.x) -1 else 1) * 26f * density)
        neighbor.face(grump.x)
        neighbor.play(SAnim.PAT, 1.8f)
        neighbor.sync("p", 2)
        grump.play(SAnim.MEDITATE, 3.5f)
        sh.forEach { it.play(SAnim.CHEER, 1.8f) }
    }

    // ───── مشاهد جماعية جديدة: قواعد جماعية تُقرأ من الجسد وحده ─────

    /** شدّ الحبل: فريقان يتشابكان والثالث حكم، ثم يسقط الخاسر ويفخر الفائز. */
    private fun sceneTug(sh: List<StickActor>) {
        val a1 = sh[0]; val a2 = sh[1]; val b1 = sh[2]; val b2 = sh[3]; val judge = sh[4]
        val g = 56f * density
        a1.go(cx - g - 14f * density); a2.go(cx - g - 44f * density)
        b1.go(cx + g + 14f * density); b2.go(cx + g + 44f * density)
        listOf(a1, a2, b1, b2).forEach { it.face(cx) }
        judge.go(cx); judge.face(cx + 60f * density)
        judge.play(SAnim.STOP, 0.9f)
        judge.sync("tg", 5)
        listOf(a1, a2, b1, b2).forEach {
            it.sync("tg", 5)
            it.play(SAnim.TUG, 5.4f)
        }
        judge.play(SAnim.CLAP, 5.4f)
        b1.call { fx.groundWave(b1.x + 10f * density, 26f * density, orange) }
        b2.call { fx.groundWave(b2.x + 10f * density, 26f * density, orange) }
        b1.play(SAnim.FLYBACK, 0.8f); b2.play(SAnim.FLYBACK, 0.8f)
        b1.play(SAnim.KOED, 2.2f, SEmote.NONE); b2.play(SAnim.KOED, 2.2f, SEmote.NONE)
        a1.play(SAnim.STRUT, 2.6f); a2.play(SAnim.STRUT, 2.6f)
        a1.play(SAnim.CHEER, 1.8f); a2.play(SAnim.CHEER, 1.8f)
        judge.play(SAnim.POINT, 1.4f)
        judge.play(SAnim.CHEER, 1.8f)
    }

    /** قفز فوق الظهور: واحد على أربع والباقي يقفزون فوقه من الجهتين. */
    private fun sceneLeapfrog(sh: List<StickActor>) {
        val base = sh[0]
        val jumpers = sh.drop(1)
        base.go(cx); base.face(cx + 1f)
        base.play(SAnim.CROUCH, 4.6f)
        jumpers.forEachIndexed { i, a ->
            val side = if (i % 2 == 0) -1f else 1f
            a.go(clampX(cx + side * (30f + 18f * (i / 2)) * density))
            a.sync("lf", jumpers.size)
            a.wait(0.55f * i)
            a.face(a.x - side * 60f * density)   // يواجه اتجاه العبور
            a.dash(SAnim.VAULT, 0.62f, clampX(cx - side * (58f + 34f * (i / 2)) * density))
            a.call { fx.groundWave(a.x, 20f * density, cyan) }
            a.play(SAnim.CHEER, 1.5f)
            a.face(cx)
        }
        base.play(SAnim.RISE, 0.9f)
        base.play(SAnim.CLAP, 1.6f)
        base.play(SAnim.CHEER, 1.6f)
    }

    /** نجدة: أحدهم ينهار، اثنان يهرعان ويلتقطانه، ثم يقف الجميع ويحتفلون. */
    private fun sceneRescue(sh: List<StickActor>) {
        val fallen = sh[0]
        val lifters = sh.drop(1).take(2)
        val crowd = sh.drop(3)
        fallen.go(cx)
        lifters[0].go(cx - 28f * density); lifters[1].go(cx + 28f * density)
        lifters.forEach { it.face(cx) }
        // الجمهور يتوزّع على الحافتين بتباعد: كانوا يقفون كلهم على نقطة واحدة
        var li = 0; var ri = 0
        crowd.forEach {
            if (it.x < cx) { it.go(clampX(lo() + 6f * density + li * sp * 0.9f)); li++ }
            else { it.go(clampX(hi() - 6f * density - ri * sp * 0.9f)); ri++ }
            it.face(cx)
        }
        fallen.play(SAnim.TIRED, 0.8f)
        fallen.play(SAnim.FALL, 0.55f)
        fallen.call { fx.groundWave(cx, 30f * density, gold) }
        fallen.play(SAnim.KOED, 2.0f)
        fallen.play(SAnim.GETUP, 0.6f)
        fallen.play(SAnim.RISE, 0.9f)
        fallen.play(SAnim.CHEER, 1.8f)
        lifters.forEach {
            it.wait(0.9f)
            it.play(SAnim.CATCH, 0.9f)
            it.play(SAnim.PUSH, 1.5f)
            it.play(SAnim.HUG, 1.2f)
            it.play(SAnim.CHEER, 1.6f)
        }
        crowd.forEach {
            it.play(SAnim.SCARED, 0.9f)
            it.play(SAnim.CLAP, 2.4f)
            it.play(SAnim.CHEER, 1.6f)
        }
    }

    /** مشية الفخر: الفائز يعبر المشهد متبختراً ثم ينحني والبقية تصفق. */
    private fun sceneStrut(sh: List<StickActor>) {
        val star = sh[0]
        val crowd = sh.drop(1)
        star.go(lo()); star.face(hi())
        crowd.forEachIndexed { i, a ->
            a.go(cx + (10f + i * 30f) * density); a.face(lo())
        }
        star.sync("sr", 5)
        crowd.forEach { it.sync("sr", 5); it.play(SAnim.CLAP, 3.4f) }
        star.dash(SAnim.STRUT, 3.4f, cx - 58f * density)
        star.play(SAnim.FLEX, 1.6f)
        star.play(SAnim.BOW, 1.2f)
        crowd.forEach { it.play(SAnim.CHEER, 1.8f) }
        crowd.forEach { it.play(SAnim.CLAP, 1.2f) }
    }

    // ───── مشاهد الدفعة الجديدة: تبادل ومسيرة ودحرجة، كلها بلا رموز ولا كلام ─────

    /** تبادل الماسة: رمية عالية والتقاط ثم رمية معاكسة، والجمهور يصفق. */
    private fun sceneDiamond(sh: List<StickActor>) {
        val a = sh[0]; val b = sh[1]
        val ax = cx - 62f * density; val bx = cx + 62f * density
        a.go(ax); b.go(bx); a.face(bx); b.face(ax)
        a.sync("dm", 5); b.sync("dm", 5)
        val watchers = sh.drop(2)
        val spots = listOf(lo() + 14f * density, hi() - 14f * density, cx - 150f * density)
        watchers.forEachIndexed { i, o -> o.go(spots[i]); o.face(cx); o.sync("dm", 5) }
        a.wait(0.25f)
        a.play(SAnim.TOSS, 0.85f, SEmote.NONE, SProp.DIAMOND)
        a.play(SAnim.IDLE, 0.85f, SEmote.NONE, SProp.NONE)
        a.play(SAnim.CATCH, 0.9f, SEmote.NONE, SProp.DIAMOND)
        b.wait(1.05f)
        b.play(SAnim.CATCH, 0.9f, SEmote.NONE, SProp.DIAMOND)
        b.play(SAnim.TOSS, 0.85f, SEmote.NONE, SProp.DIAMOND)
        b.play(SAnim.IDLE, 0.6f, SEmote.NONE, SProp.NONE)
        a.play(SAnim.CHEER, 1.5f, SEmote.NONE, SProp.DIAMOND)
        a.play(SAnim.BOW, 1.2f, SEmote.NONE, SProp.NONE)
        b.play(SAnim.CHEER, 1.5f); b.play(SAnim.CLAP, 1.2f)
        watchers.forEach { it.wait(2.4f); it.play(SAnim.CLAP, 2.9f) }
    }

    /** عرض المسيرة: القائد يحمل العلم في الصف والكل يسير في مكانه ثم يحيّي القائد ويهتف الصف. */
    private fun sceneParade(sh: List<StickActor>) {
        val leader = sh[0]
        val squad = sh.drop(1)
        val spots = gatherSpots(5)
        sh.forEachIndexed { i, a -> a.go(spots[i]); a.face(hi()); a.sync("pr", 5) }
        leader.play(SAnim.MARCH, 4.2f, SEmote.NONE, SProp.FLAG)
        squad.forEach { it.play(SAnim.MARCH, 4.2f) }
        leader.play(SAnim.SALUTE, 1.4f, SEmote.NONE, SProp.NONE)
        squad.forEach { it.play(SAnim.CHEER, 1.4f) }
        leader.play(SAnim.STRUT, 2.2f)
        squad.forEach { it.play(SAnim.CLAP, 2.2f) }
    }

    /** تحدي الدحرجة: تمدّد ثم شقلبتان أمام الحكام، والفائز يدقّ الأرض منتصراً. */
    private fun sceneRollOff(sh: List<StickActor>) {
        val a = sh[0]; val b = sh[1]
        val ax = cx - 58f * density; val bx = cx + 58f * density
        a.go(ax); b.go(bx); a.face(bx); b.face(ax)
        a.sync("ro", 5); b.sync("ro", 5)
        val judges = sh.drop(2)
        val jx = listOf(cx - 132f * density, cx + 132f * density, cx + 200f * density)
        judges.forEachIndexed { i, o -> o.go(jx[i]); o.face(cx); o.sync("ro", 5) }
        a.play(SAnim.STRETCH, 1.6f); b.play(SAnim.STRETCH, 1.6f)
        a.sync("rl", 2); b.sync("rl", 2)
        judges.forEach { it.wait(1.7f); it.play(SAnim.CLAP, 1.9f) }
        a.play(SAnim.ROLL, 1.0f); b.play(SAnim.ROLL, 1.0f)
        val win = if (rnd.nextBoolean()) a else b
        val lose = if (win === a) b else a
        win.play(SAnim.STOMP, 0.9f)
        win.play(SAnim.VICTORY, 2.2f)
        lose.play(SAnim.SHRUG, 1.1f)
        lose.play(SAnim.CLAP, 2.2f)
        judges.forEach { it.play(SAnim.CHEER, 2.4f) }
    }

    // ───── مشاهد المكتبة والتأثيرات: حركات من الـ150 مع مؤثرات بصرية قوية ─────

    /** عرض المكتبة: خمس لقطات من الـ150 يؤديها الجميع معاً، وبين كل لقطة وميض ودوامة. */
    private fun sceneLibrary(sh: List<StickActor>) {
        val spots = gatherSpots(5)
        sh.forEachIndexed { i, a -> a.go(spots[i]); a.face(hi()); a.sync("lb0", 5) }
        val picks = listOf(0, 27, 58, 89, 120)
        for ((r, idx) in picks.withIndex()) {
            val anim = SAnim.values()[SAnim.M001.ordinal + idx]
            sh.forEach { it.play(anim, 1.5f) }
            sh.forEach { it.sync("lb${r + 1}", 5) }
            sh[0].call { fx.swirl(cx, chest(), gold, 1.25f); fx.screenFlash(0.05f, 0.12f, gold) }
        }
        sh.forEach { it.play(SAnim.CHEER, 1.8f) }
        sh[0].call { fx.burst(cx, chest(), gold, 1.3f) }
    }

    /** اصطدام طاقتين: كل واحد يشتعل هالة، ثم تصطدم الحركتان بحلقة صدمة وتباطؤ. */
    private fun sceneCharge(sh: List<StickActor>) {
        val a = sh[0]; val b = sh[1]
        val ax = cx - 80f * density; val bx = cx + 80f * density
        a.go(ax); b.go(bx); a.face(bx); b.face(ax)
        a.sync("ch", 5); b.sync("ch", 5)
        val crowd = sh.drop(2)
        crowd.forEachIndexed { i, o -> o.go(cx + (if (i % 2 == 0) -1 else 1) * (150f + 30f * i) * density); o.face(cx); o.sync("ch", 5) }
        a.call { fx.aura(a.x, cyan, 1.8f); fx.swirl(a.x, chest(), cyan, 1.1f) }
        b.call { fx.aura(b.x, gold, 1.8f); fx.swirl(b.x, chest(), gold, 1.1f) }
        a.sync("ch2", 2); b.sync("ch2", 2)
        a.play(SAnim.M114, 1.2f); b.play(SAnim.M107, 1.2f)
        a.wait(0.9f)
        a.call {
            fx.shockwave(cx, chest(), 1.5f, Color.WHITE); fx.burst(cx, chest(), gold, 1.3f)
            fx.screenFlash(0.16f, 0.3f, Color.WHITE); hit(11f, 0.12f); slowmo(0.8f, 0.3f)
        }
        b.wait(0.9f)
        val win = if (rnd.nextBoolean()) a else b
        val lose = if (win === a) b else a
        win.play(SAnim.VICTORY, 2.2f)
        lose.play(SAnim.FLYBACK, 1.4f); lose.play(SAnim.SHRUG, 1.2f)
        crowd.forEach { it.wait(1.6f); it.play(SAnim.CLAP, 2.2f) }
        crowd.forEach { it.play(SAnim.CHEER, 2.2f) }
    }

    /** موجة حركات: كل واحد يؤدي حركة مختلفة من المكتبة واحدة بعد الأخرى، مع شرار في موقعه. */
    private fun sceneWave(sh: List<StickActor>) {
        val spots = gatherSpots(5)
        sh.forEachIndexed { i, a -> a.go(spots[i]); a.face(hi()); a.sync("wv", 5) }
        sh.forEachIndexed { i, a ->
            a.wait(i * 0.35f)
            a.play(SAnim.values()[SAnim.M001.ordinal + (i * 29) % StickMoves.COUNT], 1.3f)
            a.call { fx.dustCloud(a.x, 0.5f, a.color.argb) }
            if (i % 2 == 0) a.call { fx.burst(a.x, chest(), a.color.argb, 0.9f) }
        }
        sh.forEach { it.sync("wv2", 5) }
        sh[0].call { fx.shockwave(cx, chest(), 1.2f, gold) }
    }

    // ───── مشاهد الدفعة الجديدة: تتابع وتبادل وعاصفة، كلها بلا رموز ولا كلام ─────

    /** سباق تتابع: كل عدّاء يندفع إلى زميله، يلمس يده، ثم يشجّع، والأخير يعبر الخط. */
    private fun sceneRelay(sh: List<StickActor>) {
        val step = 72f * density
        val base = cx - 2.2f * step
        val spots = List(5) { clampX(base + it * step) }
        sh.forEachIndexed { i, a -> a.go(spots[i]); a.face(1f) }
        sh.forEach { it.wait(0.8f) }
        var handX = spots[0]
        for (j in 0 until 4) {
            val g = sh[j]; val t = sh[j + 1]
            val meet = clampX(handX + 16f * density)
            t.go(meet)
            t.sync("rly$j", 2)
            t.play(SAnim.HIGHFIVE, 0.45f)
            t.dash(SAnim.RUN, 0.46f, clampX(meet + 46f * density))
            t.call { fx.dustCloud(t.x, 1.0f, t.color.argb) }
            g.sync("rly$j", 2)
            g.play(SAnim.HIGHFIVE, 0.45f)
            g.call { fx.impact(g.x + 14f * density, chest(), 1f, 0.55f, g.color.argb) }
            g.play(SAnim.CHEER, 0.9f)
            handX = meet + 46f * density
        }
        val last = sh[4]
        last.call { fx.gust(last.x, 50f * density, 1f, 1.1f) }
        last.play(SAnim.CHEER, 1.6f)
        sh.take(4).forEach { it.play(SAnim.CLAP, 1.6f) }
    }

    /** تبادل ماسة بين ثلاثة في مثلث، والجمهور يصفق لكل التقاط. */
    private fun sceneJuggle(sh: List<StickActor>) {
        val a = sh[0]; val b = sh[1]; val c = sh[2]
        val span = 96f * density
        a.go(clampX(cx - span), run = true); b.go(clampX(cx), run = true); c.go(clampX(cx + span), run = true)
        a.face(b.x); b.face(a.x); c.face(a.x)
        sh.drop(3).forEachIndexed { i, w ->
            val side = if (i == 0) -1f else 1f
            w.go(clampX(cx + side * span * 1.95f))
            w.face(cx)
        }
        sh.forEach { it.wait(1.05f) }

        a.play(SAnim.TOSS, 0.6f, SEmote.NONE, SProp.DIAMOND)
        a.sync("jl1", 2)
        a.wait(0.55f)
        a.sync("jl3", 2)
        a.play(SAnim.CATCH, 0.55f, SEmote.NONE, SProp.DIAMOND)
        a.call { fx.impact(a.x, chest() + 4f * density, 1f, 0.7f, gold) }
        a.play(SAnim.CHEER, 1.3f)

        b.wait(0.28f)
        b.sync("jl1", 2)
        b.play(SAnim.CATCH, 0.55f, SEmote.NONE, SProp.DIAMOND)
        b.call { fx.swirl(b.x, chest(), gold, 0.9f) }
        b.play(SAnim.TOSS, 0.6f, SEmote.NONE, SProp.DIAMOND)
        b.sync("jl2", 2)
        b.play(SAnim.CLAP, 1.3f)

        c.wait(0.95f)
        c.sync("jl2", 2)
        c.play(SAnim.CATCH, 0.55f, SEmote.NONE, SProp.DIAMOND)
        c.call { fx.shockwave(c.x, chest(), 0.55f, gold) }
        c.play(SAnim.TOSS, 0.6f, SEmote.NONE, SProp.DIAMOND)
        c.sync("jl3", 2)
        c.play(SAnim.CHEER, 1.3f)

        sh.drop(3).forEachIndexed { i, w ->
            w.wait(0.4f + i * 0.5f)
            w.play(SAnim.CLAP, 1.4f)
        }
    }

    /** سيرك: عجلتان تتبادلان المكان، ووقفة على اليدين، والبقية تصفق ثم انحناءة جماعية. */
    private fun sceneCircus(sh: List<StickActor>) {
        // الأبعد على الطرفين يتقلبان للخارج فلا يعبر أحدهما الآخر، والبهلوان والجمهور في الوسط
        val order = sh.sortedBy { it.x }
        val a = order.first(); val b = order.last(); val h = order[2]
        val fan = listOf(order[1], order[3])
        val ax = clampX(cx - 120f * density); val bx = clampX(cx + 120f * density)
        a.go(ax); b.go(bx); h.go(cx)
        fan.forEachIndexed { i, w -> w.go(clampX(cx + (if (i == 0) -60f else 60f) * density)) }
        sh.forEach { it.face(cx); it.wait(0.55f) }
        a.dash(SAnim.CARTWHEEL, 1.05f, clampX(cx - 250f * density))
        b.dash(SAnim.CARTWHEEL, 1.05f, clampX(cx + 250f * density))
        a.call { fx.rays(a.x, chest(), gold, 1.0f) }
        b.call { fx.rays(b.x, chest(), gold, 1.0f) }
        a.play(SAnim.BOW, 0.8f); b.play(SAnim.BOW, 0.8f)
        fan.forEachIndexed { i, w ->
            w.wait(i * 0.18f)
            w.play(SAnim.CLAP, 1.5f)
            w.call { fx.impact(w.x + 12f * density, chest(), 1f, 0.35f, gold) }
        }
        h.play(SAnim.HANDSTAND, 2.0f)
        h.call { fx.shockwave(h.x, chest(), 0.8f, cyan) }
        h.play(SAnim.BOW, 0.9f)
        sh.forEach { it.play(SAnim.CHEER, 1.4f) }
        sh[0].call { fx.rays(cx, chest(), cyan, 1.3f); fx.screenFlash(0.04f, 0.10f, gold) }
    }

    /** برد: الجميع يرتجف، اثنان يتعانقان للدفء، وآخر يجري في مكانه ثم يحتفلون بالدفء. */
    private fun sceneCold(sh: List<StickActor>) {
        // الأماكن تُحسب مقدماً لكل موضع مرتب، فلا يعبر أحدٌ أحداً ولا ينتهي اثنان على نقطة واحدة
        val order = sh.sortedBy { it.x }
        val heroX = clampX(cx - 120f * density)
        val hugL = clampX(cx - 18f * density)
        val hugR = clampX(cx + 18f * density)
        val runX = clampX(cx + 115f * density)
        val wobX = clampX(cx + 195f * density)
        val spots = listOf(heroX, hugL, hugR, runX, wobX)
        order.forEachIndexed { i, a -> a.go(spots[i]); a.face(cx) }
        order.forEach { it.wait(0.5f) }
        order.forEach { it.play(SAnim.SHIVER, 2.2f) }
        val chill = Color.parseColor("#B3E5FC")
        order[0].call { fx.gust(cx, 70f * density, 1f, 0.9f) }
        order[0].call { fx.rays(cx, chest(), chill, 0.8f) }
        val p1 = order[1]; val p2 = order[2]; val p3 = order[3]; val p4 = order[4]
        p1.face(hugR); p2.face(hugL)
        p1.sync("hugA", 2); p2.sync("hugA", 2)
        p1.play(SAnim.HUG, 1.4f); p2.play(SAnim.HUG, 1.4f)
        p1.call { fx.rays((p1.x + p2.x) / 2f, chest(), Color.parseColor("#FFB74D"), 0.7f) }
        p3.face(cx); p4.face(cx)
        p3.play(SAnim.RUN, 1.6f); p4.play(SAnim.WOBBLE, 1.6f)
        p3.call { fx.dustCloud(p3.x, 0.7f) }
        p1.sync("warm", 4); p2.sync("warm", 4); p3.sync("warm", 4); p4.sync("warm", 4)
        order.drop(1).forEach { it.play(SAnim.CHEER, 1.3f) }
        p1.call { fx.swirl((p1.x + p2.x) / 2f, chest(), Color.parseColor("#FFB74D"), 1.0f) }
        order[0].play(SAnim.DUSTOFF, 1.0f)
        order[0].play(SAnim.CHEER, 1.2f)
    }

    /** مهارات: طرق باب، ثم وثب فوق العائق، زحف تحته، ورفع ثقيل، ثم تصفيق جماعي. */
    private fun sceneSkills(sh: List<StickActor>) {
        // كل واحد في خليته: لا يعبر أحدٌ أحداً، والعرض داخل حدود موضعه
        val spots = gatherSpots(5)
        val order = sh.sortedBy { it.x }
        order.forEachIndexed { i, a -> a.go(spots[i]); a.face(cx) }
        sh.forEach { it.wait(0.5f) }
        val host = order[0]; val guest = order[1]; val jumper = order[2]; val crawler = order[3]; val lifter = order[4]
        val left = spots[0]
        host.face(spots[1]); guest.face(spots[0])
        guest.play(SAnim.KNOCK, 1.5f)
        guest.call { fx.impact(guest.x + 16f * density, chest(), 1f, 0.35f, cyan) }
        host.sync("door", 2); guest.sync("door", 2)
        host.play(SAnim.BOW, 0.9f); guest.play(SAnim.BOW, 0.9f)
        jumper.face(spots[2] + 1f)
        jumper.dash(SAnim.SKIP, 1.5f, clampX(spots[2] + 26f * density))
        jumper.call { fx.dustCloud(jumper.x, 0.8f) }
        crawler.face(spots[3] - 1f)
        crawler.dash(SAnim.CRAWL, 1.7f, clampX(spots[3] - 26f * density))
        crawler.call { fx.dustCloud(crawler.x, 0.6f) }
        lifter.play(SAnim.HOIST, 1.8f)
        lifter.call { fx.shockwave(lifter.x, chest(), 0.7f, gold) }
        lifter.play(SAnim.STRETCH, 0.9f)
        sh.forEach { it.play(SAnim.CHEER, 1.5f) }
        sh[0].call { fx.burst(cx, chest(), gold, 1.2f); fx.screenFlash(0.045f, 0.1f, gold) }
        host.call { fx.rays(left, chest(), cyan, 0.7f) }
    }

    /** عاصفة: ريح تضرب الجميع، أحدهم يهوي ثم ينهض، والبقية يتشبثون ويقاومون. */
    private fun sceneStorm(sh: List<StickActor>) {
        val spots = gatherSpots(5)
        sh.forEachIndexed { i, a -> a.go(spots[i]); a.face(1f) }
        sh.forEach { it.wait(0.7f) }
        sh.forEach {
            it.call { fx.gust(cx + (it.id - 2f) * 80f * density, 80f * density, -1f, 1.2f) }
            it.play(SAnim.WOBBLE, 1.7f)
            it.wait(0.7f)
            it.call { fx.gust(cx, 60f * density, -1f, 1.4f) }
        }
        val down = sh[2]
        down.play(SAnim.FALL, 0.9f)
        down.play(SAnim.GETUP, 0.9f)
        sh.forEach {
            it.play(SAnim.CROUCH, 1.3f)
            it.call { fx.gust(cx, 50f * density, -1f, 0.8f) }
            it.play(SAnim.STRETCH, 1.1f)
            it.play(SAnim.CHEER, 1.4f)
        }
    }

    /** يوزّع الأهداف مرتبةً على الشخصيات بترتيب x الحالي، فلا تعبر إحداها الأخرى في الطريق. */
    private fun placeByOrder(actors: List<StickActor>, targets: List<Float>, face: Float? = null) {
        val ts = targets.sorted()
        actors.sortedBy { it.x }.forEachIndexed { i, a -> a.go(ts[i]); if (face != null) a.face(face) }
    }

    /** تسلّق: رقيب يستطلع الطريق، ومتسلّق يصعد الجدار ذراعاً بعد ذراع، ومن يبلغ القمة يهلّل فيصفّق الجميع. */
    private fun sceneClimb(sh: List<StickActor>) {
        val wallX = clampX(cx + 30f * density)
        // الأدوار بحسب الترتيب الحالي: الأقرب للجدار هو الرقيب ثم المتسلّق، فلا يعبر أحدٌ أحداً
        val order = sh.sortedBy { it.x }
        val spotter = order.last(); val climber = order[order.size - 2]; val rest = order.dropLast(2)
        climber.go(clampX(wallX - 26f * density)); climber.face(wallX)
        spotter.go(clampX(wallX + 52f * density)); spotter.face(wallX)
        placeByOrder(rest, List(rest.size) { clampX(cx - (74f + 34f * it) * density) }, wallX)
        spotter.play(SAnim.PEER, 1.9f)
        spotter.call { fx.rays(wallX, chest(), cyan, 0.5f) }
        rest.forEach { it.play(SAnim.POINT, 3.5f) }
        climber.play(SAnim.CLIMB, 1.7f)
        climber.call { fx.dustCloud(climber.x, 0.55f) }
        climber.play(SAnim.CLIMB, 1.7f)
        climber.call { fx.impact(climber.x + 14f * density, chest(), 1f, 0.4f, gold) }
        climber.sync("top", 2); spotter.sync("top", 2)
        climber.play(SAnim.CHEER, 1.7f)
        climber.call { fx.rays(climber.x, chest(), gold, 1.2f); fx.screenFlash(0.04f, 0.1f, gold) }
        rest.forEach { it.play(SAnim.CLAP, 2.4f, SEmote.NONE) }
        sh.forEach { it.play(SAnim.CHEER, 1.6f) }
        sh[2].call { fx.swirl(cx, chest(), cyan, 0.9f) }
    }

    /** يوغا: قرفصاء جماعية متزامنة، ثم تمدّد، وواحد يلفّ حول نفسه والبقية في سكينة ثم انحناءة. */
    private fun sceneYoga(sh: List<StickActor>) {
        val spots = gatherSpots(5)
        placeByOrder(sh, spots, cx)
        sh.forEach { it.sync("yg", 5) }
        val star = sh[0]
        sh.forEach { it.play(SAnim.SQUAT, 1.6f) }
        sh.forEach { it.play(SAnim.STRETCH, 1.4f) }
        star.call { fx.swirl(star.x, chest(), cyan, 0.8f) }
        star.play(SAnim.TWIRL, 1.3f)
        star.call { fx.rays(star.x, chest(), gold, 1.0f) }
        sh.drop(1).forEach { it.play(SAnim.MEDITATE, 2.4f) }
        star.play(SAnim.MEDITATE, 2.4f)
        sh.forEach { it.play(SAnim.BOW, 1.3f) }
        sh[3].call { fx.burst(cx, chest(), gold, 0.9f) }
    }

    /** عطسة في التأمل: سكون، ثم عطسة تفزع الجالسين فيتراجعون، ثم ضحك وعودة إلى السكينة. */
    private fun sceneSneeze(sh: List<StickActor>) {
        val spots = gatherSpots(5)
        placeByOrder(sh, spots, cx)
        sh.forEach { it.sync("sn", 5) }
        val sneezer = sh[2]
        sh.forEach { it.play(SAnim.MEDITATE, 1.9f) }
        sh.forEach { it.wait(0.3f) }
        sneezer.play(SAnim.SNEEZE, 1.5f)
        sneezer.call { fx.shockwave(sneezer.x, chest(), 0.9f, cyan); fx.impact(sneezer.x + 18f * density, chest(), 1f, 0.6f, cyan) }
        for (o in sh) {
            if (o === sneezer) continue
            o.play(SAnim.SCARED, 0.45f)
            o.play(SAnim.BACKPEDAL, 1.0f)
            o.call { fx.dustCloud(o.x, 0.45f) }
            o.play(SAnim.LAUGH, 1.3f)
        }
        sneezer.play(SAnim.SHRUG, 1.2f)
        sh.forEach { it.play(SAnim.MEDITATE, 1.6f) }
        sh[0].call { fx.swirl(cx, chest(), gold, 0.7f) }
    }

    /** تحت العارضة: اثنان يمسكانها عالياً، والمتنافسون يمرّون منحنين للخلف، وأحدهم يتعثّر فيضحك الجميع. */
    private fun sceneLimbo(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val left = order[0]; val right = order[1]; val p1 = order[2]; val p2 = order[3]; val p3 = order[4]
        val barL = clampX(cx - 96f * density); val barR = clampX(cx + 96f * density)
        left.go(barL); right.go(barR)
        left.face(barR); right.face(barL)
        left.play(SAnim.CHEER, 7.2f); right.play(SAnim.CHEER, 7.2f)
        val gate = clampX(cx + 150f * density)
        p1.go(clampX(cx - 170f * density)); p1.face(gate)
        p2.go(clampX(cx - 210f * density)); p2.face(gate)
        p3.go(clampX(cx - 252f * density)); p3.face(gate)
        p1.sync("lb1", 2); p2.sync("lb1", 2)
        p1.dash(SAnim.LIMBO, 2.0f, gate)
        p1.call { fx.rays(p1.x, chest(), cyan, 0.5f) }
        p1.play(SAnim.CHEER, 1.2f)
        p1.call { fx.burst(gate, chest(), gold, 0.8f) }
        p2.sync("lb2", 2); p3.sync("lb2", 2)
        p2.dash(SAnim.LIMBO, 1.6f, clampX(cx - 30f * density))
        p2.play(SAnim.STUMBLE, 1.8f)
        p2.call { fx.dustCloud(p2.x, 0.6f); fx.shockwave(p2.x, chest(), 0.7f, cyan) }
        p2.play(SAnim.SHRUG, 1.2f)
        p3.dash(SAnim.LIMBO, 2.1f, clampX(cx + 205f * density))
        p3.play(SAnim.CHEER, 1.4f)
        p3.call { fx.rays(p3.x, chest(), gold, 0.9f) }
        left.play(SAnim.CLAP, 2.0f, SEmote.NONE); right.play(SAnim.CLAP, 2.0f, SEmote.NONE)
        p1.play(SAnim.CLAP, 1.8f, SEmote.NONE)
        left.call { fx.screenFlash(0.03f, 0.1f, gold) }
    }

    /** حجلة: أربعة يتسابقون بحجلة من خط البداية، والحكَم يتابع، والفائز يهلّل والبقية تهزّ كتفها. */
    private fun sceneHop(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val judge = order[0]
        val racers = order.drop(1)
        judge.go(clampX(cx - 205f * density)); judge.face(cx)
        racers.forEachIndexed { i, r ->
            val off = (i - (racers.size - 1) / 2f) * 44f * density
            r.go(clampX(cx - 30f * density + off)); r.face(cx + 40f * density)
        }
        judge.play(SAnim.POINT, 1.4f)
        judge.sync("hp", 5)
        racers.forEach { it.sync("hp", 5) }
        racers.forEach { it.call { fx.dustCloud(it.x, 0.4f) } }
        racers.forEachIndexed { i, r ->
            val off = (i - (racers.size - 1) / 2f) * 44f * density
            r.dash(SAnim.HOPSCOTCH, 2.4f + 0.12f * i, clampX(cx + 140f * density + off))
            r.call { fx.dustCloud(r.x, 0.5f) }
        }
        val winner = racers.last()
        winner.play(SAnim.CHEER, 1.6f)
        winner.call { fx.rays(winner.x, chest(), gold, 1.0f); fx.burst(winner.x, chest(), gold, 0.9f) }
        racers.dropLast(1).forEach { it.play(SAnim.SHRUG, 1.4f) }
        judge.play(SAnim.CLAP, 2.0f, SEmote.NONE)
        racers.dropLast(1).forEach { it.play(SAnim.CLAP, 1.6f, SEmote.NONE) }
    }

    /** ذبابة مزعجة: تدور فوق الرؤوس، أحدهم يطردها، وآخر يحاول التقاطها فيتعثّر، فأين ما حلّت يطردها صاحبها. */
    private fun sceneBees(sh: List<StickActor>) {
        placeByOrder(sh, gatherSpots(5), cx)
        val shooer = sh[0]; val catcher = sh[1]; val tapped = sh[2]; val grump = sh[3]; val laugher = sh[4]
        sh.forEach { it.sync("bz", 5) }
        shooer.call { fx.swirl(cx - 60f * density, chest() * 1.5f, cyan, 0.6f) }
        sh.forEach { it.play(SAnim.PEER, 1.2f) }
        shooer.play(SAnim.SHOO, 1.9f)
        shooer.call { fx.gust(cx - 40f * density, chest(), 0.8f, 1f) }
        tapped.play(SAnim.DUCK, 1.0f); grump.play(SAnim.DUCK, 1.0f); laugher.play(SAnim.DUCK, 1.0f)
        catcher.play(SAnim.TENSE, 0.6f)
        catcher.sync("bz2", 2); shooer.sync("bz2", 2)
        catcher.play(SAnim.LEAP, 1.6f)
        catcher.call { fx.swirl(catcher.x + 40f * density, chest() * 1.5f, cyan, 0.5f) }
        catcher.play(SAnim.STUMBLE, 1.9f)
        catcher.call { fx.dustCloud(catcher.x, 0.7f) }
        laugher.play(SAnim.LAUGH, 1.8f); grump.play(SAnim.LAUGH, 1.6f); shooer.play(SAnim.LAUGH, 1.6f)
        tapped.play(SAnim.SCRATCH, 1.6f)
        tapped.call { fx.swirl(tapped.x, chest() * 1.8f, cyan, 0.7f) }
        tapped.play(SAnim.SHOO, 1.6f)
        tapped.call { fx.gust(tapped.x, chest(), 0.7f, -1f); fx.rays(tapped.x, chest(), cyan, 0.6f) }
        sh.forEach { it.play(SAnim.CLAP, 1.4f, SEmote.NONE) }
    }

    /** سباحة: ثلاثة يسبحون جنباً إلى جنب في خط واحد، والمدرب يتابع من الحافة ثم يشجّعهم. */
    private fun sceneSwim(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val coach = order[0]
        val crew = order.drop(1)
        // المدرب خارج الماء، والسباحون في صفّ واحد بينه وبين الحافة
        coach.go(clampX(lo() + 10f * density))
        val start = crew.indices.map { clampX(cx - 90f * density + it * 62f * density) }
        crew.forEachIndexed { i, a -> a.go(start[i]); a.face(cx) }
        val water = Color.parseColor("#4FC3F7")
        coach.play(SAnim.POINT, 1.4f)
        coach.call { fx.groundWave(coach.x + 20f * density, 120f * density, water) }
        crew.forEach { it.play(SAnim.SWIM, 2.2f) }
        crew.forEachIndexed { i, a -> a.call { fx.splash(a.x + 10f * density, 0.7f + 0.2f * i, water) } }
        // الجميع يندفعون المسافة نفسها: الترتيب محفوظ فلا يعبر أحدٌ أحداً
        crew.forEachIndexed { i, a ->
            a.wait(0.12f * i)
            a.dash(SAnim.SWIM, 1.6f, clampX(start[i] + 92f * density))
            a.call { fx.groundWave(a.x, 90f * density, water) }
        }
        coach.play(SAnim.CHEER, 1.8f, SEmote.NONE)
        crew.forEach { it.play(SAnim.CHEER, 1.6f, SEmote.NONE) }
        coach.call { fx.burst(cx, chest(), gold, 1.0f); fx.screenFlash(0.035f, 0.1f, water) }
        crew.first().call { fx.rays(cx + 30f * density, chest(), water, 1.1f) }
    }

    /** تزلج: أربعة ينزلقون في قوس واحد، وأحدهم يدور ثم يلحق بهم، فينتهي كلٌّ في موضعه. */
    private fun sceneSkate(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val spinner = order[0]
        val skaters = order.drop(1)
        val home = skaters.indices.map { clampX(cx - 120f * density + it * 66f * density) }
        skaters.forEachIndexed { i, a -> a.go(home[i]); a.face(1f) }
        spinner.go(clampX(cx - 210f * density)); spinner.face(1f)
        sh.forEach { it.wait(0.35f) }
        skaters.forEachIndexed { i, a ->
            a.wait(0.14f * i)
            a.dash(SAnim.SKATE, 1.8f, clampX(home[i] + 70f * density))
            a.call { fx.speedLines(a.x - 26f * density, chest(), -1f) }
            a.call { fx.dustCloud(a.x, 0.45f, Color.parseColor("#E1F5FE")) }
        }
        spinner.play(SAnim.TWIRL, 2.0f)
        spinner.call { fx.swirl(spinner.x, chest(), Color.parseColor("#B3E5FC"), 0.9f) }
        spinner.call { fx.groundWave(spinner.x, 80f * density, Color.parseColor("#B3E5FC")) }
        // اللاحق يبدأ أبعد فيصل إلى صفّ الآخرين دون أن يمرّ بأحد
        spinner.dash(SAnim.SKATE, 1.4f, clampX(cx + 250f * density))
        spinner.call { fx.speedLines(spinner.x - 26f * density, chest(), -1f) }
        skaters.first().play(SAnim.STUMBLE, 1.2f)
        skaters.first().call { fx.dustCloud(skaters.first().x, 0.8f) }
        skaters.first().play(SAnim.GETUP, 0.8f)
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
        sh[0].call { fx.rays(cx, chest(), gold, 1.2f); fx.screenFlash(0.03f, 0.08f, gold) }
    }

    /** حَطْب: ثلاثة يضربون بإيقاع واحد، وحاملٌ ينقل الحمل، وآخر يصفق للإيقاع ثم يهتف الجميع. */
    private fun sceneChop(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val crew = order.take(order.size - 2)
        val carrier = order[order.size - 2]
        val clapper = order.last()
        val wood = Color.parseColor("#8D6E63")
        val row = crew.indices.map { clampX(cx - 120f * density + it * 80f * density) }
        val log = row.last() + 34f * density
        crew.forEachIndexed { i, a -> a.go(row[i]); a.face(log) }
        val load = clampX(row.last() + 78f * density)
        carrier.go(load); carrier.face(cx)
        clapper.go(clampX(load + 58f * density)); clapper.face(cx)
        sh.forEach { it.wait(0.3f) }
        crew.forEach { a ->
            a.sync("ax", crew.size)
            a.play(SAnim.CHOP, 2.0f, SEmote.NONE)
            a.call { fx.impact(a.x + 22f * density, chest() * 0.7f, 1f, 0.5f, wood); fx.dustCloud(a.x + 20f * density, 0.55f, wood) }
        }
        crew.forEachIndexed { i, a ->
            a.wait(0.12f * (crew.size - i - 1))
            a.play(SAnim.CHOP, 1.6f, SEmote.NONE)
            a.call { fx.dustCloud(a.x + 20f * density, 0.4f, wood) }
        }
        carrier.play(SAnim.HOIST, 1.0f, SEmote.NONE)
        carrier.call { fx.dustCloud(carrier.x, 0.5f, wood) }
        clapper.play(SAnim.CLAP, 1.6f, SEmote.NONE)
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
        crew.first().call { fx.rays(cx, chest(), gold, 1.1f); fx.screenFlash(0.03f, 0.08f, gold) }
    }

    /** كنس: واحد يكنس الأوراق والريح ترفعها، والبقية يتنحّون عن المكنسة ثم يصفقون. */
    private fun sceneSweep(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val sweeper = order[0]
        val rest = order.drop(1)
        val leaf = Color.parseColor("#C5E1A5")
        val sweeperX = clampX(cx - 170f * density)
        sweeper.go(sweeperX); sweeper.face(cx)
        val spots = rest.indices.map { clampX(cx + 6f * density + it * 66f * density) }
        placeByOrder(rest, spots, sweeperX)
        sh.forEach { it.wait(0.3f) }
        sweeper.play(SAnim.SWEEP, 2.2f, SEmote.NONE)
        sweeper.call { fx.gust(sweeper.x + 34f * density, chest() * 0.45f, 1f, 0.9f) }
        sweeper.call { fx.dustCloud(sweeper.x + 36f * density, 0.6f, leaf) }
        rest.forEachIndexed { i, a ->
            a.wait(0.10f * i)
            a.play(SAnim.DUCK, 0.8f, SEmote.NONE)
        }
        rest.forEachIndexed { i, a -> a.dash(SAnim.BACKPEDAL, 0.8f, clampX(spots[i] + 34f * density)) }
        rest.forEach { it.play(SAnim.CLAP, 1.2f, SEmote.NONE) }
        sweeper.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        rest.first().call { fx.rays(cx + 30f * density, chest(), leaf, 1.0f) }
    }

    /** بيسبول: الرامي يلفّ ويرمي، الضارب يقذف، العدّاء يركض، والجمهور يقفز. */
    private fun scenePitch(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val pitcher = order[0]
        val batter = order[1]
        val runner = order[2]
        val fans = order.drop(3)
        val ball = Color.parseColor("#FFD54F")
        val pX = clampX(cx - 120f * density)
        val bX = clampX(cx - 10f * density)
        val rX = clampX(cx + 50f * density)
        pitcher.go(pX); pitcher.face(bX)
        batter.go(bX); batter.face(pX)
        runner.go(rX); runner.face(pX)
        val right = hi() - 20f * density
        fans.forEachIndexed { i, a -> a.go(clampX(right - (fans.size - 1 - i) * 46f * density)); a.face(pX) }
        sh.forEach { it.wait(0.3f) }
        pitcher.play(SAnim.PITCH, 2.0f, SEmote.NONE)
        batter.wait(0.62f)
        batter.call { fx.beam(pitcher.x + 22f * density, chest() * 1.15f, 1f, 74f * density, ball, 0.28f) }
        batter.wait(0.12f)
        batter.play(SAnim.CHOP, 1.3f, SEmote.NONE)
        batter.call { fx.impact(batter.x - 20f * density, chest() * 1.5f, -1f, 1.1f, ball); fx.rays(batter.x, chest() * 1.7f, ball, 0.8f) }
        runner.wait(0.70f)
        runner.dash(SAnim.RUN, 1.5f, clampX(bX + 110f * density))
        runner.call { fx.dustCloud(runner.x, 0.5f) }
        fans.forEach { it.play(SAnim.CLAP, 1.2f, SEmote.NONE) }
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
        sh[0].call { fx.burst(cx, chest(), gold, 1.1f); fx.screenFlash(0.03f, 0.08f, gold) }
    }

    /** إصابة: أحدهم يعرج ويقع، فيهرع اثنان يرفعانه ويسندان خطوه، والبقية يفتحون لهما الطريق. */
    private fun sceneLimp(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val hurt = order[0]; val h1 = order[1]; val h2 = order[2]
        val w1 = order[3]; val w2 = order[4]
        w1.go(clampX(cx + 120f * density)); w1.face(cx)
        w2.go(clampX(cx + 200f * density)); w2.face(cx)
        h1.go(clampX(cx - 10f * density)); h1.face(cx)
        h2.go(clampX(cx + 56f * density)); h2.face(cx)
        // موضع السقوط محسوب مقدماً: لا نقرأ x المتحرك قبل أن يمشي
        val hx = clampX(cx - 160f * density)
        hurt.go(hx, run = true)
        hurt.play(SAnim.LIMP, 1.8f)
        hurt.call { fx.dustCloud(hurt.x, 0.4f) }
        hurt.play(SAnim.STUMBLE, 1.4f)
        hurt.call { fx.impact(hurt.x, 4f, 1f, 0.5f, orange) }
        hurt.play(SAnim.FALL, 1.0f)
        hurt.call { fx.dustCloud(hurt.x, 0.9f) }
        hurt.wait(0.35f)
        // المساندان يقتربان من الجهة نفسها فلا يعبر أحدهما الجسد الساقط
        h1.go(clampX(hx + 30f * density), run = true)
        h2.go(clampX(hx + 62f * density), run = true)
        h1.sync("help", 2); h2.sync("help", 2)
        h1.face(hx); h2.face(hx)
        h1.play(SAnim.HOIST, 1.5f); h2.play(SAnim.HOIST, 1.5f)
        h1.call { fx.rays(hx, chest(), gold, 0.8f) }
        hurt.play(SAnim.GETUP, 0.9f)
        hurt.play(SAnim.LIMP, 1.6f)
        // خروج جماعي إلى صفٍّ متساوٍ على المسرح: الترتيب محفوظ فلا يمرّ أحدٌ بأحد
        val lane = List(5) { i -> clampX(lo() + (hi() - lo()) * (i + 0.5f) / 5f) }
        listOf(hurt, h1, h2, w1, w2).forEachIndexed { i, a -> a.go(lane[i], run = i < 3) }
        sh.forEach { it.play(SAnim.CHEER, 1.5f, SEmote.NONE) }
        w1.call { fx.groundWave(lane[4], 140f * density, gold) }
        w2.call { fx.screenFlash(0.03f, 0.09f, gold) }
    }

    /** تجديف: ثلاثة في قارب واحد يجدّفون بإيقاع واحد، والمقدّم يشير ثم يهتف، والقارب يشقّ الماء. */
    private fun sceneRow(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val cox = order[0]
        val crew = order.drop(1)
        val water = Color.parseColor("#4FC3F7")
        val spots = crew.indices.map { clampX(cx - 40f * density + it * 80f * density) }
        crew.forEachIndexed { i, a ->
            a.go(spots[i])
            a.face(spots[i] + 200f * density)
        }
        cox.go(clampX(cx - 150f * density)); cox.face(cx)
        sh.forEach { it.wait(0.25f) }
        // الضربة الأولى معاً: البوابة تمنع بدء أي مجدّف قبل وصول الثلاثة
        crew.forEach { it.sync("rw", crew.size) }
        crew.forEachIndexed { i, a ->
            a.play(SAnim.ROW, 2.3f, SEmote.NONE)
            a.call { fx.splash(a.x - 10f * density, 0.7f + 0.12f * i, water) }
            a.call { fx.groundWave(a.x, 70f * density, water) }
        }
        cox.play(SAnim.POINT, 1.0f, SEmote.NONE)
        cox.play(SAnim.CLAP, 1.2f, SEmote.NONE)
        // الثانية أعلى: الجميع يشدّ بقوة والمدرب يهتف
        crew.forEach { a ->
            a.play(SAnim.ROW, 1.5f, SEmote.NONE)
            a.call { fx.speedLines(a.x + 18f * density, chest() * 0.7f, 1f) }
        }
        cox.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        crew.first().call { fx.rays(crew.first().x, chest(), water, 0.9f) }
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
        cox.call { fx.groundWave(clampX(cx + 120f * density), 150f * density, water) }
    }

    /** ورشة حدادة: ثلاثة يضربون الحديد بإيقاع متعاقب، والمفتّش يفحص القطعة، والحامل يجرّ الصندوق. */
    private fun sceneForge(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val inspector = order[0]
        val smiths = order.subList(1, 4)
        val hauler = order[4]
        val iron = Color.parseColor("#FF7043")
        val spots = listOf(cx - 45f * density, cx + 45f * density, cx + 130f * density)
        inspector.go(clampX(cx - 190f * density)); inspector.face(cx)
        hauler.go(clampX(cx + 215f * density)); hauler.face(cx)
        smiths.forEachIndexed { i, a ->
            a.go(clampX(spots[i]))
            a.face(spots[i] + 40f * density)
        }
        sh.forEach { it.wait(0.2f) }
        smiths.forEach { it.sync("fg", smiths.size) }
        // ضربة أولى متزامنة، ثم يتباعد الإيقاع كما في ورشة حقيقية
        smiths.forEachIndexed { i, a ->
            a.play(SAnim.HAMMER, 1.9f, SEmote.NONE)
            a.call {
                fx.impact(a.x + 22f * density, chest() * 0.5f, 1f, 0.8f, iron)
                fx.dustCloud(a.x + 18f * density, 0.45f)
            }
            if (i > 0) a.wait(0.22f * i)
            a.play(SAnim.HAMMER, 1.6f, SEmote.NONE)
            a.call { fx.shockwave(a.x + 22f * density, chest() * 0.5f, 0.5f, iron) }
        }
        inspector.play(SAnim.PEER, 1.0f, SEmote.NONE)
        inspector.play(SAnim.SQUAT, 1.2f, SEmote.NONE)
        inspector.play(SAnim.THUMBS, 1.0f, SEmote.NONE)
        hauler.play(SAnim.HOIST, 1.3f, SEmote.NONE)
        hauler.play(SAnim.CARRY, 1.8f, SEmote.NONE)
        smiths.forEach { it.play(SAnim.DUSTOFF, 1.1f, SEmote.NONE) }
        sh.forEach { it.play(SAnim.CHEER, 1.3f, SEmote.NONE) }
        inspector.call { fx.groundWave(inspector.x + 40f * density, 120f * density, iron) }
        hauler.call { fx.gust(hauler.x - 20f * density, chest() * 0.6f, -1f, 0.7f) }
    }

    /** بولينج: اندفاع ورمية منخفضة، والكرة تجري أمام الصف، والمشجّعون يتعقّبونها ثم ينفجرون فرحاً. */
    private fun sceneBowl(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val bowler = order[0]
        val fans = order.drop(1)
        val lane = Color.parseColor("#7E57C2")
        val bx = clampX(cx - 210f * density)
        bowler.go(bx); bowler.face(cx + 40f * density)
        val standing = fans.indices.map { clampX(cx + 10f * density + it * 50f * density) }
        fans.forEachIndexed { i, a ->
            a.go(standing[i]); a.face(bx)
        }
        sh.forEach { it.wait(0.2f) }
        fans.forEach { it.play(SAnim.TENSE, 1.0f, SEmote.NONE) }
        // الرمية: الخطوة والمؤثرات كلها من موضع ثابت محسوب مقدماً
        bowler.play(SAnim.BOWL, 1.9f, SEmote.NONE)
        bowler.call {
            fx.speedLines(bx - 24f * density, chest() * 0.6f, -1f)
            fx.groundWave(bx, 60f * density, lane)
        }
        fans.forEachIndexed { i, a ->
            a.wait(0.5f)
            a.call { fx.beam(a.x - 30f * density, chest() * 0.4f, -1f, 70f * density, lane, 0.35f) }
            a.play(SAnim.PEER, 0.8f, SEmote.NONE)
            if (i == 1) {
                a.play(SAnim.DUCK, 0.9f, SEmote.NONE)
                a.play(SAnim.STUMBLE, 0.9f, SEmote.NONE)
                a.play(SAnim.GETUP, 0.8f, SEmote.NONE)
            }
        }
        bowler.play(SAnim.CHEER, 1.3f, SEmote.NONE)
        fans.forEach { it.play(SAnim.CLAP, 1.2f, SEmote.NONE) }
        sh.forEach { it.play(SAnim.CHEER, 1.2f, SEmote.NONE) }
        fans.first().call { fx.burst(fans.first().x, chest(), lane, 0.9f) }
        fans.last().call { fx.screenFlash(0.02f, 0.10f, lane) }
    }

    // ───── تفاعل المستخدم ─────
    private val gestures = listOf(
        SAnim.WAVE to SEmote.NONE, SAnim.THUMBS to SEmote.CHECK, SAnim.HEART to SEmote.HEART,
        SAnim.PEACE to SEmote.SPARK, SAnim.KISS to SEmote.HEART, SAnim.SALUTE to SEmote.NONE,
        SAnim.FLEX to SEmote.STAR, SAnim.CLAP to SEmote.STAR, SAnim.CHEER to SEmote.STAR,
        SAnim.DANCE to SEmote.NOTE, SAnim.BECKON to SEmote.EXCL, SAnim.SHRUG to SEmote.QUEST,
        SAnim.BOW to SEmote.NONE, SAnim.LAUGH to SEmote.NONE,
        SAnim.TUG to SEmote.NONE, SAnim.STRUT to SEmote.NONE, SAnim.CATCH to SEmote.NONE,
        SAnim.STOMP to SEmote.NONE, SAnim.ROLL to SEmote.NONE, SAnim.TOSS to SEmote.NONE,
        SAnim.DUCK to SEmote.NONE, SAnim.MARCH to SEmote.NONE, SAnim.STRETCH to SEmote.NONE,
        SAnim.TIPTOE to SEmote.NONE, SAnim.PUSHUP to SEmote.NONE, SAnim.ROPE to SEmote.NONE,
        SAnim.PULL to SEmote.NONE, SAnim.WOBBLE to SEmote.NONE, SAnim.DUSTOFF to SEmote.NONE,
        SAnim.SCRATCH to SEmote.NONE, SAnim.KNEEL to SEmote.NONE,
        SAnim.CARTWHEEL to SEmote.NONE, SAnim.SKIP to SEmote.NONE, SAnim.CRAWL to SEmote.NONE,
        SAnim.SHIVER to SEmote.NONE, SAnim.KNOCK to SEmote.NONE, SAnim.HOIST to SEmote.NONE,
        SAnim.CLIMB to SEmote.NONE, SAnim.PEER to SEmote.NONE, SAnim.SQUAT to SEmote.NONE,
        SAnim.TWIRL to SEmote.NONE, SAnim.SNEEZE to SEmote.NONE, SAnim.BACKPEDAL to SEmote.NONE,
        SAnim.LEAP to SEmote.NONE, SAnim.HOPSCOTCH to SEmote.NONE, SAnim.TWIST to SEmote.NONE,
        SAnim.STUMBLE to SEmote.NONE, SAnim.SHOO to SEmote.NONE, SAnim.LIMBO to SEmote.NONE,
        SAnim.SWIM to SEmote.NONE, SAnim.WADE to SEmote.NONE, SAnim.HULA to SEmote.NONE,
        SAnim.LIMP to SEmote.NONE, SAnim.WINDMILL to SEmote.NONE, SAnim.SKATE to SEmote.NONE,
        SAnim.CHOP to SEmote.NONE, SAnim.SWEEP to SEmote.NONE, SAnim.PITCH to SEmote.NONE,
        SAnim.PACE to SEmote.NONE, SAnim.FLINCH to SEmote.NONE, SAnim.SITUP to SEmote.NONE,
        SAnim.ROW to SEmote.NONE, SAnim.BOWL to SEmote.NONE, SAnim.HAMMER to SEmote.NONE,
        SAnim.PANT to SEmote.NONE, SAnim.HOOK to SEmote.NONE, SAnim.CARRY to SEmote.NONE,
        SAnim.GOLF to SEmote.NONE, SAnim.SERVE to SEmote.NONE, SAnim.DIVE to SEmote.NONE,
        SAnim.SHOVEL to SEmote.NONE, SAnim.BALANCE to SEmote.NONE, SAnim.YAWN to SEmote.NONE,
        SAnim.SAW to SEmote.NONE, SAnim.CHURN to SEmote.NONE, SAnim.SNOWBALL to SEmote.NONE,
        SAnim.TIGHTROPE to SEmote.NONE, SAnim.FAN to SEmote.NONE, SAnim.DRIBBLE to SEmote.NONE,
        SAnim.JUGGLE to SEmote.NONE, SAnim.GALLOP to SEmote.NONE, SAnim.DRAG to SEmote.NONE,
        SAnim.TUCK to SEmote.NONE, SAnim.PAINT to SEmote.NONE, SAnim.BRAKE to SEmote.NONE,
        SAnim.SOW to SEmote.NONE, SAnim.CHISEL to SEmote.NONE, SAnim.SCOOP to SEmote.NONE,
        SAnim.FLAP to SEmote.NONE, SAnim.MOP to SEmote.NONE, SAnim.STIR to SEmote.NONE,
        SAnim.KNEAD to SEmote.NONE, SAnim.SHARPEN to SEmote.NONE, SAnim.SPRAY to SEmote.NONE,
        SAnim.PLANT to SEmote.NONE, SAnim.VOLLEY to SEmote.NONE, SAnim.CRANK to SEmote.NONE,
        SAnim.SHIELD to SEmote.NONE, SAnim.HOE to SEmote.NONE, SAnim.SWAT to SEmote.NONE,
        SAnim.TAPDANCE to SEmote.NONE, SAnim.BUNT to SEmote.NONE, SAnim.TIE to SEmote.NONE,
        SAnim.RAKE to SEmote.NONE, SAnim.CAST to SEmote.NONE, SAnim.WRING to SEmote.NONE,
        SAnim.POUR to SEmote.NONE, SAnim.BRUSH to SEmote.NONE, SAnim.WHIP to SEmote.NONE,
        SAnim.WEAVE to SEmote.NONE, SAnim.LADDER to SEmote.NONE, SAnim.STAKE to SEmote.NONE,
        SAnim.POLISH to SEmote.NONE, SAnim.HURDLE to SEmote.NONE, SAnim.DIAL to SEmote.NONE,
        SAnim.KNIT to SEmote.NONE, SAnim.ARCHER to SEmote.NONE, SAnim.BELLRING to SEmote.NONE,
        SAnim.SIEVE to SEmote.NONE, SAnim.SHELFWIPE to SEmote.NONE, SAnim.GLIDE to SEmote.NONE,
        SAnim.PLUCK to SEmote.NONE, SAnim.CARVE to SEmote.NONE, SAnim.STOKE to SEmote.NONE,
        SAnim.SKETCH to SEmote.NONE, SAnim.SCOUT to SEmote.NONE, SAnim.CONDUCT to SEmote.NONE,
        SAnim.PUMP to SEmote.NONE, SAnim.POTTERY to SEmote.NONE, SAnim.TAICHI to SEmote.NONE,
        SAnim.KITE to SEmote.NONE, SAnim.SQUEEGEE to SEmote.NONE, SAnim.STACK to SEmote.NONE,
        SAnim.VIOLIN to SEmote.NONE, SAnim.FENCE to SEmote.NONE, SAnim.WELD to SEmote.NONE,
        SAnim.FLAMENCO to SEmote.NONE, SAnim.DRUM to SEmote.NONE, SAnim.PADDLE to SEmote.NONE,
        SAnim.JAVELIN to SEmote.NONE, SAnim.HARP to SEmote.NONE, SAnim.MILK to SEmote.NONE,
        SAnim.SKI to SEmote.NONE, SAnim.TRUMPET to SEmote.NONE, SAnim.SHEAR to SEmote.NONE
    ) + (0 until StickMoves.COUNT).map { SAnim.values()[SAnim.M001.ordinal + it] to SEmote.NONE }

    /** إيماءات كل طباع: هوية الشخصية تظهر حتى في نقرة عابرة، ومن مكتبة الـ150 ما يناسبها. */
    private val personaGestures: Map<SPersona, List<Pair<SAnim, SEmote>>> = mapOf(
        SPersona.BRAVE to listOf(SAnim.FLEX to SEmote.STAR, SAnim.SALUTE to SEmote.NONE, SAnim.BECKON to SEmote.EXCL, SAnim.VICTORY to SEmote.STAR, SAnim.STOMP to SEmote.NONE, SAnim.M012 to SEmote.NONE, SAnim.M114 to SEmote.NONE, SAnim.HOIST to SEmote.NONE, SAnim.CARTWHEEL to SEmote.NONE, SAnim.CLIMB to SEmote.NONE, SAnim.LEAP to SEmote.NONE, SAnim.WADE to SEmote.NONE, SAnim.PITCH to SEmote.NONE, SAnim.HAMMER to SEmote.NONE, SAnim.CARRY to SEmote.NONE, SAnim.DIVE to SEmote.NONE, SAnim.SERVE to SEmote.NONE, SAnim.STOKE to SEmote.NONE, SAnim.SCOUT to SEmote.NONE),
        SPersona.SHY to listOf(SAnim.WAVE to SEmote.NONE, SAnim.BOW to SEmote.NONE, SAnim.POINT to SEmote.QUEST, SAnim.TIRED to SEmote.NONE, SAnim.DUCK to SEmote.NONE, SAnim.M061 to SEmote.NONE, SAnim.M058 to SEmote.NONE, SAnim.DUSTOFF to SEmote.NONE, SAnim.TIPTOE to SEmote.NONE, SAnim.SHIVER to SEmote.NONE, SAnim.CRAWL to SEmote.NONE, SAnim.PEER to SEmote.NONE, SAnim.BACKPEDAL to SEmote.NONE, SAnim.STUMBLE to SEmote.NONE, SAnim.LIMP to SEmote.NONE, SAnim.FLINCH to SEmote.NONE, SAnim.PANT to SEmote.NONE, SAnim.HOOK to SEmote.NONE, SAnim.YAWN to SEmote.NONE, SAnim.BALANCE to SEmote.NONE, SAnim.FAN to SEmote.NONE, SAnim.TIGHTROPE to SEmote.NONE, SAnim.SKETCH to SEmote.NONE, SAnim.PLUCK to SEmote.NONE),
        SPersona.JOVIAL to listOf(SAnim.DANCE to SEmote.NOTE, SAnim.LAUGH to SEmote.NONE, SAnim.CHEER to SEmote.STAR, SAnim.KISS to SEmote.HEART, SAnim.MARCH to SEmote.NONE, SAnim.ROLL to SEmote.NONE, SAnim.M025 to SEmote.NONE, SAnim.M035 to SEmote.NONE, SAnim.ROPE to SEmote.NONE, SAnim.PUSHUP to SEmote.NONE, SAnim.SKIP to SEmote.NONE, SAnim.CARTWHEEL to SEmote.NONE, SAnim.TWIRL to SEmote.NONE, SAnim.SNEEZE to SEmote.NONE, SAnim.HOPSCOTCH to SEmote.NONE, SAnim.HULA to SEmote.NONE, SAnim.SWIM to SEmote.NONE, SAnim.SITUP to SEmote.NONE, SAnim.ROW to SEmote.NONE, SAnim.BOWL to SEmote.NONE, SAnim.SHOVEL to SEmote.NONE, SAnim.BALANCE to SEmote.NONE, SAnim.DIVE to SEmote.NONE, SAnim.DRIBBLE to SEmote.NONE, SAnim.SNOWBALL to SEmote.NONE, SAnim.CHURN to SEmote.NONE, SAnim.CONDUCT to SEmote.NONE, SAnim.PLUCK to SEmote.NONE),
        SPersona.COOL to listOf(SAnim.PEACE to SEmote.SPARK, SAnim.SALUTE to SEmote.NONE, SAnim.THUMBS to SEmote.CHECK, SAnim.BOW to SEmote.NONE, SAnim.STRETCH to SEmote.NONE, SAnim.TOSS to SEmote.NONE, SAnim.M081 to SEmote.NONE, SAnim.M122 to SEmote.NONE, SAnim.KNEEL to SEmote.NONE, SAnim.KNOCK to SEmote.NONE, SAnim.SQUAT to SEmote.NONE, SAnim.TWIST to SEmote.NONE, SAnim.LIMBO to SEmote.NONE, SAnim.WINDMILL to SEmote.NONE, SAnim.SKATE to SEmote.NONE, SAnim.PACE to SEmote.NONE, SAnim.CARRY to SEmote.NONE, SAnim.HOOK to SEmote.NONE, SAnim.GOLF to SEmote.NONE, SAnim.SERVE to SEmote.NONE, SAnim.DRIBBLE to SEmote.NONE, SAnim.TIGHTROPE to SEmote.NONE, SAnim.SCOUT to SEmote.NONE, SAnim.CONDUCT to SEmote.NONE),
        SPersona.GRUMPY to listOf(SAnim.SHRUG to SEmote.QUEST, SAnim.FACEPALM to SEmote.NONE, SAnim.TENSE to SEmote.NONE, SAnim.STOP to SEmote.EXCL, SAnim.M052 to SEmote.NONE, SAnim.M055 to SEmote.NONE, SAnim.SCRATCH to SEmote.NONE, SAnim.PULL to SEmote.NONE, SAnim.HOIST to SEmote.NONE, SAnim.SHIVER to SEmote.NONE, SAnim.SNEEZE to SEmote.NONE, SAnim.SHOO to SEmote.NONE, SAnim.WADE to SEmote.NONE, SAnim.CHOP to SEmote.NONE, SAnim.SWEEP to SEmote.NONE, SAnim.HAMMER to SEmote.NONE, SAnim.PANT to SEmote.NONE, SAnim.YAWN to SEmote.NONE, SAnim.SHOVEL to SEmote.NONE, SAnim.SAW to SEmote.NONE, SAnim.CHURN to SEmote.NONE, SAnim.CARVE to SEmote.NONE, SAnim.STOKE to SEmote.NONE)
    ).mapValues { (_, g) -> g + listOf(
        SAnim.JUGGLE to SEmote.NONE, SAnim.GALLOP to SEmote.NONE, SAnim.DRAG to SEmote.NONE,
        SAnim.TUCK to SEmote.NONE, SAnim.PAINT to SEmote.NONE, SAnim.BRAKE to SEmote.NONE,
        SAnim.SOW to SEmote.NONE, SAnim.CHISEL to SEmote.NONE, SAnim.SCOOP to SEmote.NONE,
        SAnim.FLAP to SEmote.NONE, SAnim.MOP to SEmote.NONE, SAnim.STIR to SEmote.NONE,
        SAnim.KNEAD to SEmote.NONE, SAnim.SHARPEN to SEmote.NONE, SAnim.SPRAY to SEmote.NONE,
        SAnim.PLANT to SEmote.NONE, SAnim.VOLLEY to SEmote.NONE, SAnim.CRANK to SEmote.NONE,
        SAnim.SHIELD to SEmote.NONE, SAnim.HOE to SEmote.NONE, SAnim.SWAT to SEmote.NONE,
        SAnim.TAPDANCE to SEmote.NONE, SAnim.BUNT to SEmote.NONE, SAnim.TIE to SEmote.NONE,
        SAnim.RAKE to SEmote.NONE, SAnim.CAST to SEmote.NONE, SAnim.WRING to SEmote.NONE,
        SAnim.POUR to SEmote.NONE, SAnim.BRUSH to SEmote.NONE, SAnim.WHIP to SEmote.NONE,
        SAnim.WEAVE to SEmote.NONE, SAnim.LADDER to SEmote.NONE, SAnim.STAKE to SEmote.NONE,
        SAnim.POLISH to SEmote.NONE, SAnim.HURDLE to SEmote.NONE, SAnim.DIAL to SEmote.NONE,
        SAnim.KNIT to SEmote.NONE, SAnim.ARCHER to SEmote.NONE, SAnim.BELLRING to SEmote.NONE,
        SAnim.SIEVE to SEmote.NONE, SAnim.SHELFWIPE to SEmote.NONE, SAnim.GLIDE to SEmote.NONE,
        SAnim.PUMP to SEmote.NONE, SAnim.POTTERY to SEmote.NONE, SAnim.TAICHI to SEmote.NONE,
        SAnim.KITE to SEmote.NONE, SAnim.SQUEEGEE to SEmote.NONE, SAnim.STACK to SEmote.NONE,
        SAnim.VIOLIN to SEmote.NONE, SAnim.FENCE to SEmote.NONE, SAnim.WELD to SEmote.NONE,
        SAnim.FLAMENCO to SEmote.NONE, SAnim.DRUM to SEmote.NONE, SAnim.PADDLE to SEmote.NONE,
        SAnim.JAVELIN to SEmote.NONE, SAnim.HARP to SEmote.NONE, SAnim.MILK to SEmote.NONE,
        SAnim.SKI to SEmote.NONE, SAnim.TRUMPET to SEmote.NONE, SAnim.SHEAR to SEmote.NONE) }

    /** نقرة على شخصية: تحيّيك بإشارة موجّهة إليك بحسب طباعه، وجار يلتفت إليها. */
    fun onTap(i: Int) {
        reset(); gap = 2.5f
        val a = actors[i]
        val (g, e) = (personaGestures[a.persona] ?: gestures).random()
        a.play(g, 2.4f, e)
        val lib = g.ordinal - SAnim.M001.ordinal
        when {
            lib >= 0 && lib % 5 == 4 -> fx.swirl(a.x, chest(), a.color.argb, 1.1f)
            lib >= 0 && lib % 5 == 3 -> { fx.dustCloud(a.x, 0.9f); fx.shockwave(a.x, chest(), 0.7f, a.color.argb) }
            lib >= 0 -> fx.dustCloud(a.x, 0.45f, a.color.argb)
            else -> fx.dustCloud(a.x, 0.35f)
        }
        val nb = actors.filter { it !== a }.minByOrNull { abs(it.x - a.x) }!!
        nb.face(a.x); nb.wait(0.3f); nb.play(if (rnd.nextBoolean()) SAnim.CLAP else SAnim.POINT, 1.8f, SEmote.EXCL)
    }

    /** نقرتان: الكل يتجمع ويحتفل. */
    fun onDoubleTap(i: Int) {
        reset(); gap = 3f
        val spots = gatherSpots(5)
        val order = actors.sortedBy { it.x }
        order.forEachIndexed { k, a -> a.go(spots[k], run = true); a.face(cx); a.sync("dt", 5) }
        actors.forEach { it.play(SAnim.CHEER, 2.8f, SEmote.STAR) }
        actors.forEachIndexed { k, a -> a.play(if (k % 2 == 0) SAnim.JUMP else SAnim.DANCE, 1.6f, SEmote.HEART) }
        fx.burst(cx, chest(), gold, 1.2f); fx.screenFlash(0.08f, 0.3f, gold)
    }

    fun onPickUp(i: Int) {
        reset(); gap = 4f
        val a = actors[i]
        a.dragging = true
        for (o in actors) if (o !== a) {
            o.face(a.x); o.play(SAnim.SCARED, 1.2f, SEmote.EXCL)
            o.play(if (o.id % 2 == 0) SAnim.POINT else SAnim.LAUGH, 6f, if (o.id % 2 == 0) SEmote.QUEST else SEmote.NONE)
        }
    }

    /** يُرسل كل فريم أثناء السحب لتتابعه العيون. */
    fun dragMoved(i: Int, x: Float) {
        val a = actors[i]; a.x = x.coerceIn(lo() - 10f * density, hi() + 10f * density)
        for (o in actors) if (o !== a) o.facing = if (a.x > o.x) 1 else -1
    }

    /** غولف: ثلاثة يضربون الكرة كلٌّ إلى هدفه، وحامل الحقيبة يصفّق، والمتفرّج يتفزّع ثم يتثاءب. */
    private fun sceneGolf(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val golfers = order.take(3)
        val caddie = order[3]
        val fan = order[4]
        val grass = Color.parseColor("#66BB6A")
        // كل موضع محسوب مقدماً: لا نقرأ x متحركاً لبناء الخطوات
        val tees = listOf(cx - 150f * density, cx - 60f * density, cx + 30f * density).map { clampX(it) }
        golfers.forEachIndexed { i, a -> a.go(tees[i]); a.face(tees[i] + 130f * density) }
        val bag = clampX(tees.last() + 110f * density)
        caddie.go(bag); caddie.face(tees.last())
        fan.go(clampX(bag + 100f * density)); fan.face(tees.first())
        sh.forEach { it.wait(0.2f) }
        golfers.forEachIndexed { i, a ->
            a.wait(0.42f * i)
            a.play(SAnim.GOLF, 1.9f)
            a.call {
                fx.dustCloud(a.x + 32f * density, 0.55f, grass)
                fx.impact(a.x + 44f * density, chest() * 0.18f, 1f, 0.35f, grass)
            }
            a.wait(1.05f)
            a.play(SAnim.PEER, 0.9f)
        }
        caddie.play(SAnim.CARRY, 1.4f)
        caddie.wait(0.5f)
        caddie.play(SAnim.CLAP, 0.9f)
        fan.wait(0.5f); fan.play(SAnim.FLINCH, 0.6f)
        fan.wait(0.65f); fan.play(SAnim.FLINCH, 0.6f)
        caddie.wait(0.5f)
        golfers.forEach { it.play(SAnim.CLAP, 1.3f) }
        caddie.play(SAnim.CHEER, 1.3f)
        fan.play(SAnim.YAWN, 1.9f)
        fan.call { fx.dustCloud(fan.x, 0.3f) }
        golfers.first().call { fx.rays(tees.first(), chest(), gold, 0.9f); fx.screenFlash(0.02f, 0.08f, gold) }
    }

    /** إرسال تنس: لاعب يرسل والكرة تشقّ الملعب فيتفزّع الجمهور ثم يهلّل، والمدرب يشير ويصفّق. */
    private fun sceneServe(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val server = order[0]
        val coach = order[1]
        val fans = order.drop(2)
        val court = Color.parseColor("#8BC34A")
        val ball = Color.parseColor("#F5F5F5")
        val sx = clampX(cx - 200f * density)
        server.go(sx); server.face(cx + 220f * density)
        coach.go(clampX(sx + 110f * density)); coach.face(sx)
        val spots = fans.indices.map { clampX(cx + 40f * density + it * 100f * density) }
        fans.forEachIndexed { i, a -> a.go(spots[i]); a.face(sx) }
        sh.forEach { it.wait(0.2f) }
        coach.play(SAnim.POINT, 1.2f)
        server.play(SAnim.SERVE, 2.0f)
        server.call { fx.speedLines(sx + 26f * density, chest() * 0.95f, 1f) }
        server.call { fx.beam(sx + 20f * density, chest() * 0.95f, 1f, 340f * density, ball, 0.5f) }
        server.call { fx.dustCloud(sx + 8f * density, 0.35f, court) }
        fans.forEachIndexed { i, a -> a.wait(0.16f * i); a.play(SAnim.PEER, 0.8f) }
        fans.forEach { it.play(SAnim.FLINCH, 0.7f) }
        fans.forEach { it.play(SAnim.DUCK, 0.6f) }
        server.wait(0.4f)
        fans.forEach { it.play(SAnim.GETUP, 0.6f) }
        fans.forEach { it.play(SAnim.CLAP, 1.4f) }
        server.play(SAnim.CHEER, 1.4f)
        coach.play(SAnim.CLAP, 1.4f)
        fans.first().call { fx.burst(spots.first(), chest(), gold, 0.9f) }
        server.call { fx.screenFlash(0.02f, 0.08f, gold) }
    }

    /** غطسة: واحد يتسلّق الصخرة ويغطس، واثنان يسبحان، والثالث يخوض، والرابع يشير ثم يهلّل. */
    private fun sceneDive(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val diver = order[0]
        val watcher = order[1]
        val swimA = order[2]
        val swimB = order[3]
        val wader = order[4]
        val water = Color.parseColor("#4FC3F7")
        val rock = clampX(cx - 190f * density)
        val wet = listOf(clampX(cx + 10f * density), clampX(cx + 130f * density))
        diver.go(rock); diver.face(cx + 160f * density)
        watcher.go(clampX(rock + 90f * density)); watcher.face(cx + 120f * density)
        swimA.go(wet[0]); swimA.face(cx + 320f * density)
        swimB.go(wet[1]); swimB.face(cx + 320f * density)
        wader.go(clampX(cx + 250f * density)); wader.face(rock)
        // نقطة الهبوط محسوبة مقدماً، فيقع رشاش الماء في مكانه لا في موضعٍ قديم
        val splashAt = clampX(rock + 44f * density)
        sh.forEach { it.wait(0.2f) }
        watcher.play(SAnim.POINT, 1.2f)
        diver.play(SAnim.CLIMB, 1.3f)
        diver.call { fx.dustCloud(rock, 0.3f) }
        diver.play(SAnim.CROUCH, 0.7f)
        diver.play(SAnim.DIVE, 1.8f)
        diver.call {
            fx.splash(splashAt, 0.9f, water)
            fx.groundWave(splashAt, 120f * density, water)
        }
        swimA.play(SAnim.SWIM, 2.2f)
        swimB.play(SAnim.SWIM, 2.2f)
        swimA.call { fx.splash(swimA.x, 0.5f, water) }
        swimB.call { fx.splash(swimB.x, 0.5f, water) }
        wader.play(SAnim.WADE, 2.0f)
        wader.call { fx.groundWave(wader.x, 80f * density, water) }
        watcher.play(SAnim.CHEER, 1.4f)
        diver.wait(0.9f)
        diver.play(SAnim.SWIM, 1.8f)
        diver.call { fx.splash(diver.x, 0.6f, water) }
        sh.forEach { it.play(SAnim.CHEER, 1.4f) }
        watcher.call { fx.rays(splashAt, chest(), water, 1.0f); fx.screenFlash(0.03f, 0.09f, water) }
    }

    /** منشرة: اثنان ينشران الخشب بازدواج، وحامل الألواح، ومن يروّح عن نفسه، ومن انتهك من التعب. */
    private fun sceneSawmill(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val sawA = order[0]
        val sawB = order[1]
        val carrier = order[2]
        val fan = order[3]
        val tired = order[4]
        val wood = Color.parseColor("#D7B899")
        val ax = clampX(cx - 200f * density)
        val bx = clampX(cx - 104f * density)
        val carryX = clampX(cx - 4f * density)
        val fanX = clampX(cx + 96f * density)
        val tiredX = clampX(cx + 196f * density)
        sawA.go(ax); sawA.face(bx)
        sawB.go(bx); sawB.face(bx + 120f * density)
        carrier.go(carryX); carrier.face(ax)
        fan.go(fanX); fan.face(ax)
        tired.go(tiredX); tired.face(ax)
        sh.forEach { it.wait(0.24f) }
        // مواضع النشارة من نقاط ثابتة محسوبة قبل الحركة لا من x لحظة البناء
        sawA.sync("saw", 2); sawB.sync("saw", 2)
        sawA.play(SAnim.SAW, 2.3f, SEmote.NONE)
        sawB.play(SAnim.SAW, 2.3f, SEmote.NONE)
        sawA.call { fx.dustCloud(ax + 30f * density, 0.45f, wood) }
        sawB.call { fx.dustCloud(bx + 30f * density, 0.45f, wood) }
        carrier.play(SAnim.CARRY, 1.6f, SEmote.NONE)
        carrier.call { fx.dustCloud(carryX, 0.5f, wood) }
        fan.play(SAnim.FAN, 2.0f, SEmote.NONE)
        tired.play(SAnim.PANT, 1.8f, SEmote.NONE)
        sawA.play(SAnim.SAW, 1.4f, SEmote.NONE)
        sawB.play(SAnim.SAW, 1.4f, SEmote.NONE)
        tired.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
        sawA.call { fx.rays(bx + 20f * density, chest(), gold, 1.0f); fx.screenFlash(0.02f, 0.08f, gold) }
    }

    /** كرة ثلج: ثلاثة يقذفون معاً، والاثنان المقابلان ينحنيان ويتفاديان، ثم يضحك الجميع. */
    private fun sceneSnowball(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val throwers = order.take(3)
        val duck = order[3]
        val hit = order[4]
        val snow = Color.parseColor("#E1F5FE")
        val throwSpots = listOf(
            clampX(cx - 220f * density),
            clampX(cx - 130f * density),
            clampX(cx - 40f * density)
        )
        val duckX = clampX(cx + 110f * density)
        val hitX = clampX(cx + 210f * density)
        placeByOrder(throwers, throwSpots, cx + 260f * density)
        duck.go(duckX); duck.face(cx - 300f * density)
        hit.go(hitX); hit.face(cx - 300f * density)
        sh.forEach { it.wait(0.26f) }
        throwers.forEachIndexed { i, a ->
            a.play(SAnim.SNOWBALL, 2.2f, SEmote.NONE)
            // نقطة الانفجار فوق المدافع مباشرة، محسوبة مسبقاً
            a.call { fx.burst(duckX + 14f * density, chest() * 1.1f, snow, 0.8f) }
            a.call { fx.dustCloud(duckX + 10f * density, 0.4f, snow) }
        }
        duck.play(SAnim.DUCK, 0.9f, SEmote.NONE)
        hit.play(SAnim.FLINCH, 0.8f, SEmote.NONE)
        hit.call { fx.screenFlash(0.03f, 0.09f, snow); fx.groundWave(hitX, 60f * density, snow) }
        hit.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        duck.play(SAnim.GETUP, 0.6f, SEmote.NONE)
        throwers.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
        duck.play(SAnim.LAUGH, 1.6f, SEmote.NONE)
        hit.play(SAnim.LAUGH, 1.6f, SEmote.NONE)
        throwers.first().call { fx.rays(cx, chest(), snow, 1.0f); fx.screenFlash(0.02f, 0.08f, gold) }
    }

    /** ساحة ألعاب: واحد ينطط كرة، وواحد يمشي على حافة منخفضة، وثلاثة يتفرجون ويصفقون. */
    private fun scenePlayground(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val dribbler = order[0]
        val walker = order[1]
        val watchers = order.drop(2)
        val court = Color.parseColor("#FFB74D")
        val dx = clampX(cx - 200f * density)
        // المتفرجون يُرصّون من الحافة اليمنى إلى الداخل، فلا تتلاصق شخصيتان عند حدّ الشاشة
        val gap = if (sp * 1.6f > 64f * density) sp * 1.6f else 64f * density
        val wx = clampX(hi() - gap * 2.6f - 96f * density)
        dribbler.go(dx); dribbler.face(wx)
        walker.go(wx); walker.face(wx + 120f * density)
        val spots = watchers.indices.map { clampX(hi() - gap * (2 - it)) }
        placeByOrder(watchers, spots, wx)
        sh.forEach { it.wait(0.24f) }
        dribbler.play(SAnim.DRIBBLE, 2.4f, SEmote.NONE)
        dribbler.call { fx.dustCloud(dx + 16f * density, 0.3f, court) }
        walker.play(SAnim.TIGHTROPE, 2.6f, SEmote.NONE)
        watchers.forEachIndexed { i, a ->
            a.wait(0.14f * i)
            a.play(SAnim.PEER, 1.0f, SEmote.NONE)
        }
        watchers.forEach { it.play(SAnim.CLAP, 1.4f, SEmote.NONE) }
        dribbler.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        walker.play(SAnim.BALANCE, 1.2f, SEmote.NONE)
        watchers.first().call { fx.rays(wx, chest(), gold, 1.0f) }
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
    }

    /** قافلة: اثنان يشدّان حملاً ثقيلاً إلى الخلف، وحامل يسير بينهما، ودليل يتقدم، ومتعبٌ يتلهّف في المؤخرة. */
    private fun sceneCaravan(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val dragA = order[0]; val dragB = order[1]; val porter = order[2]
        val straggler = order[3]; val guide = order[4]
        val dust = Color.parseColor("#D7C4A3")
        val spots = listOf(
            clampX(cx - 250f * density), clampX(cx - 140f * density), clampX(cx - 20f * density),
            clampX(cx + 90f * density), clampX(cx + 195f * density)
        )
        placeByOrder(order, spots, cx + 420f * density)
        sh.forEach { it.wait(0.24f) }
        guide.play(SAnim.POINT, 1.1f, SEmote.NONE)
        porter.play(SAnim.CARRY, 2.4f, SEmote.NONE)
        porter.call { fx.dustCloud(clampX(cx - 20f * density), 0.35f, dust) }
        dragA.play(SAnim.DRAG, 2.4f, SEmote.NONE)
        dragB.play(SAnim.DRAG, 2.4f, SEmote.NONE)
        dragB.call { fx.groundWave(clampX(cx - 140f * density), 70f * density, dust) }
        straggler.play(SAnim.PANT, 1.8f, SEmote.NONE)
        straggler.call { fx.dustCloud(clampX(cx - 250f * density + 16f * density), 0.3f, dust) }
        guide.play(SAnim.WAVE, 1.2f, SEmote.NONE)
        porter.play(SAnim.HOIST, 0.9f, SEmote.NONE)      // يرفع الحمل على كتفه
        dragA.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        dragB.play(SAnim.STRETCH, 1.2f, SEmote.NONE)
        straggler.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        guide.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
    }

    /** جدارية: اثنان يدهنان الجدار بضربات فرشاة طويلة، وواحد يخلط الدهان راكعاً، واثنان يبتعدان ليتأملا ثم يصفقان. */
    private fun sceneMural(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val painterA = order[0]; val painterB = order[1]; val mixer = order[2]
        val admirer = order[3]; val clapper = order[4]
        val pink = Color.parseColor("#EC407A"); val blue = Color.parseColor("#42A5F5")
        val spots = listOf(
            clampX(cx - 200f * density), clampX(cx - 96f * density), clampX(cx + 16f * density),
            clampX(cx + 150f * density), clampX(cx + 250f * density)
        )
        placeByOrder(order, spots, cx - 420f * density)      // الجميع يواجه الجدار على اليسار
        val wallX = clampX(cx - 300f * density)
        sh.forEach { it.wait(0.24f) }
        painterA.play(SAnim.PAINT, 2.4f, SEmote.NONE)
        painterA.call { fx.burst(wallX, chest() * 1.3f, pink, 0.6f) }
        painterB.play(SAnim.PAINT, 2.4f, SEmote.NONE)
        painterB.call { fx.burst(wallX, chest() * 1.05f, blue, 0.6f) }
        mixer.play(SAnim.KNEEL, 2.2f, SEmote.NONE)
        mixer.call { fx.dustCloud(clampX(cx + 16f * density), 0.25f, blue) }
        admirer.play(SAnim.PEER, 1.0f, SEmote.NONE)
        clapper.play(SAnim.PEER, 1.0f, SEmote.NONE)
        painterA.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        painterB.play(SAnim.STRETCH, 1.0f, SEmote.NONE)
        admirer.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        admirer.call { fx.rays(wallX + 40f * density, chest() * 1.2f, pink, 1.0f) }
        clapper.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        mixer.play(SAnim.GETUP, 0.7f, SEmote.NONE)
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
    }

    /** استعراض مهارات: عدّاء يفرمل بحرارة، وبهلوان يقفز قفزة مضمومة، ولاعب ينطط كرة بركبته، وجمهور يصفق. */
    private fun sceneStunts(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val skidder = order[0]; val tumbler = order[1]; val juggler = order[2]
        val watchers = order.drop(3)
        val floor = Color.parseColor("#FFCC80")
        val skidX = clampX(cx - 190f * density)
        val tumbleX = clampX(cx - 20f * density)
        val juggleX = clampX(cx + 120f * density)
        // المتفرجان يُرصّان من الحافة اليمنى إلى الداخل كي لا يتلاصقا
        val gapW = if (sp * 1.6f > 64f * density) sp * 1.6f else 64f * density
        val wSpots = listOf(clampX(hi() - gapW * 1.6f), clampX(hi() - gapW * 0.6f))
        skidder.go(skidX, run = true); skidder.face(tumbleX)
        tumbler.go(tumbleX); tumbler.face(skidX)
        juggler.go(juggleX); juggler.face(skidX)
        placeByOrder(watchers, wSpots, cx - 260f * density)
        sh.forEach { it.wait(0.24f) }
        skidder.play(SAnim.BRAKE, 1.5f, SEmote.NONE)
        skidder.call { fx.dustCloud(skidX + 18f * density, 0.6f, floor) }
        tumbler.play(SAnim.TUCK, 2.1f, SEmote.NONE)
        tumbler.call { fx.groundWave(tumbleX + 10f * density, 60f * density, floor) }
        juggler.play(SAnim.JUGGLE, 2.2f, SEmote.NONE)
        juggler.call { fx.burst(juggleX + 12f * density, chest() * 0.7f, floor, 0.5f) }
        watchers.forEachIndexed { i, a -> a.wait(0.12f * i); a.play(SAnim.PEER, 0.9f, SEmote.NONE) }
        watchers.forEach { it.play(SAnim.CLAP, 1.4f, SEmote.NONE) }
        tumbler.play(SAnim.BALANCE, 1.2f, SEmote.NONE)
        juggler.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        skidder.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        sh.first().call { fx.rays(cx, chest(), gold, 1.0f) }
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
    }

    /** مقلع حجر: نحّاتان ينقران على كتلة صخرية، عامل يلتقط شظية من الأرض، حامل ينقل الحجر، ومفتّش يفحص ثم يصفق. */
    private fun sceneQuarry(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val chiselA = order[0]; val chiselB = order[1]; val scooper = order[2]
        val porter = order[3]; val boss = order[4]
        val stone = Color.parseColor("#B0BEC5"); val sand = Color.parseColor("#D7CCC8")
        val blockX = clampX(cx - 130f * density)
        chiselA.go(clampX(cx - 250f * density)); chiselA.face(blockX)
        chiselB.go(clampX(cx - 30f * density)); chiselB.face(blockX)
        scooper.go(clampX(cx + 70f * density)); scooper.face(blockX)
        porter.go(clampX(cx + 165f * density)); porter.face(blockX)
        boss.go(clampX(cx + 255f * density)); boss.face(blockX)
        sh.forEach { it.wait(0.24f) }
        chiselA.play(SAnim.CHISEL, 2.2f, SEmote.NONE)
        chiselA.call { fx.burst(blockX, chest() * 0.75f, stone, 0.45f) }
        chiselB.wait(0.35f)
        chiselB.play(SAnim.CHISEL, 2.2f, SEmote.NONE)
        chiselB.call { fx.burst(blockX + 6f * density, chest() * 0.55f, sand, 0.4f) }
        scooper.play(SAnim.SCOOP, 2.0f, SEmote.NONE)
        scooper.call { fx.dustCloud(clampX(scooper.x + 14f * density), 0.3f, sand) }
        porter.play(SAnim.CARRY, 2.3f, SEmote.NONE)
        boss.play(SAnim.PEER, 1.1f, SEmote.NONE)
        porter.call { fx.groundWave(clampX(porter.x - 30f * density), 50f * density, sand) }
        chiselA.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        chiselB.play(SAnim.STRETCH, 1.0f, SEmote.NONE)
        porter.play(SAnim.HOIST, 0.9f, SEmote.NONE)      // يرفع الشظية على كتفه
        scooper.play(SAnim.THUMBS, 1.1f, SEmote.NONE)    // يُري ما التقطه
        boss.play(SAnim.THUMBS, 1.1f, SEmote.NONE)
        boss.call { fx.rays(blockX, chest(), gold, 0.9f) }
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
    }

    /** حقل بذر: فلّاح ينثر الحبّ سائراً، وآخر يجرّف التراب، وثالث يرفرف بيديه ليطرد الطيور، وحامل كيس، ومتعب يلهث. */
    private fun sceneField(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val sower = order[0]; val raker = order[1]; val scarer = order[2]
        val porter = order[3]; val tired = order[4]
        val soil = Color.parseColor("#8D6E63"); val seed = Color.parseColor("#C5E1A5")
        val rakerX = clampX(cx - 110f * density)
        val scarerX = clampX(cx + 40f * density)
        sower.go(clampX(cx - 240f * density)); sower.face(cx)
        raker.go(rakerX); raker.face(rakerX - 60f * density)
        scarer.go(scarerX); scarer.face(scarerX + 60f * density)
        porter.go(clampX(cx + 150f * density)); porter.face(cx)
        tired.go(clampX(cx + 250f * density)); tired.face(cx)
        sh.forEach { it.wait(0.24f) }
        sower.play(SAnim.SOW, 2.4f, SEmote.NONE)
        sower.call { fx.dustCloud(clampX(sower.x + 26f * density), 0.3f, seed) }
        raker.play(SAnim.SWEEP, 2.2f, SEmote.NONE)
        raker.call { fx.groundWave(rakerX - 40f * density, 60f * density, soil) }
        scarer.play(SAnim.FLAP, 2.4f, SEmote.NONE)
        scarer.call { fx.gust(scarerX + 20f * density, chest() * 1.2f, 1f, 1.2f) }
        porter.play(SAnim.CARRY, 2.2f, SEmote.NONE)
        tired.play(SAnim.PANT, 1.8f, SEmote.NONE)
        tired.call { fx.dustCloud(clampX(tired.x), 0.25f, soil) }
        sower.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        raker.play(SAnim.STRETCH, 1.0f, SEmote.NONE)
        scarer.play(SAnim.THUMBS, 1.1f, SEmote.NONE)
        porter.play(SAnim.HOIST, 0.9f, SEmote.NONE)
        tired.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        raker.call { fx.rays(cx, chest(), gold, 0.9f) }
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
    }

    /** مطبخ: طبّاخ يحرّك القدر، عامل يمسح الأرض، مساعد يلتقط مغرفة ساقطة، حامل للصحون، ومفتّش يصفق. */
    private fun sceneKitchen(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val cook = order[0]; val mopper = order[1]; val helper = order[2]
        val porter = order[3]; val boss = order[4]
        val pot = Color.parseColor("#EF6C00"); val water = Color.parseColor("#81D4FA")
        val potX = clampX(cx - 170f * density)
        cook.go(clampX(cx - 235f * density)); cook.face(potX)
        mopper.go(clampX(cx - 55f * density)); mopper.face(potX)
        helper.go(clampX(cx + 55f * density)); helper.face(potX)
        porter.go(clampX(cx + 150f * density)); porter.face(potX)
        boss.go(clampX(cx + 245f * density)); boss.face(potX)
        sh.forEach { it.wait(0.24f) }
        cook.play(SAnim.STIR, 2.4f, SEmote.NONE)
        cook.call { fx.gust(potX, chest() * 1.1f, 1f, 0.7f) }   // بخارٌ يعلو من القدر
        mopper.play(SAnim.MOP, 2.4f, SEmote.NONE)
        mopper.call { fx.groundWave(clampX(mopper.x - 10f * density), 55f * density, water) }
        helper.play(SAnim.SCOOP, 2.0f, SEmote.NONE)
        helper.call { fx.dustCloud(clampX(helper.x + 12f * density), 0.3f, pot) }
        porter.play(SAnim.CARRY, 2.2f, SEmote.NONE)
        boss.play(SAnim.PEER, 1.0f, SEmote.NONE)
        cook.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        mopper.play(SAnim.STRETCH, 1.0f, SEmote.NONE)
        helper.play(SAnim.THUMBS, 1.1f, SEmote.NONE)         // وجد المغرفة
        porter.play(SAnim.HOIST, 0.9f, SEmote.NONE)
        boss.play(SAnim.CLAP, 1.3f, SEmote.NONE)
        boss.call { fx.rays(potX + 20f * density, chest() * 1.1f, gold, 0.9f) }
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
    }

    /** مخبز: خبّازان يعجنان على طاولة واحدة، وحامل صينية، ومفتّش يتطلّع، وطفل يقف على أطراف قدميه. */
    private fun sceneBakery(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val bakerA = order[0]; val bakerB = order[1]; val porter = order[2]
        val boss = order[3]; val kid = order[4]
        val dough = Color.parseColor("#FFF3E0"); val flour = Color.parseColor("#FAFAFA")
        val tableX = clampX(cx - 125f * density)
        bakerA.go(clampX(cx - 215f * density)); bakerA.face(tableX)
        bakerB.go(clampX(cx - 45f * density)); bakerB.face(tableX)
        porter.go(clampX(cx + 65f * density)); porter.face(tableX)
        boss.go(clampX(cx + 165f * density)); boss.face(tableX)
        kid.go(clampX(cx + 255f * density)); kid.face(tableX)
        sh.forEach { it.wait(0.24f) }
        bakerA.play(SAnim.KNEAD, 2.6f, SEmote.NONE)
        bakerA.call { fx.dustCloud(clampX(bakerA.x + 22f * density), 0.3f, flour) }
        bakerB.play(SAnim.KNEAD, 2.6f, SEmote.NONE)
        bakerB.call { fx.dustCloud(clampX(bakerB.x + 22f * density), 0.28f, dough) }
        porter.play(SAnim.CARRY, 2.4f, SEmote.NONE)
        boss.play(SAnim.PEER, 1.0f, SEmote.NONE)
        kid.play(SAnim.TIPTOE, 1.5f, SEmote.NONE)
        bakerA.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        bakerB.play(SAnim.STRETCH, 1.0f, SEmote.NONE)
        porter.play(SAnim.HOIST, 0.9f, SEmote.NONE)       // يرفع الصينية فوق رأسه
        boss.call { fx.rays(tableX + 18f * density, chest() * 1.05f, gold, 0.9f) }
        kid.play(SAnim.CLAP, 1.2f, SEmote.NONE)
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
    }

    /** ورشة: حادٌّ يشحذ على المسنّ، ودهّان يرشّ اللوح، وحدّاد يطرق، ومفتّش ينظر، وعامل ينفض الغبار. */
    private fun sceneWorkshop(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val sharp = order[0]; val painter = order[1]; val smith = order[2]
        val boss = order[3]; val hand = order[4]
        val sparks = Color.parseColor("#FFB300"); val paint = Color.parseColor("#4FC3F7")
        val stoneX = clampX(cx - 160f * density)
        val boardX = clampX(cx + 35f * density)
        val anvilX = clampX(cx + 150f * density)
        sharp.go(clampX(cx - 245f * density)); sharp.face(stoneX)
        painter.go(clampX(cx - 55f * density)); painter.face(boardX)
        smith.go(clampX(cx + 105f * density)); smith.face(anvilX)
        boss.go(clampX(cx + 170f * density)); boss.face(boardX)
        hand.go(clampX(cx + 240f * density)); hand.face(cx)
        sh.forEach { it.wait(0.24f) }
        sharp.play(SAnim.SHARPEN, 2.6f, SEmote.NONE)
        sharp.call { fx.slash(stoneX, chest() * 0.55f, 1f, 34f * density, -20f, 30f, sparks) }
        painter.play(SAnim.SPRAY, 2.4f, SEmote.NONE)
        painter.call { fx.dustCloud(boardX, 0.34f, paint) }
        smith.play(SAnim.HAMMER, 2.2f, SEmote.NONE)        // يدقّ على السندان
        smith.call { fx.impact(anvilX, chest() * 0.75f, 1f, 0.7f, sparks) }
        boss.play(SAnim.PEER, 1.0f, SEmote.NONE)
        hand.play(SAnim.PANT, 1.6f, SEmote.NONE)
        sharp.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        painter.play(SAnim.STRETCH, 1.0f, SEmote.NONE)
        smith.play(SAnim.THUMBS, 1.1f, SEmote.NONE)
        hand.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        boss.play(SAnim.CLAP, 1.3f, SEmote.NONE)
        boss.call { fx.rays(boardX, chest() * 1.1f, gold, 0.9f) }
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
    }

    /** حديقة: غارسٌ يغرس الشتلة، ورجلٌ يدير بكرة البئر، وحامل دلواً، ولاقطٌ من الأرض، ومتفرّج يهتف. */
    private fun sceneGarden(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val planter = order[0]; val cranker = order[1]; val porter = order[2]
        val scooper = order[3]; val fan = order[4]
        val soil = Color.parseColor("#6D4C41"); val water = Color.parseColor("#4FC3F7")
        val bedX = clampX(cx - 200f * density)
        val wellX = clampX(cx - 30f * density)
        planter.go(clampX(cx - 260f * density)); planter.face(bedX)
        cranker.go(clampX(cx - 110f * density)); cranker.face(wellX)
        porter.go(clampX(cx + 60f * density)); porter.face(wellX)
        scooper.go(clampX(cx + 160f * density)); scooper.face(bedX)
        fan.go(clampX(cx + 255f * density)); fan.face(bedX)
        sh.forEach { it.wait(0.24f) }
        planter.play(SAnim.PLANT, 2.6f, SEmote.NONE)
        planter.call { fx.dustCloud(bedX, 0.3f, soil) }
        cranker.play(SAnim.CRANK, 2.6f, SEmote.NONE)
        cranker.call { fx.groundWave(clampX(cranker.x + 26f * density), 42f * density, water) }
        porter.play(SAnim.CARRY, 2.4f, SEmote.NONE)
        scooper.play(SAnim.SCOOP, 2.0f, SEmote.NONE)
        scooper.call { fx.dustCloud(clampX(scooper.x + 14f * density), 0.26f, soil) }
        fan.play(SAnim.CHEER, 1.5f, SEmote.NONE)
        planter.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        cranker.play(SAnim.STRETCH, 1.0f, SEmote.NONE)
        porter.play(SAnim.HOIST, 0.9f, SEmote.NONE)
        scooper.play(SAnim.THUMBS, 1.1f, SEmote.NONE)
        cranker.call { fx.rays(wellX, chest() * 1.05f, gold, 0.9f) }
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
    }

    /** ملعب طائرة: لاعبان يضربان فوق الشبكة، وخادم يرسل، ومتفرّجان يتفزّعان ثم يصفّقان. */
    private fun sceneCourt(sh: List<StickActor>) {
        val order = sh.sortedBy { it.x }
        val left = order[0]; val right = order[1]; val server = order[2]
        val fanA = order[3]; val fanB = order[4]
        val ball = Color.parseColor("#FFD54F")
        val netX = clampX(cx)
        val serveX = clampX(cx - 200f * density)
        left.go(clampX(cx - 120f * density)); left.face(netX)
        right.go(clampX(cx + 80f * density)); right.face(netX)
        server.go(serveX); server.face(netX)
        fanA.go(clampX(cx + 160f * density)); fanA.face(netX)
        fanB.go(clampX(cx + 205f * density)); fanB.face(netX)
        sh.forEach { it.wait(0.22f) }
        server.play(SAnim.SERVE, 1.8f, SEmote.NONE)
        server.call { fx.dustCloud(clampX(server.x + 20f * density), 0.22f, ball) }
        left.play(SAnim.VOLLEY, 2.2f, SEmote.NONE)
        left.call { fx.shockwave(clampX(left.x + 18f * density), chest() * 1.5f, 0.8f, ball) }
        right.play(SAnim.VOLLEY, 2.2f, SEmote.NONE)
        right.call { fx.impact(clampX(right.x - 16f * density), chest() * 1.5f, -1f, 0.8f, ball) }
        fanA.play(SAnim.DUCK, 1.0f, SEmote.NONE)
        fanB.play(SAnim.CLAP, 1.6f, SEmote.NONE)
        server.play(SAnim.PANT, 1.4f, SEmote.NONE)
        left.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        right.play(SAnim.THUMBS, 1.1f, SEmote.NONE)
        fanA.play(SAnim.STRETCH, 1.0f, SEmote.NONE)
        fanB.call { fx.rays(netX, chest() * 1.4f, gold, 0.95f) }
        sh.forEach { it.play(SAnim.CHEER, 1.4f, SEmote.NONE) }
    }

    /** ملعب كرة: رامٍ يرسل، ضارب يخفّف الكرة، ملتقط ينحني خلفه، لاعب يرتمي فيلتقط، وحكم يصفّق. */
    private fun sceneBaseball(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val pitcher = o[0]; val batter = o[1]; val catcher = o[2]; val fielder = o[3]; val ump = o[4]
        val spots = listOf(0.06f, 0.34f, 0.46f, 0.72f, 0.91f).map { f -> lo() + (hi() - lo()) * f }
        listOf(pitcher, batter, catcher, fielder, ump).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(pitcher, batter, catcher, fielder, ump).forEach { it.wait(0.3f) }
        pitcher.face(batter.x); batter.face(pitcher.x); catcher.face(pitcher.x)
        fielder.face(pitcher.x); ump.face(batter.x)
        pitcher.play(SAnim.PITCH, 2.2f)
        batter.play(SAnim.BUNT, 2.4f)
        batter.call { fx.dustCloud(batter.x + 30f * density, 0.8f); fx.impact(batter.x + 22f * density, chest(), -1f, 0.9f, gold) }
        catcher.play(SAnim.SQUAT, 2.2f)
        fielder.play(SAnim.DIVE, 1.5f)
        fielder.play(SAnim.CATCH, 0.9f, SEmote.EXCL)
        fielder.call { fx.dustCloud(fielder.x, 0.6f, Color.parseColor("#7CB342")) }
        ump.play(SAnim.CLAP, 1.8f, SEmote.STAR)
        pitcher.play(SAnim.PANT, 1.4f)
        batter.play(SAnim.SHUFFLE, 1.2f)
        batter.play(SAnim.THUMBS, 2.0f, SEmote.CHECK)
        catcher.play(SAnim.DUSTOFF, 1.6f)
        fielder.play(SAnim.THUMBS, 1.6f, SEmote.CHECK)
        ump.play(SAnim.CLAP, 1.6f)
    }

    /** حقل: عازقان يضربان الأرض بالتتابع، وواحد يطارد الذباب، وحامل كيس، ومتفرّج يشجّع. */
    private fun sceneFarm(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val hoeA = o[0]; val hoeB = o[1]; val swat = o[2]; val carrier = o[3]; val fan = o[4]
        val spots = listOf(0.06f, 0.28f, 0.50f, 0.69f, 0.88f).map { f -> lo() + (hi() - lo()) * f }
        listOf(hoeA, hoeB, swat, carrier, fan).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(hoeA, hoeB, swat, carrier, fan).forEach { it.wait(0.3f); it.face(cx) }
        hoeA.play(SAnim.HOE, 2.6f)
        hoeA.call { fx.dustCloud(hoeA.x + 34f * density, 0.9f) }
        hoeB.wait(0.35f); hoeB.play(SAnim.HOE, 2.6f)
        hoeB.call { fx.dustCloud(hoeB.x + 34f * density, 0.9f) }
        swat.play(SAnim.SWAT, 2.2f)
        swat.play(SAnim.SWAT, 1.6f)
        carrier.play(SAnim.CARRY, 2.6f)
        fan.play(SAnim.CHEER, 2.0f, SEmote.STAR)
        hoeA.play(SAnim.PANT, 1.6f); hoeB.play(SAnim.BALANCE, 1.6f)
        swat.play(SAnim.SHRUG, 1.4f, SEmote.QUEST)
        carrier.play(SAnim.DUSTOFF, 1.4f)
        fan.play(SAnim.CLAP, 1.8f)
    }

    /** دكان إسكافي: واحد يربط حذاءً، وآخر يدقّ مسماراً، وثالث يمدّ شريط القياس، ورابع يجلس ينتظر، وزبون يصفّق. */
    private fun sceneCobbler(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val tier = o[0]; val hammer = o[1]; val measurer = o[2]; val sitter = o[3]; val client = o[4]
        val spots = listOf(0.06f, 0.26f, 0.48f, 0.69f, 0.88f).map { f -> lo() + (hi() - lo()) * f }
        listOf(tier, hammer, measurer, sitter, client).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(tier, hammer, measurer, sitter, client).forEach { it.wait(0.3f) }
        tier.face(cx); hammer.face(cx); measurer.face(client.x); sitter.face(tier.x); client.face(measurer.x)
        tier.play(SAnim.TIE, 2.6f)
        hammer.play(SAnim.HAMMER, 2.4f)
        hammer.call { fx.impact(hammer.x + 20f * density, 22f * density, 1f, 0.8f, gold); fx.crack(hammer.x + 20f * density, 24f * density) }
        measurer.play(SAnim.STRETCH, 2.4f)
        sitter.play(SAnim.KNEEL, 2.0f)
        sitter.play(SAnim.CATCH, 1.0f, SEmote.HEART)
        client.play(SAnim.CLAP, 2.2f, SEmote.STAR)
        tier.play(SAnim.THUMBS, 1.8f, SEmote.CHECK)
        hammer.play(SAnim.DUSTOFF, 1.4f)
        measurer.play(SAnim.BOW, 1.4f)
        sitter.play(SAnim.THUMBS, 1.6f, SEmote.CHECK)
        client.play(SAnim.CHEER, 1.8f, SEmote.STAR)
    }

    /** صالة رقص: معلّمة تنقر إيقاعاً، وتلميذان يقلّدانها بإزاحة، واثنان يصفّقان على النغمة. */
    private fun sceneTap(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val teach = o[0]; val pA = o[1]; val pB = o[2]; val beatA = o[3]; val beatB = o[4]
        val spots = listOf(0.06f, 0.27f, 0.47f, 0.70f, 0.89f).map { f -> lo() + (hi() - lo()) * f }
        listOf(teach, pA, pB, beatA, beatB).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(teach, pA, pB, beatA, beatB).forEach { it.wait(0.3f); it.face(cx) }
        teach.play(SAnim.TAPDANCE, 2.8f)
        pA.wait(0.3f); pA.play(SAnim.TAPDANCE, 2.6f)
        pB.wait(0.6f); pB.play(SAnim.TAPDANCE, 2.6f)
        beatA.play(SAnim.CLAP, 1.4f); beatA.play(SAnim.CLAP, 1.4f)
        beatB.wait(0.2f); beatB.play(SAnim.CLAP, 1.4f); beatB.play(SAnim.CLAP, 1.4f)
        teach.play(SAnim.BOW, 1.4f)
        pA.play(SAnim.THUMBS, 1.6f, SEmote.CHECK)
        pB.play(SAnim.CLAP, 1.6f)
        beatA.play(SAnim.CHEER, 1.8f, SEmote.STAR)
        beatB.play(SAnim.CHEER, 1.8f, SEmote.STAR)
        for (a in listOf(teach, pA, pB, beatA, beatB)) a.call { fx.dustCloud(a.x, 0.3f, gold) }
    }

    /** مغسلة: عاصر يلوي القماشة، وناشرة ترفع الغسيل على الحبل، ومدلّك يفرك على ركبتيه، وحامل سلّة، وطفل يتفزّع من الرشّ. */
    private fun sceneLaundry(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val wring = o[0]; val hanger = o[1]; val scrubber = o[2]; val carrier = o[3]; val kid = o[4]
        val spots = listOf(0.08f, 0.28f, 0.48f, 0.68f, 0.88f).map { f -> lo() + (hi() - lo()) * f }
        listOf(wring, hanger, scrubber, carrier, kid).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(wring, hanger, scrubber, carrier, kid).forEach { it.wait(0.25f); it.face(cx) }
        wring.play(SAnim.WRING, 2.4f, SEmote.NONE)
        hanger.play(SAnim.STRETCH, 1.2f, SEmote.NONE)
        hanger.play(SAnim.TIPTOE, 1.4f, SEmote.NONE)
        scrubber.play(SAnim.KNEEL, 1.2f, SEmote.NONE)
        scrubber.play(SAnim.MOP, 2.0f, SEmote.NONE)
        scrubber.call { fx.splash(scrubber.x, 0.35f, Color.parseColor("#B3E5FC")) }
        carrier.play(SAnim.CARRY, 1.8f, SEmote.NONE)
        kid.wait(0.4f)
        kid.play(SAnim.DUCK, 0.9f, SEmote.NONE)
        kid.call { fx.splash(clampX(kid.x - 10f * density), 0.8f, Color.parseColor("#81D4FA")) }
        kid.play(SAnim.SHIVER, 1.0f, SEmote.NONE)
        wring.call { fx.swirl(wring.x, chest() * 1.2f, Color.parseColor("#B3E5FC"), 0.7f) }
        carrier.call { fx.dustCloud(carrier.x, 0.22f, Color.parseColor("#E1D3BE")) }
        hanger.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        wring.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        scrubber.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        kid.play(SAnim.CHEER, 1.6f, SEmote.NONE)
        carrier.play(SAnim.BOW, 1.4f, SEmote.NONE)
        hanger.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
    }

    /** بركة صيد: رامٍ يصبّ صنارته، وصيّاد يشتدّ بخطّافه، وآخر يرفع الشبكة، ومتفرّج يتراجع ثم يصفّق، وحامل دلو. */
    private fun scenePond(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val caster = o[0]; val hooker = o[1]; val netter = o[2]; val watcher = o[3]; val bucket = o[4]
        val pondX = clampX(cx)
        val spots = listOf(0.06f, 0.26f, 0.46f, 0.70f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(caster, hooker, netter, watcher, bucket).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(caster, hooker, netter, watcher, bucket).forEach { it.wait(0.25f); it.face(pondX) }
        caster.play(SAnim.CAST, 2.6f, SEmote.NONE)
        caster.call { fx.splash(pondX, 0.45f, Color.parseColor("#4FC3F7")) }
        hooker.play(SAnim.HOOK, 1.6f, SEmote.NONE)
        hooker.play(SAnim.PULL, 1.8f, SEmote.NONE)
        hooker.call { fx.gust(pondX, chest(), -1f, 0.7f) }
        netter.play(SAnim.SCOOP, 1.6f, SEmote.NONE)
        netter.call { fx.splash(clampX(netter.x + 14f * density), 0.5f, Color.parseColor("#81D4FA")) }
        netter.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        watcher.play(SAnim.DUCK, 0.9f, SEmote.NONE)
        watcher.play(SAnim.CLAP, 1.5f, SEmote.NONE)
        bucket.play(SAnim.CARRY, 1.6f, SEmote.NONE)
        bucket.play(SAnim.PANT, 1.4f, SEmote.NONE)
        caster.play(SAnim.PANT, 1.4f, SEmote.NONE)
        caster.call { fx.rays(clampX(caster.x + 12f * density), chest() * 1.4f, gold, 0.8f) }
        hooker.play(SAnim.LAUGH, 1.6f, SEmote.NONE)
        netter.play(SAnim.CHEER, 1.6f, SEmote.NONE)
        watcher.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        bucket.play(SAnim.BOW, 1.4f, SEmote.NONE)
    }

    /** ورشة نسج: نسّاجة تدفع المكوك، حامل خيوط، جلساء يشاهدون، من يعطف الحافة، وآخر يقصّ الخيط. */
    private fun sceneWeave(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val weaver = o[0]; val threader = o[1]; val sitter = o[2]; val hemmer = o[3]; val snipper = o[4]
        val loomX = cx
        val spots = listOf(0.08f, 0.28f, 0.50f, 0.72f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(weaver, threader, sitter, hemmer, snipper).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(weaver, threader, sitter, hemmer, snipper).forEach { it.wait(0.25f); it.face(loomX) }
        weaver.play(SAnim.WEAVE, 2.4f, SEmote.NONE)
        weaver.call { fx.dustCloud(weaver.x, 0.45f, Color.parseColor("#CE93D8")) }
        threader.play(SAnim.CARRY, 1.8f, SEmote.NONE)
        threader.play(SAnim.POUR, 2.0f, SEmote.NONE)
        sitter.play(SAnim.SIT, 1.2f, SEmote.NONE)
        sitter.play(SAnim.CLAP, 1.6f, SEmote.NONE)
        hemmer.play(SAnim.TIE, 2.0f, SEmote.NONE)
        snipper.play(SAnim.SCRATCH, 2.0f, SEmote.NONE)
        snipper.call { fx.dustCloud(snipper.x, 0.3f, Color.parseColor("#E1BEE7")) }
        weaver.play(SAnim.VICTORY, 1.4f, SEmote.NONE)
        weaver.call { fx.rays(weaver.x, chest() * 1.4f, gold, 0.8f) }
        sitter.play(SAnim.CHEER, 1.4f, SEmote.NONE)
    }

    /** بستان: متسقّم يصعد السلّم يقطف، حامل سلّم يثبّته، من يملأ السلّة، وطفل يقفز بين الأشجار. */
    private fun sceneOrchard(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val climber = o[0]; val holder = o[1]; val filler = o[2]; val watcher = o[3]; val hopper = o[4]
        val spots = listOf(0.10f, 0.28f, 0.48f, 0.70f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(climber, holder, filler, watcher, hopper).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(holder, filler, watcher, hopper).forEach { it.wait(0.25f); it.face(climber.x) }
        climber.play(SAnim.LADDER, 2.4f, SEmote.NONE)
        holder.play(SAnim.SQUAT, 1.0f, SEmote.NONE)
        holder.play(SAnim.TENSE, 1.6f, SEmote.NONE)
        filler.play(SAnim.SCOOP, 1.6f, SEmote.NONE)
        filler.play(SAnim.CARRY, 1.6f, SEmote.NONE)
        watcher.play(SAnim.PEER, 1.4f, SEmote.NONE)
        watcher.play(SAnim.POINT, 1.2f, SEmote.QUEST)
        hopper.play(SAnim.HURDLE, 2.2f, SEmote.NONE)
        hopper.call { fx.dustCloud(hopper.x, 0.6f, Color.parseColor("#AED581")) }
        climber.play(SAnim.SCOOP, 1.6f, SEmote.NONE)
        climber.play(SAnim.LADDER, 1.8f, SEmote.NONE)
        climber.call { fx.dustCloud(climber.x, 0.4f, Color.parseColor("#FFCC80")) }
        filler.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        holder.play(SAnim.WAVE, 1.2f, SEmote.NONE)
    }

    /** سياج: اثنان يطرقان الأوتاد بالتناوب، أحدهما يشدّ السلك، ومتفرجان يتبادلان الإعجاب. */
    private fun sceneFence(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val post1 = o[0]; val post2 = o[1]; val wirer = o[2]; val nodder = o[3]; val helper = o[4]
        val fenceX = cx
        val spots = listOf(0.08f, 0.30f, 0.50f, 0.72f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(post1, post2, wirer, nodder, helper).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(post1, post2, wirer, nodder, helper).forEach { it.wait(0.25f); it.face(fenceX) }
        post1.play(SAnim.STAKE, 2.4f, SEmote.NONE)
        post1.call { fx.shockwave(post1.x, 0.25f, 0.6f, Color.parseColor("#BCAAA4")) }
        post2.play(SAnim.STAKE, 2.2f, SEmote.NONE)
        post2.call { fx.shockwave(post2.x, 0.25f, 0.6f, Color.parseColor("#BCAAA4")) }
        wirer.play(SAnim.PULL, 1.8f, SEmote.NONE)
        wirer.play(SAnim.DIAL, 2.0f, SEmote.NONE)
        nodder.play(SAnim.NOD, 1.2f, SEmote.NONE)
        nodder.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        helper.play(SAnim.CARRY, 1.6f, SEmote.NONE)
        helper.play(SAnim.PANT, 1.4f, SEmote.NONE)
        post1.play(SAnim.VICTORY, 1.4f, SEmote.NONE)
        post1.call { fx.rays(post1.x, chest() * 1.4f, gold, 0.8f) }
        post2.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        nodder.play(SAnim.CLAP, 1.4f, SEmote.NONE)
    }

    /** محل تلميع: مصقّول على الركبة، عميل واقف، من يمسح الحقيبة، وطفل يتكّم ثم يصفّق. */
    private fun sceneShoeShine(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val shiner = o[0]; val customer = o[1]; val bagman = o[2]; val kid = o[3]; val reader = o[4]
        val standX = cx
        val spots = listOf(0.08f, 0.30f, 0.50f, 0.72f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(shiner, customer, bagman, kid, reader).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(shiner, customer, bagman, kid, reader).forEach { it.wait(0.25f); it.face(standX) }
        shiner.play(SAnim.KNEEL, 1.0f, SEmote.NONE)
        shiner.play(SAnim.POLISH, 2.4f, SEmote.NONE)
        shiner.call { fx.dustCloud(shiner.x, 0.35f, Color.parseColor("#90CAF9")) }
        customer.play(SAnim.SIT, 1.2f, SEmote.NONE)
        customer.play(SAnim.LOOKAROUND, 1.6f, SEmote.NONE)
        bagman.play(SAnim.BRUSH, 2.0f, SEmote.NONE)
        kid.play(SAnim.TAPDANCE, 2.2f, SEmote.NONE)
        kid.call { fx.dustCloud(kid.x, 0.4f, Color.parseColor("#FFF59D")) }
        reader.play(SAnim.SIT, 1.0f, SEmote.NONE)
        reader.play(SAnim.YAWN, 1.6f, SEmote.NONE)
        shiner.play(SAnim.VICTORY, 1.4f, SEmote.NONE)
        shiner.call { fx.rays(shiner.x, chest() * 1.4f, gold, 0.9f) }
        customer.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        kid.play(SAnim.CLAP, 1.4f, SEmote.NONE)
    }

    /** مجلس شاي: مضيف يصبّ من الإبريق، ضيفان يجلسان، خادم يحمل الصينية، وذوّاق يرفع كوبه ثم يصفّق. */
    private fun sceneTea(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val host = o[0]; val guestA = o[1]; val guestB = o[2]; val server = o[3]; val taster = o[4]
        val spots = listOf(0.10f, 0.34f, 0.56f, 0.74f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(host, guestA, guestB, server, taster).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(host, guestA, guestB, server, taster).forEach { it.wait(0.25f); it.face(cx) }
        host.play(SAnim.POUR, 2.6f, SEmote.NONE)
        host.call { fx.swirl(host.x, chest() * 1.1f, Color.parseColor("#D7CCC8"), 0.8f) }
        guestA.play(SAnim.SIT, 2.4f, SEmote.NONE)
        guestB.play(SAnim.SIT, 2.4f, SEmote.NONE)
        guestB.wait(0.4f); guestB.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        server.play(SAnim.CARRY, 1.8f, SEmote.NONE)
        server.play(SAnim.BOW, 1.4f, SEmote.NONE)
        taster.play(SAnim.SIT, 1.6f, SEmote.NONE)
        taster.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        taster.call { fx.rays(taster.x, chest() * 1.4f, gold, 0.7f) }
        host.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        guestA.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        guestB.play(SAnim.CHEER, 1.5f, SEmote.NONE)
        server.play(SAnim.DUSTOFF, 0.9f, SEmote.NONE)
        taster.play(SAnim.CHEER, 1.5f, SEmote.NONE)
    }

    /** صالون: زبون يجلس، وحلّاق يمشّط شعره، وكنّاس يجرف الشعر، وحامل مرآة يتوازن، وواقف يتمشّى بانتظار دوره. */
    private fun sceneSalon(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val customer = o[0]; val barber = o[1]; val sweeper = o[2]; val mirror = o[3]; val waiter = o[4]
        val spots = listOf(0.24f, 0.42f, 0.06f, 0.60f, 0.86f).map { f -> lo() + (hi() - lo()) * f }
        listOf(customer, barber, sweeper, mirror, waiter).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(customer, barber, sweeper, mirror, waiter).forEach { it.wait(0.25f) }
        customer.face(barber.x)
        barber.face(customer.x)
        sweeper.face(customer.x)
        mirror.face(customer.x)
        waiter.face(customer.x)
        customer.play(SAnim.SIT, 2.6f, SEmote.NONE)
        barber.play(SAnim.BRUSH, 2.4f, SEmote.NONE)
        barber.call { fx.dustCloud(clampX(barber.x - 8f * density), 0.18f, Color.parseColor("#8D6E63")) }
        sweeper.play(SAnim.SWEEP, 2.0f, SEmote.NONE)
        sweeper.call { fx.dustCloud(clampX(sweeper.x + 20f * density), 0.25f, Color.parseColor("#A1887F")) }
        mirror.play(SAnim.BALANCE, 1.6f, SEmote.NONE)
        waiter.play(SAnim.PACE, 2.0f, SEmote.NONE)
        customer.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        barber.play(SAnim.BOW, 1.4f, SEmote.NONE)
        waiter.play(SAnim.SIT, 1.6f, SEmote.NONE)
        sweeper.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        mirror.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        customer.play(SAnim.CHEER, 1.5f, SEmote.NONE)
    }

    /** حياكة: حاكمة تجلس وتُبرم الإبر، ثانية تلفّ الصوف، طفلة تدور فرحةً، واحدة تعرض الوشاح الممدود، وأخرى تنتظر ثم تصفّق. */
    private fun sceneKnitters(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val knitter = o[0]; val winder = o[1]; val kid = o[2]; val model = o[3]; val waiter = o[4]
        val spots = listOf(0.08f, 0.30f, 0.50f, 0.72f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(knitter, winder, kid, model, waiter).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(knitter, winder, kid, model, waiter).forEach { it.wait(0.25f); it.face(cx) }
        knitter.play(SAnim.SIT, 1.0f, SEmote.NONE)
        knitter.play(SAnim.KNIT, 2.6f, SEmote.NONE)
        knitter.call { fx.swirl(knitter.x, chest() * 0.9f, Color.parseColor("#F48FB1"), 0.7f) }
        winder.play(SAnim.WRING, 2.0f, SEmote.NONE)
        winder.play(SAnim.TUG, 1.4f, SEmote.NONE)
        kid.play(SAnim.TWIRL, 1.4f, SEmote.NONE)
        kid.call { fx.dustCloud(kid.x, 0.4f, Color.parseColor("#FFF59D")) }
        model.play(SAnim.STRETCH, 2.0f, SEmote.NONE)
        model.play(SAnim.BOW, 1.2f, SEmote.NONE)
        waiter.play(SAnim.TIPTOE, 2.0f, SEmote.NONE)
        waiter.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        knitter.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        knitter.call { fx.rays(knitter.x, chest() * 1.4f, gold, 0.8f) }
        winder.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        model.play(SAnim.CHEER, 1.5f, SEmote.NONE)
        kid.play(SAnim.CLAP, 1.4f, SEmote.NONE)
    }

    /** ساحة رماية: راميان يطلقان السهام بالتناوب، حكم يراقب ثم يرفع ذراعيه، جامع سهام يتمشّى، وطفل يتشجّع. */
    private fun sceneArchery(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val archerA = o[0]; val archerB = o[1]; val judge = o[2]; val retriever = o[3]; val kid = o[4]
        val spots = listOf(0.08f, 0.28f, 0.50f, 0.72f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(archerA, archerB, judge, retriever, kid).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(archerA, archerB, judge, retriever, kid).forEach { it.wait(0.25f); it.face(hi()) }
        archerA.play(SAnim.ARCHER, 2.6f, SEmote.NONE)
        archerA.call { fx.impact(clampX(archerA.x + 40f * density), chest() * 1.1f, 1f, 0.7f, gold) }
        archerB.wait(1.0f); archerB.play(SAnim.ARCHER, 2.4f, SEmote.NONE)
        archerB.call { fx.impact(clampX(archerB.x + 40f * density), chest() * 1.1f, 1f, 0.6f, Color.parseColor("#90CAF9")) }
        judge.play(SAnim.TENSE, 2.0f, SEmote.NONE)
        judge.play(SAnim.VICTORY, 1.4f, SEmote.NONE)
        judge.call { fx.rays(judge.x, chest() * 1.4f, gold, 0.7f) }
        retriever.play(SAnim.PACE, 2.2f, SEmote.NONE)
        retriever.play(SAnim.BOW, 1.2f, SEmote.NONE)
        kid.play(SAnim.HOPSCOTCH, 2.0f, SEmote.NONE)
        kid.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        archerA.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        archerB.play(SAnim.CLAP, 1.4f, SEmote.NONE)
    }

    /** برج الأجراس: قرّاعان يشدّان الحبال بالتناوب، وثلاثة أسفل البرج يتفزّعون ثم ينظرون للأعلى ثم يصفّقون. */
    private fun sceneBelfry(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val ringerA = o[0]; val ringerB = o[1]; val cover = o[2]; val pointer = o[3]; val kid = o[4]
        val spots = listOf(0.10f, 0.34f, 0.52f, 0.72f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(ringerA, ringerB, cover, pointer, kid).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(ringerA, ringerB).forEach { it.wait(0.25f); it.face(cx) }
        listOf(cover, pointer, kid).forEach { it.wait(0.25f); it.face(cx) }
        ringerA.play(SAnim.BELLRING, 2.6f, SEmote.NONE)
        ringerA.call { fx.shockwave(ringerA.x, chest() * 1.9f, 0.9f, gold) }
        ringerB.wait(0.5f); ringerB.play(SAnim.BELLRING, 2.4f, SEmote.NONE)
        ringerB.call { fx.swirl(ringerB.x, chest() * 1.8f, Color.parseColor("#FFD54F"), 0.8f) }
        cover.play(SAnim.FLINCH, 1.4f, SEmote.NONE)
        cover.play(SAnim.DUCK, 1.0f, SEmote.NONE)
        pointer.play(SAnim.POINT, 1.6f, SEmote.NONE)
        pointer.play(SAnim.LOOKAROUND, 1.4f, SEmote.NONE)
        kid.play(SAnim.CROUCH, 1.0f, SEmote.NONE)
        kid.play(SAnim.JUMP, 1.2f, SEmote.NONE)
        ringerA.play(SAnim.VICTORY, 1.4f, SEmote.NONE)
        ringerA.call { fx.rays(ringerA.x, chest() * 1.4f, gold, 0.8f) }
        ringerB.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        pointer.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        kid.play(SAnim.CHEER, 1.4f, SEmote.NONE)
    }

    /** تلّة الريح: طائران ينطلقان ويحلّقان بأذرع مفتوحة، واحدة تنخل الحبّ في الهواء، وطفل يتابع ثم يصفّق. */
    private fun sceneWindHill(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val gliderA = o[0]; val siever = o[1]; val gliderB = o[2]; val watcher = o[3]; val kid = o[4]
        val spots = listOf(0.08f, 0.28f, 0.48f, 0.70f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(gliderA, siever, gliderB, watcher, kid).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(gliderA, siever, gliderB, watcher, kid).forEach { it.wait(0.25f); it.face(hi()) }
        gliderA.play(SAnim.CROUCH, 0.9f, SEmote.NONE)
        gliderA.play(SAnim.GLIDE, 2.4f, SEmote.NONE)
        gliderA.call { fx.gust(gliderA.x, chest(), 1f, 0.8f) }
        siever.play(SAnim.SIEVE, 2.6f, SEmote.NONE)
        siever.call { fx.dustCloud(siever.x, 0.45f, Color.parseColor("#F5F0E1")) }
        gliderB.wait(0.6f)
        gliderB.play(SAnim.CROUCH, 0.9f, SEmote.NONE)
        gliderB.play(SAnim.GLIDE, 2.2f, SEmote.NONE)
        gliderB.call { fx.gust(gliderB.x, chest(), 1f, 0.7f) }
        watcher.play(SAnim.PEER, 1.8f, SEmote.NONE)
        watcher.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        kid.play(SAnim.WINDMILL, 1.6f, SEmote.NONE)
        kid.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        gliderA.play(SAnim.VICTORY, 1.4f, SEmote.NONE)
        gliderA.call { fx.rays(gliderA.x, chest() * 1.4f, gold, 0.8f) }
        siever.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        gliderB.play(SAnim.BOW, 1.2f, SEmote.NONE)
        watcher.play(SAnim.CHEER, 1.4f, SEmote.NONE)
    }

    /** شجر التوت: قاطفان يقطفان من الأغصان العالية، وحامل سلة ينقلها ثم يعجب، وطفل يتنقّل فرحاً، وصاحب البستان يصفّق. */
    private fun sceneBerryPick(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val pickerA = o[0]; val pickerB = o[1]; val carrier = o[2]; val kid = o[3]; val owner = o[4]
        val spots = listOf(0.10f, 0.32f, 0.52f, 0.72f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(pickerA, pickerB, carrier, kid, owner).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(pickerA, pickerB, kid).forEach { it.wait(0.25f); it.face(hi()) }
        listOf(carrier, owner).forEach { it.wait(0.25f); it.face(cx) }
        pickerA.play(SAnim.PLUCK, 2.8f, SEmote.NONE)
        pickerA.call { fx.burst(pickerA.x + 30f * density, chest() * 1.9f, Color.parseColor("#8BC34A"), 0.7f) }
        pickerB.wait(0.4f); pickerB.play(SAnim.PLUCK, 2.6f, SEmote.NONE)
        pickerB.call { fx.dustCloud(pickerB.x + 20f * density, 1.7f, Color.parseColor("#9CCC65")) }
        carrier.play(SAnim.CARRY, 2.0f, SEmote.NONE)
        carrier.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        kid.play(SAnim.HOPSCOTCH, 2.2f, SEmote.NONE)
        kid.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        owner.play(SAnim.CLAP, 1.6f, SEmote.NONE)
        pickerA.play(SAnim.VICTORY, 1.4f, SEmote.NONE)
        pickerA.call { fx.rays(pickerA.x, chest() * 1.4f, gold, 0.7f) }
        pickerB.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        carrier.play(SAnim.WAVE, 1.4f, SEmote.NONE)
    }

    /** ورشة النحّاتين: نحّاتان ينحتان الخشب، وآخر ينشر لوحاً ثم ينفض النشارة، ومتفرّج يتفحّص ثم يرفع الإبهام، وطفل يتقدّم على رؤوس الأصابع. */
    private fun sceneCarvers(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val carverA = o[0]; val sawer = o[1]; val carverB = o[2]; val inspector = o[3]; val kid = o[4]
        val spots = listOf(0.10f, 0.30f, 0.50f, 0.72f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(carverA, sawer, carverB, inspector, kid).forEachIndexed { i, a -> a.go(spots[i]) }
        carverA.wait(0.25f); carverA.face(hi())
        listOf(sawer, carverB, inspector).forEach { it.wait(0.25f); it.face(cx) }
        kid.wait(0.25f); kid.face(carverA.x)
        carverA.play(SAnim.CARVE, 2.8f, SEmote.NONE)
        carverA.call { fx.dustCloud(carverA.x + 14f * density, 1.2f, Color.parseColor("#D7B98E")) }
        sawer.play(SAnim.SAW, 2.4f, SEmote.NONE)
        sawer.play(SAnim.DUSTOFF, 1.0f, SEmote.NONE)
        carverB.wait(0.4f); carverB.play(SAnim.CARVE, 2.6f, SEmote.NONE)
        carverB.call { fx.burst(carverB.x + 12f * density, chest() * 1.15f, Color.parseColor("#FFE0B2"), 0.5f) }
        inspector.play(SAnim.PEER, 1.8f, SEmote.NONE)
        inspector.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        kid.play(SAnim.TIPTOE, 1.8f, SEmote.NONE)
        kid.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        carverA.play(SAnim.VICTORY, 1.4f, SEmote.NONE)
        carverA.call { fx.rays(carverA.x, chest() * 1.4f, gold, 0.7f) }
        carverB.play(SAnim.BOW, 1.2f, SEmote.NONE)
        sawer.play(SAnim.CHEER, 1.4f, SEmote.NONE)
    }

    /** موقد المخيّم: واحد يشعل النار بطعنات العصا، وطبّاخ يحرّك القدر، وجليس يرتجف ثم يدفأ برفع إبهامه، وطفل يرقص فرحاً. */
    private fun sceneCampfire(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val stoker = o[0]; val chiller = o[1]; val cook = o[2]; val camper = o[3]; val kid = o[4]
        val spots = listOf(0.10f, 0.30f, 0.50f, 0.70f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(stoker, chiller, cook, camper, kid).forEachIndexed { i, a -> a.go(spots[i]) }
        stoker.wait(0.25f); stoker.face(hi())
        listOf(chiller, cook).forEach { it.wait(0.25f); it.face(cx) }
        listOf(camper, kid).forEach { it.wait(0.25f); it.face(stoker.x) }
        stoker.play(SAnim.STOKE, 2.6f, SEmote.NONE)
        stoker.call { fx.aura(stoker.x + 24f * density, Color.parseColor("#FF7043"), 2.4f) }
        stoker.call { fx.burst(stoker.x + 26f * density, 0.5f, Color.parseColor("#FFB74D"), 0.8f) }
        chiller.play(SAnim.SHIVER, 1.6f, SEmote.NONE)
        chiller.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        cook.play(SAnim.STIR, 2.4f, SEmote.NONE)
        cook.call { fx.swirl(cook.x + 14f * density, chest() * 0.9f, Color.parseColor("#FFF176"), 0.6f) }
        camper.play(SAnim.SIT, 2.0f, SEmote.NONE)
        camper.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        kid.play(SAnim.DANCE, 1.8f, SEmote.NONE)
        kid.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        stoker.play(SAnim.VICTORY, 1.4f, SEmote.NONE)
        stoker.call { fx.rays(stoker.x, chest() * 1.4f, gold, 0.7f) }
        chiller.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        camper.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
    }

    /** تلّة الاستطلاع: مستكشف يمسح الأفق بالمنظار، ورسّامة ترسم المشهد على لوحها، ومساعد يلوّنه، وطفل يشير ويتنقّل، ومرشد يصفّق. */
    private fun sceneScoutHill(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val scout = o[0]; val sketcher = o[1]; val painter = o[2]; val kid = o[3]; val guide = o[4]
        val spots = listOf(0.08f, 0.30f, 0.50f, 0.70f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(scout, sketcher, painter, kid, guide).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(scout, guide).forEach { it.wait(0.25f); it.face(hi()) }
        sketcher.wait(0.25f); sketcher.face(hi())
        painter.wait(0.25f); painter.face(sketcher.x)
        kid.wait(0.25f); kid.face(hi())
        scout.play(SAnim.SCOUT, 2.8f, SEmote.NONE)
        scout.call { fx.gust(scout.x + 18f * density, chest() * 1.5f, 1f, 0.5f) }
        sketcher.wait(0.3f); sketcher.play(SAnim.SKETCH, 2.8f, SEmote.NONE)
        sketcher.call { fx.burst(sketcher.x + 34f * density, chest() * 1.35f, Color.parseColor("#90CAF9"), 0.5f) }
        painter.wait(0.6f); painter.play(SAnim.PAINT, 2.2f, SEmote.NONE)
        painter.call { fx.swirl(painter.x + 20f * density, chest() * 1.1f, Color.parseColor("#F48FB1"), 0.6f) }
        kid.play(SAnim.POINT, 1.6f, SEmote.NONE)
        kid.play(SAnim.HOPSCOTCH, 1.8f, SEmote.NONE)
        guide.play(SAnim.CLAP, 1.6f, SEmote.NONE)
        scout.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        sketcher.play(SAnim.VICTORY, 1.4f, SEmote.NONE)
        sketcher.call { fx.rays(sketcher.x, chest() * 1.4f, gold, 0.7f) }
        painter.play(SAnim.BOW, 1.2f, SEmote.NONE)
        kid.play(SAnim.CHEER, 1.4f, SEmote.NONE)
    }

    /** ورشة الدراجات: ميكانيكيان ينفخان العجلين بالمنفاخ، وثالث جاثٍ يفحص العجل ثم ينفض يديه، وصبي يتفرّج، وصاحب الورشة يصفّق. */
    private fun sceneBikeShop(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val pumper1 = o[0]; val pumper2 = o[1]; val kneeler = o[2]; val kid = o[3]; val owner = o[4]
        val spots = listOf(0.08f, 0.28f, 0.50f, 0.70f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(pumper1, pumper2, kneeler, kid, owner).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(pumper1, pumper2, kneeler, kid, owner).forEach { it.wait(0.25f); it.face(hi()) }
        pumper1.play(SAnim.PUMP, 2.6f, SEmote.NONE)
        pumper1.call { fx.dustCloud(pumper1.x + 16f * density, 0.35f, Color.parseColor("#CFD8DC")) }
        pumper2.wait(0.35f); pumper2.play(SAnim.PUMP, 2.6f, SEmote.NONE)
        pumper2.call { fx.dustCloud(pumper2.x + 16f * density, 0.35f, Color.parseColor("#CFD8DC")) }
        kneeler.wait(0.2f); kneeler.play(SAnim.KNEEL, 1.6f, SEmote.NONE)
        kneeler.play(SAnim.CRANK, 1.8f, SEmote.NONE)
        kneeler.play(SAnim.DUSTOFF, 1.4f, SEmote.NONE)
        kid.play(SAnim.POINT, 1.4f, SEmote.NONE)
        kid.play(SAnim.WAVE, 1.4f, SEmote.NONE)
        owner.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        pumper1.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        pumper2.play(SAnim.WAVE, 1.4f, SEmote.NONE)
        kneeler.play(SAnim.SALUTE, 1.2f, SEmote.NONE)
        kid.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        owner.call { fx.burst(owner.x, chest(), gold, 0.8f) }
    }

    /** ورشة الخزّاف: خزّافان على الدولابين يشكّلان الطين، ورسّامة تلوّن الإناء بالفرشاة، وطفل يطلّ من بينهما ثم يصفّق. */
    private fun scenePottery(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val potterA = o[0]; val potterB = o[1]; val painter = o[2]; val kid = o[3]; val teacher = o[4]
        val spots = listOf(0.08f, 0.30f, 0.50f, 0.70f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(potterA, potterB, painter, kid, teacher).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(potterA, potterB, teacher).forEach { it.wait(0.25f); it.face(hi()) }
        painter.wait(0.25f); painter.face(potterB.x)
        kid.wait(0.25f); kid.face(potterA.x)
        potterA.play(SAnim.POTTERY, 2.6f, SEmote.NONE)
        potterA.call { fx.swirl(potterA.x + 14f * density, chest() * 0.7f, Color.parseColor("#D7A98C"), 0.6f) }
        potterB.wait(0.3f); potterB.play(SAnim.KNEAD, 1.8f, SEmote.NONE)
        potterB.play(SAnim.POTTERY, 2.4f, SEmote.NONE)
        potterB.call { fx.swirl(potterB.x + 14f * density, chest() * 0.7f, Color.parseColor("#C98E6B"), 0.6f) }
        painter.play(SAnim.BRUSH, 2.4f, SEmote.NONE)
        painter.call { fx.burst(painter.x + 20f * density, chest(), Color.parseColor("#F48FB1"), 0.5f) }
        kid.play(SAnim.PEER, 1.6f, SEmote.NONE)
        kid.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        teacher.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        potterA.play(SAnim.VICTORY, 1.4f, SEmote.NONE)
        potterA.call { fx.rays(potterA.x, chest() * 1.4f, gold, 0.7f) }
        potterB.play(SAnim.BOW, 1.2f, SEmote.NONE)
        painter.play(SAnim.WAVE, 1.4f, SEmote.NONE)
        teacher.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        kid.play(SAnim.HOPSCOTCH, 1.6f, SEmote.NONE)
    }

    /** مستودع الصناديق: عاملان يرفعان الصناديق من الأرض إلى رفّ عالٍ، وكاتب جرد يشير ويعدّ، وطفل يقلّدهما، ومشرف يصفّق. */
    private fun sceneBoxes(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val lifterA = o[0]; val lifterB = o[1]; val clerk = o[2]; val kid = o[3]; val boss = o[4]
        val spots = listOf(0.08f, 0.28f, 0.50f, 0.70f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(lifterA, lifterB, clerk, kid, boss).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(lifterA, lifterB, clerk, kid, boss).forEach { it.wait(0.25f); it.face(hi()) }
        lifterA.play(SAnim.STACK, 2.6f, SEmote.NONE)
        lifterA.call { fx.dustCloud(lifterA.x, 0.3f, Color.parseColor("#D7CCC8")) }
        lifterB.wait(0.4f); lifterB.play(SAnim.STACK, 2.6f, SEmote.NONE)
        lifterB.call { fx.dustCloud(lifterB.x, 0.3f, Color.parseColor("#D7CCC8")) }
        clerk.play(SAnim.POINT, 1.4f, SEmote.NONE)
        clerk.play(SAnim.CARRY, 1.8f, SEmote.NONE)
        kid.wait(0.5f); kid.play(SAnim.HOIST, 1.6f, SEmote.NONE)
        kid.play(SAnim.WAVE, 1.4f, SEmote.NONE)
        boss.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        lifterA.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        lifterB.play(SAnim.BOW, 1.2f, SEmote.NONE)
        clerk.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        kid.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        boss.call { fx.burst(boss.x, chest(), gold, 0.8f) }
    }

    /** حديقة الطائرات الورقية: اثنان يطيّران طائرتيهما والجسم مائل للخلف، واثنان يتمرّنان على دفع التايتشي ببطء، وطفل يتنقّل بينهم. */
    private fun sceneKitePark(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val kiterA = o[0]; val taiA = o[1]; val kiterB = o[2]; val taiB = o[3]; val kid = o[4]
        val spots = listOf(0.08f, 0.30f, 0.52f, 0.74f, 0.92f).map { f -> lo() + (hi() - lo()) * f }
        listOf(kiterA, taiA, kiterB, taiB, kid).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(kiterA, taiA, kiterB, taiB, kid).forEach { it.wait(0.25f); it.face(hi()) }
        kiterA.play(SAnim.KITE, 2.8f, SEmote.NONE)
        kiterA.call { fx.gust(kiterA.x + 20f * density, chest() * 1.6f, 1f, 0.6f) }
        taiA.play(SAnim.TAICHI, 2.8f, SEmote.NONE)
        kiterB.wait(0.4f); kiterB.play(SAnim.KITE, 2.8f, SEmote.NONE)
        kiterB.call { fx.gust(kiterB.x + 20f * density, chest() * 1.6f, 1f, 0.5f) }
        taiB.wait(0.3f); taiB.play(SAnim.TAICHI, 2.8f, SEmote.NONE)
        kid.play(SAnim.HOPSCOTCH, 1.8f, SEmote.NONE)
        kid.play(SAnim.POINT, 1.4f, SEmote.NONE)
        taiA.play(SAnim.BALANCE, 2.0f, SEmote.NONE)
        taiB.play(SAnim.STRETCH, 1.4f, SEmote.NONE)
        kiterA.play(SAnim.GLIDE, 2.0f, SEmote.NONE)
        kiterB.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        kid.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        taiA.call { fx.rays(taiA.x, chest() * 1.4f, gold, 0.7f) }
    }

    /** حفلة موسيقية: عازفا كمان يتقابلان وعازف طبلة بينهما، وراقصة فلامنكو تدقّ الأرض، وقائد يحرّك ذراعيه ثم يحيّي الجمهور. */
    private fun sceneConcert(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val violinA = o[0]; val drummer = o[1]; val violinB = o[2]; val dancer = o[3]; val conductor = o[4]
        val spots = listOf(0.08f, 0.28f, 0.48f, 0.68f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(violinA, drummer, violinB, dancer, conductor).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(violinA, drummer, violinB, dancer).forEach { it.wait(0.25f); it.face(conductor.x) }
        conductor.wait(0.25f); conductor.face(cx)
        violinA.play(SAnim.VIOLIN, 2.6f, SEmote.NONE)
        violinA.call { fx.swirl(violinA.x + 26f * density, chest() * 1.15f, Color.parseColor("#FFD54F"), 0.5f) }
        drummer.wait(0.3f); drummer.play(SAnim.DRUM, 2.6f, SEmote.NONE)
        drummer.call { fx.shockwave(drummer.x, chest() * 0.9f, 0.6f, Color.parseColor("#FF8A65")) }
        violinB.wait(0.5f); violinB.play(SAnim.VIOLIN, 2.6f, SEmote.NONE)
        violinB.call { fx.swirl(violinB.x + 26f * density, chest() * 1.15f, Color.parseColor("#CE93D8"), 0.5f) }
        dancer.play(SAnim.FLAMENCO, 2.8f, SEmote.NONE)
        dancer.call { fx.dustCloud(dancer.x, 0.7f, Color.parseColor("#F48FB1")) }
        conductor.play(SAnim.CONDUCT, 2.6f, SEmote.NONE)
        conductor.play(SAnim.BOW, 1.2f, SEmote.NONE)
        violinA.play(SAnim.VICTORY, 1.4f, SEmote.NONE)
        violinB.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        drummer.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        dancer.play(SAnim.TWIRL, 1.6f, SEmote.NONE)
        dancer.call { fx.rays(dancer.x, chest() * 1.3f, gold, 0.7f) }
    }

    /** صالة مبارزة: متنافسان يتقابلان بالسيف كلٌّ نحو الآخر، وطالب يكرر الاندفاع في الخلف، ومدرب يشير ثم يرفع يد النصر، وطفل يقلّده. */
    private fun sceneFencingHall(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val fencerA = o[0]; val student = o[1]; val fencerB = o[2]; val kid = o[3]; val coach = o[4]
        val spots = listOf(0.10f, 0.28f, 0.60f, 0.72f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(fencerA, student, fencerB, kid, coach).forEachIndexed { i, a -> a.go(spots[i]) }
        fencerA.wait(0.25f); fencerA.face(fencerB.x)
        fencerB.wait(0.25f); fencerB.face(fencerA.x)
        student.wait(0.25f); student.face(fencerB.x)
        kid.wait(0.25f); kid.face(fencerA.x)
        coach.wait(0.25f); coach.face(fencerA.x)
        fencerA.play(SAnim.FENCE, 2.4f, SEmote.NONE)
        fencerA.call { fx.slash(fencerA.x + 30f * density, chest(), 1f, 28f * density, -0.4f, 0.4f, Color.parseColor("#E0E0E0")) }
        fencerB.wait(0.2f); fencerB.play(SAnim.FENCE, 2.4f, SEmote.NONE)
        fencerB.call { fx.slash(fencerB.x - 30f * density, chest(), -1f, 28f * density, -0.4f, 0.4f, Color.parseColor("#E0E0E0")) }
        student.wait(0.5f); student.play(SAnim.LUNGE, 1.2f, SEmote.NONE)
        kid.play(SAnim.STRETCH, 1.6f, SEmote.NONE)
        kid.play(SAnim.KNOCK, 1.2f, SEmote.NONE)
        coach.play(SAnim.POINT, 1.4f, SEmote.NONE)
        coach.play(SAnim.VICTORY, 1.4f, SEmote.NONE)
        coach.call { fx.rays(coach.x, chest() * 1.4f, gold, 0.7f) }
        fencerA.play(SAnim.SALUTE, 1.4f, SEmote.NONE)
        fencerB.play(SAnim.SALUTE, 1.4f, SEmote.NONE)
        student.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        kid.play(SAnim.CHEER, 1.4f, SEmote.STAR)
        fencerA.play(SAnim.HIGHFIVE, 1.4f, SEmote.NONE)
    }

    /** ورشة لحام: لحّامان جاثيان يلحمان بالتناوب، وحدّاد يطرق بالمطرقة، وطفل يستطلع ثم يرفع صندوقاً، وصاحب الورشة يصفّق. */
    private fun sceneWeldingShop(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val welderA = o[0]; val smith = o[1]; val welderB = o[2]; val kid = o[3]; val boss = o[4]
        val spots = listOf(0.08f, 0.29f, 0.50f, 0.70f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(welderA, smith, welderB, kid, boss).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(welderA, smith, welderB, boss).forEach { it.wait(0.25f); it.face(hi()) }
        kid.wait(0.25f); kid.face(welderA.x)
        welderA.play(SAnim.WELD, 2.6f, SEmote.NONE)
        welderA.call { fx.burst(welderA.x + 28f * density, chest() * 0.75f, Color.parseColor("#FFD54F"), 0.8f) }
        welderA.call { fx.impact(welderA.x + 28f * density, chest() * 0.75f, 1f, 0.5f, Color.parseColor("#FFF59D")) }
        smith.wait(0.3f); smith.play(SAnim.HAMMER, 2.4f, SEmote.NONE)
        smith.call { fx.impact(smith.x + 24f * density, chest() * 0.9f, 1f, 0.9f, Color.parseColor("#FFB74D")) }
        welderB.wait(0.6f); welderB.play(SAnim.WELD, 2.6f, SEmote.NONE)
        welderB.call { fx.burst(welderB.x + 28f * density, chest() * 0.75f, Color.parseColor("#FFD54F"), 0.8f) }
        kid.play(SAnim.PEER, 1.6f, SEmote.NONE)
        kid.play(SAnim.HOIST, 1.6f, SEmote.NONE)
        kid.call { fx.dustCloud(kid.x, 0.6f) }
        boss.play(SAnim.CLAP, 1.6f, SEmote.NONE)
        boss.call { fx.rays(boss.x, chest() * 1.4f, gold, 0.7f) }
        welderA.play(SAnim.STRETCH, 1.4f, SEmote.NONE)
        welderB.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        smith.play(SAnim.BOW, 1.2f, SEmote.NONE)
        kid.play(SAnim.CHEER, 1.4f, SEmote.NONE)
    }

    /** مهرجان المجداف: مجدّفان يدفعان مجذافيهما، وراقصة فلامنكو وعازف طبلة على الضفة، وطفل يرقص ثم يهلّل. */
    private fun scenePaddleFestival(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val paddlerA = o[0]; val paddlerB = o[1]; val dancer = o[2]; val drummer = o[3]; val kid = o[4]
        val spots = listOf(0.08f, 0.28f, 0.50f, 0.70f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(paddlerA, paddlerB, dancer, drummer, kid).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(paddlerA, paddlerB, dancer, drummer, kid).forEach { it.wait(0.25f); it.face(hi()) }
        paddlerA.play(SAnim.PADDLE, 2.6f, SEmote.NONE)
        paddlerA.call { fx.splash(paddlerA.x + 26f * density, 0.8f, Color.parseColor("#4FC3F7")) }
        paddlerB.wait(0.4f); paddlerB.play(SAnim.PADDLE, 2.6f, SEmote.NONE)
        paddlerB.call { fx.splash(paddlerB.x + 26f * density, 0.8f, Color.parseColor("#4FC3F7")) }
        dancer.play(SAnim.FLAMENCO, 2.8f, SEmote.NONE)
        dancer.call { fx.dustCloud(dancer.x, 0.7f, Color.parseColor("#F48FB1")) }
        drummer.wait(0.2f); drummer.play(SAnim.DRUM, 2.6f, SEmote.NONE)
        drummer.call { fx.shockwave(drummer.x, chest() * 0.9f, 0.6f, Color.parseColor("#FF8A65")) }
        kid.play(SAnim.TAPDANCE, 2.4f, SEmote.NONE)
        kid.play(SAnim.CHEER, 1.4f, SEmote.STAR)
        paddlerA.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        paddlerB.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        dancer.play(SAnim.BOW, 1.2f, SEmote.NONE)
        dancer.call { fx.rays(dancer.x, chest() * 1.3f, gold, 0.7f) }
    }

    /** ميدان الرمي: راميان يتناوبان رمي الرمح، وعدّاء يعبر بينهما، وطفل يقلّدهما، ومدرّب يشير ثم يصفّق. */
    private fun sceneJavelinField(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val throwerA = o[0]; val runner = o[1]; val throwerB = o[2]; val kid = o[3]; val coach = o[4]
        val spots = listOf(0.12f, 0.30f, 0.52f, 0.68f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(throwerA, runner, throwerB, kid, coach).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(throwerA, throwerB, kid, coach).forEach { it.wait(0.25f); it.face(hi()) }
        runner.wait(0.25f); runner.face(lo())
        throwerA.play(SAnim.JAVELIN, 2.4f, SEmote.NONE)
        throwerA.call { fx.speedLines(throwerA.x + 20f * density, chest(), 1f) }
        throwerB.wait(0.4f); throwerB.play(SAnim.JAVELIN, 2.4f, SEmote.NONE)
        throwerB.call { fx.gust(throwerB.x + 24f * density, chest(), 1f, 0.9f) }
        runner.play(SAnim.GALLOP, 2.2f, SEmote.NONE)
        runner.call { fx.dustCloud(runner.x, 0.7f) }
        kid.play(SAnim.JAVELIN, 2.0f, SEmote.NONE)
        coach.play(SAnim.POINT, 1.4f, SEmote.NONE)
        throwerA.play(SAnim.FLEX, 1.2f, SEmote.NONE)
        throwerB.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        runner.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        kid.play(SAnim.LEAP, 1.2f, SEmote.NONE)
        coach.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        coach.call { fx.rays(coach.x, chest() * 1.4f, gold, 0.7f) }
    }

    /** صالون القيثارة: عازفان يقفان إلى جانب بعضهما ينقران الأوتار، وراقصة تتهادى، وطفل ومستمع يتمايلان ثم يصفّقان. */
    private fun sceneHarpSalon(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val harpA = o[0]; val harpB = o[1]; val dancer = o[2]; val kid = o[3]; val guest = o[4]
        val spots = listOf(0.10f, 0.30f, 0.50f, 0.70f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(harpA, harpB, dancer, kid, guest).forEachIndexed { i, a -> a.go(spots[i]) }
        harpA.wait(0.25f); harpA.face(cx)
        harpB.wait(0.25f); harpB.face(cx)
        dancer.wait(0.25f); dancer.face(cx)
        kid.wait(0.25f); kid.face(cx)
        guest.wait(0.25f); guest.face(cx)
        harpA.play(SAnim.HARP, 2.6f, SEmote.NONE)
        harpA.call { fx.swirl(harpA.x + 22f * density, chest() * 1.2f, Color.parseColor("#FFD54F"), 0.5f) }
        harpB.wait(0.3f); harpB.play(SAnim.HARP, 2.6f, SEmote.NONE)
        harpB.call { fx.swirl(harpB.x + 22f * density, chest() * 1.2f, Color.parseColor("#81D4FA"), 0.5f) }
        dancer.play(SAnim.TWIRL, 2.0f, SEmote.NONE)
        dancer.call { fx.rays(dancer.x, chest() * 1.3f, gold, 0.6f) }
        kid.play(SAnim.STRETCH, 1.8f, SEmote.NONE)
        guest.play(SAnim.TAICHI, 2.2f, SEmote.NONE)
        harpA.play(SAnim.BOW, 1.2f, SEmote.NONE)
        harpB.play(SAnim.BOW, 1.2f, SEmote.NONE)
        dancer.play(SAnim.FLAMENCO, 2.2f, SEmote.NONE)
        kid.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        guest.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        guest.call { fx.burst(guest.x, chest() * 1.3f, Color.parseColor("#FFD54F"), 0.6f) }
    }

    /** مزرعة الألبان: حالبان يجلسان يحلبان، وحامل دِلاء يمرّ بينهما، وطفل يهلّل، وصاحب المزرعة يشير ثم يرفع إبهامه. */
    private fun sceneDairyFarm(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val milkerA = o[0]; val carrier = o[1]; val milkerB = o[2]; val kid = o[3]; val owner = o[4]
        val spots = listOf(0.10f, 0.30f, 0.52f, 0.70f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(milkerA, carrier, milkerB, kid, owner).forEachIndexed { i, a -> a.go(spots[i]) }
        milkerA.wait(0.25f); milkerA.face(cx)
        milkerB.wait(0.25f); milkerB.face(cx)
        carrier.wait(0.25f); carrier.face(hi())
        kid.wait(0.25f); kid.face(cx)
        owner.wait(0.25f); owner.face(cx)
        milkerA.play(SAnim.MILK, 2.6f, SEmote.NONE)
        milkerA.call { fx.splash(milkerA.x + 16f * density, chest() * 0.8f, Color.parseColor("#FFF8E1")) }
        milkerB.wait(0.3f); milkerB.play(SAnim.MILK, 2.6f, SEmote.NONE)
        milkerB.call { fx.splash(milkerB.x + 16f * density, chest() * 0.8f, Color.parseColor("#FFF8E1")) }
        carrier.play(SAnim.CARRY, 2.2f, SEmote.NONE)
        carrier.call { fx.dustCloud(carrier.x, 0.6f) }
        kid.play(SAnim.SKI, 2.0f, SEmote.NONE)
        owner.play(SAnim.POINT, 1.4f, SEmote.NONE)
        milkerA.play(SAnim.STRETCH, 1.4f, SEmote.NONE)
        milkerB.play(SAnim.HOIST, 1.4f, SEmote.NONE)
        carrier.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        kid.play(SAnim.CHEER, 1.4f, SEmote.NONE)
        owner.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        owner.call { fx.rays(owner.x, chest() * 1.4f, gold, 0.7f) }
    }

    /** منحدر تزلج: متزلجان بالعصي ينحدران، ومتزلج يتعثّر ثم يقف، وطفل يتزلج خلفهما، ومدرّب يشير ثم يصفّق. */
    private fun sceneSkiSlope(sh: List<StickActor>) {
        val o = sh.sortedBy { it.x }
        val skierA = o[0]; val faller = o[1]; val skierB = o[2]; val kid = o[3]; val coach = o[4]
        val spots = listOf(0.08f, 0.28f, 0.48f, 0.68f, 0.90f).map { f -> lo() + (hi() - lo()) * f }
        listOf(skierA, faller, skierB, kid, coach).forEachIndexed { i, a -> a.go(spots[i]) }
        listOf(skierA, faller, skierB, kid).forEach { it.wait(0.25f); it.face(hi()) }
        coach.wait(0.25f); coach.face(lo())
        skierA.play(SAnim.SKI, 2.8f, SEmote.NONE)
        skierA.call { fx.gust(skierA.x - 18f * density, chest(), -1f, 0.7f) }
        skierB.wait(0.3f); skierB.play(SAnim.SKI, 2.8f, SEmote.NONE)
        skierB.call { fx.gust(skierB.x - 18f * density, chest(), -1f, 0.7f) }
        faller.play(SAnim.STUMBLE, 1.4f, SEmote.NONE)
        faller.play(SAnim.GETUP, 0.8f, SEmote.NONE)
        faller.call { fx.dustCloud(faller.x, 0.8f) }
        kid.play(SAnim.SKI, 2.6f, SEmote.NONE)
        coach.play(SAnim.POINT, 1.4f, SEmote.NONE)
        skierA.play(SAnim.THUMBS, 1.2f, SEmote.NONE)
        skierB.play(SAnim.FLEX, 1.2f, SEmote.NONE)
        faller.play(SAnim.STRETCH, 1.4f, SEmote.NONE)
        kid.play(SAnim.LEAP, 1.2f, SEmote.NONE)
        coach.play(SAnim.CLAP, 1.4f, SEmote.NONE)
        coach.call { fx.shockwave(coach.x, chest() * 0.9f, 0.6f, Color.parseColor("#B3E5FC")) }
    }

    fun onDrop(i: Int) {
        val a = actors[i]
        a.dragging = false
        a.x = clampX(a.x)   // من أُفلت عند الحافة يعود إلى مسرح الحركة
        reset(); gap = 4f
        a.play(SAnim.FALL, 1.2f, SEmote.SPARK)
        a.wait(0.5f)
        a.play(SAnim.GETUP, 0.8f)
        a.play(SAnim.SHRUG, 1.0f, SEmote.QUEST)
        val helper = actors.filter { it !== a }.minByOrNull { abs(it.x - a.x) }!!
        helper.go(a.x + (if (helper.x < a.x) -1 else 1) * 26f * density, run = true)
        helper.face(a.x)
        helper.play(SAnim.SCARED, 1.0f, SEmote.EXCL)
        helper.play(SAnim.HIGHFIVE, 1.4f, SEmote.HEART)
        for (o in actors) if (o !== a && o !== helper) {
            o.face(a.x); o.play(SAnim.LAUGH, 2.4f)
            o.play(SAnim.CLAP, 1.8f, SEmote.STAR)
        }
    }
}
