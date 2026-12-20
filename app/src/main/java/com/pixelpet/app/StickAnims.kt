package com.pixelpet.app

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

/** الإشارات والحركات المتاحة لعيدان الشخصيات. كل واحدة دالة وضعية بدون أي كلام. */
enum class SAnim(val front: Boolean = false, val loop: Boolean = true, val snappy: Boolean = false) {
    IDLE, WALK, RUN, WAVE(true), JUMP(false, false), CHEER(true), DANCE(true), MINE, POINT,
    SHRUG(true), CLAP(true), BOW(false, false), SIT, SLEEP, SCARED(true), LAUGH(true), THINK,
    FLEX(true), FALL(false, false), SALUTE(true), THUMBS(true), FACEPALM, BECKON(true), STOP(true),
    HEART(true), PEACE(true), KISS(true), HIGHFIVE, HUG, PUSH, CARRIED(true), GETUP(false, false),
    SPIN(true), NOD, LOOKAROUND, TIRED,
    // ── قتال ──
    FSTANCE, SHUFFLE, WINDUP(false, false, true), LUNGE(false, false, true), SLASH(false, false, true),
    KICK(false, false, true), HIT(false, false, true), BLOCK(false, false, true), FLYBACK(false, false, true),
    KOED, CHARGE, BEAM(false, false, true), SLAM(false, false, true), VICTORY, SPINATK(true, true, true),
    // ── سينمائية: ترقّب ثم ضربة ثم متابعة، وحركات استعراض الجسد ──
    PROWL, TENSE, BACKFLIP(false, false, true), DODGE(false, false, true), COMBO(false, false, true),
    SLIDE(false, false, true), HANDSTAND, MEDITATE, PAT(true), RISE(false, false),
    // ── جماعية: قفز فوق الظهور، شدّ الحبل، التقاط الساقط، مشية الفخر ──
    CROUCH, VAULT(false, false, true), TUG, CATCH(false, false), STRUT,
    // ── دفعة جديدة: تحدٍّ ودحرجة ورمية ومسيرة وتمدّد وانحناء ──
    STOMP(false, false, true), ROLL(false, false, true), TOSS(false, false, true),
    DUCK(false, false, true), MARCH, STRETCH,
    // ── دفعة جديدة: تسلّل وتمرين وقفز حبل وسحب وتوازن ونفض غبار وحكّ رأس وركوع ──
    TIPTOE, PUSHUP(false, false, true), ROPE, PULL(false, false, true),
    WOBBLE, DUSTOFF(false, false, true), SCRATCH, KNEEL(false, false, true),
    // ── دفعة جديدة: عجلة وسكيب وزحف ورجفة وطرق ورفع ثقيل ──
    CARTWHEEL(false, false, true), SKIP, CRAWL, SHIVER,
    KNOCK(false, false, true), HOIST(false, false, true),
    // ── دفعة جديدة: تسلّق واستطلاع وقرفصاء ودوران وعطسة وتراجع ──
    CLIMB, PEER, SQUAT(false, false), TWIRL(false, false, true), SNEEZE(false, false), BACKPEDAL,
    // ── دفعة جديدة: قفزة طويلة وحجلة والتواء وتعثّر وطرد ومشية تحت العارضة ──
    LEAP(false, false, true), HOPSCOTCH, TWIST(false, false), STUMBLE(false, false),
    SHOO(true), LIMBO(false, false),
    // ── دفعة جديدة: سباحة وخوض ورقص خصر ومشية عرجاء وطاحونة وتزلج ──
    SWIM, WADE, HULA, LIMP, WINDMILL, SKATE,
    // ── دفعة جديدة: حَطْب وكنس ورمي كرة وتسكّع وتفزّع وتمرين بطن ──
    CHOP(false, false, true), SWEEP, PITCH(false, false, true), PACE, FLINCH(false, false, true), SITUP,
    // ── دفعة جديدة: تجديف وبولينج ومطرقة ولهاث وصيد وحمل ثقيل ──
    ROW, BOWL(false, false, true), HAMMER(false, false, true), PANT, HOOK(false, false, true), CARRY,
    // ── دفعة جديدة: غولف وإرسال ودخول ماء ومشية سلطعون وتوازن وتثاؤب ──
    GOLF(false, false, true), SERVE(false, false, true), DIVE(false, false, true),
    SHOVEL, BALANCE, YAWN,
    // ── دفعة جديدة: منشار وخضّ لبن وكرة ثلج وحبل مشدود ومروحة وتنطيط كرة ──
    SAW, CHURN, SNOWBALL(false, false, true), TIGHTROPE, FAN, DRIBBLE,
    // ── دفعة جديدة: تنطيط بالركبة وعدْو جواد وشدّ ثقيل وقفزة مضمومة ودهان وفرملة ──
    JUGGLE, GALLOP, DRAG, TUCK(false, false), PAINT, BRAKE(false, false, true),
    // ── دفعة جديدة: بذر ونحت والتقاط من الأرض ورفرفة ومسح الأرضية وتحريك قدر ──
    SOW, CHISEL(false, false, true), SCOOP(false, false), FLAP, MOP, STIR,
    // ── دفعة جديدة: عجن وشحذ ورشّ وغرس شتلة وضربة طائرة وإدارة مرفاع ──
    KNEAD, SHARPEN(false, false, true), SPRAY, PLANT(false, false),
    VOLLEY(false, false, true), CRANK,
    // ── دفعة جديدة: تصدٍّ بذراعين وهزّ أرضية وضربة ذبابة ونقر إيقاعي وضربة خفيفة وربط حذاء ──
    SHIELD(false, false, true), HOE(false, false, true), SWAT(false, false, true),
    TAPDANCE, BUNT(false, false, true), TIE(false, false),
    // ── دفعة جديدة: جرف أوراق ورمي صنارة وعصر قماشة وصبّ من إبريق وتمشيط شعر وضربة سوط ──
    RAKE, CAST(false, false, true), WRING, POUR, BRUSH, WHIP(false, false, true),
    // ── دفعة جديدة: نسج وتسلّق سُلَّم وتثبيت أوتاد وتلميع وقفز حواجز وقرص خزنة ──
    WEAVE, LADDER, STAKE(false, false, true), POLISH, HURDLE(false, false, true), DIAL,
    // ── دفعة جديدة: حياكة ورمي قوس وقرع جرس ونخل ومسح رفّ عالٍ وتحليق ──
    KNIT, ARCHER(false, false, true), BELLRING, SIEVE, SHELFWIPE, GLIDE,
    // ── دفعة جديدة: قطف من غصن ونحت الخشب وإشعال النار ورسم على جدار واستطلاع بمنظار وقيادة أوركسترا ──
    PLUCK, CARVE, STOKE(false, false, true), SKETCH, SCOUT, CONDUCT,
    // ── دفعة جديدة: منفاخ دراجة وخزّاف ودفع تايتشي وتطيير طائرة ورقية ومسّاحة زجاج ورفع صناديق ──
    PUMP, POTTERY, TAICHI, KITE, SQUEEGEE, STACK,
    // ── دفعة جديدة: عزف الكمان ومبارزة بالسيف ولحام ورقص فلامنكو وقرع طبلة وتجديف بالمجذاف ──
    VIOLIN, FENCE(false, false, true), WELD, FLAMENCO, DRUM, PADDLE,
    // ── دفعة جديدة: رمي الرمح وعزف القيثارة وحلب البقرة والتزلج بالعصي وعزف البوق وجزّ الصوف ──
    JAVELIN(false, false, true), HARP, MILK, SKI, TRUMPET, SHEAR,
    // ── مكتبة 150 حركة: 30 إيماءة ذراع × 5 وقفات (المنطق في StickMoves.kt) ──
    M001(false, false, true), M002(false, false, true), M003(false, false, true), M004(false, false, true), M005(false, false, true),
    M006(false, false, true), M007(false, false, true), M008(false, false, true), M009(false, false, true), M010(false, false, true),
    M011(false, false, true), M012(false, false, true), M013(false, false, true), M014(false, false, true), M015(false, false, true),
    M016(false, false, true), M017(false, false, true), M018(false, false, true), M019(false, false, true), M020(false, false, true),
    M021(false, false, true), M022(false, false, true), M023(false, false, true), M024(false, false, true), M025(false, false, true),
    M026(false, false, true), M027(false, false, true), M028(false, false, true), M029(false, false, true), M030(false, false, true),
    M031(false, false, true), M032(false, false, true), M033(false, false, true), M034(false, false, true), M035(false, false, true),
    M036(false, false, true), M037(false, false, true), M038(false, false, true), M039(false, false, true), M040(false, false, true),
    M041(false, false, true), M042(false, false, true), M043(false, false, true), M044(false, false, true), M045(false, false, true),
    M046(false, false, true), M047(false, false, true), M048(false, false, true), M049(false, false, true), M050(false, false, true),
    M051(false, false, true), M052(false, false, true), M053(false, false, true), M054(false, false, true), M055(false, false, true),
    M056(false, false, true), M057(false, false, true), M058(false, false, true), M059(false, false, true), M060(false, false, true),
    M061(false, false, true), M062(false, false, true), M063(false, false, true), M064(false, false, true), M065(false, false, true),
    M066(false, false, true), M067(false, false, true), M068(false, false, true), M069(false, false, true), M070(false, false, true),
    M071(false, false, true), M072(false, false, true), M073(false, false, true), M074(false, false, true), M075(false, false, true),
    M076(false, false, true), M077(false, false, true), M078(false, false, true), M079(false, false, true), M080(false, false, true),
    M081(false, false, true), M082(false, false, true), M083(false, false, true), M084(false, false, true), M085(false, false, true),
    M086(false, false, true), M087(false, false, true), M088(false, false, true), M089(false, false, true), M090(false, false, true),
    M091(false, false, true), M092(false, false, true), M093(false, false, true), M094(false, false, true), M095(false, false, true),
    M096(false, false, true), M097(false, false, true), M098(false, false, true), M099(false, false, true), M100(false, false, true),
    M101(false, false, true), M102(false, false, true), M103(false, false, true), M104(false, false, true), M105(false, false, true),
    M106(false, false, true), M107(false, false, true), M108(false, false, true), M109(false, false, true), M110(false, false, true),
    M111(false, false, true), M112(false, false, true), M113(false, false, true), M114(false, false, true), M115(false, false, true),
    M116(false, false, true), M117(false, false, true), M118(false, false, true), M119(false, false, true), M120(false, false, true),
    M121(false, false, true), M122(false, false, true), M123(false, false, true), M124(false, false, true), M125(false, false, true),
    M126(false, false, true), M127(false, false, true), M128(false, false, true), M129(false, false, true), M130(false, false, true),
    M131(false, false, true), M132(false, false, true), M133(false, false, true), M134(false, false, true), M135(false, false, true),
    M136(false, false, true), M137(false, false, true), M138(false, false, true), M139(false, false, true), M140(false, false, true),
    M141(false, false, true), M142(false, false, true), M143(false, false, true), M144(false, false, true), M145(false, false, true),
    M146(false, false, true), M147(false, false, true), M148(false, false, true), M149(false, false, true), M150(false, false, true)
}

object StickAnims {
    private const val TAU = 6.2831853f
    private fun w(t: Float, hz: Float, ph: Float = 0f) = sin((t * hz + ph) * TAU)
    private fun ease(x: Float): Float { val c = x.coerceIn(0f, 1f); return c * c * (3f - 2f * c) }

    /** يضبط الوضعية للحركة [a] عند الزمن t (بالثواني منذ بداية الحركة). */
    fun apply(a: SAnim, t: Float, p: SPose) {
        p.reset()
        p.front = a.front
        if (a.ordinal >= SAnim.M001.ordinal) {
            StickMoves.apply(a.ordinal - SAnim.M001.ordinal, t, p)
            return
        }
        when (a) {
            SAnim.IDLE -> {
                val b = w(t, 0.5f)
                p.nSa = 4f + b * 2f; p.fSa = -4f - b * 2f; p.nEb = 8f; p.fEb = 8f
                p.nHa = 3f; p.fHa = -3f; p.lean = b * 0.8f
            }
            SAnim.WALK -> walk(t, 1.1f, 28f, 22f, 1.2f, p)
            SAnim.RUN -> {
                walk(t, 2.1f, 48f, 55f, 1.8f, p)
                p.lean = 14f; p.nEb = 80f; p.fEb = 80f
                p.lift = max(0f, w(t, 4.2f)) * 3f
            }
            SAnim.WAVE -> {
                val e = ease(t / 0.3f)
                p.nSa = 150f * e + 4f; p.nEb = 0f + w(t, 2.6f) * 28f * e; p.thumb = false
                p.fSa = 5f; p.lean = 0f; p.nHa = 3f; p.fHa = -3f
            }
            SAnim.JUMP -> {
                val u = (t / 0.7f).coerceIn(0f, 1f)
                val h = 4f * u * (1f - u) * 15f
                p.lift = h; p.nSa = 140f * (1f - abs(2 * u - 1f)) + 10f; p.fSa = p.nSa
                p.nHa = 25f * (1f - u); p.nKb = 50f; p.fHa = -10f; p.fKb = 40f
                p.lean = -4f
            }
            SAnim.CHEER -> {
                val b = w(t, 2.2f)
                p.nSa = 160f + b * 12f; p.fSa = 160f - b * 12f; p.nEb = 10f; p.fEb = 10f
                p.lift = max(0f, b) * 7f; p.nKb = 12f * max(0f, -b); p.fKb = p.nKb
                p.nHa = 6f; p.fHa = -6f
            }
            SAnim.DANCE -> {
                val b = w(t, 1.8f); val c = w(t, 0.9f)
                p.nSa = 95f + b * 55f; p.fSa = 95f - b * 55f; p.nEb = -30f * b; p.fEb = 30f * b
                p.nHa = c * 18f; p.fHa = -c * 18f; p.nKb = 20f * max(0f, c); p.fKb = 20f * max(0f, -c)
                p.lean = c * 6f; p.head = -c * 10f; p.lift = abs(b) * 4f
            }
            SAnim.MINE -> {
                val sw = w(t, 1.6f)
                val u = (sw + 1f) / 2f
                p.nSa = 40f + 150f * u * u; p.nEb = 20f - 40f * (1f - u); p.fSa = p.nSa - 8f; p.fEb = p.nEb
                p.lean = 6f + 12f * (1f - u); p.nHa = 14f; p.fHa = -10f; p.nKb = 10f
            }
            SAnim.POINT -> {
                val e = ease(t / 0.25f)
                p.nSa = 90f * e + 5f; p.nEb = 0f; p.fSa = 6f; p.lean = 3f; p.nHa = 3f; p.fHa = -3f
            }
            SAnim.SHRUG -> {
                val e = ease(t / 0.25f); val b = w(t, 2f) * 0.5f + 0.5f
                p.nSa = 45f * e; p.fSa = 45f * e; p.nEb = 105f * e; p.fEb = 105f * e
                p.lift = 1.5f * e * b; p.head = 8f * w(t, 1f)
            }
            SAnim.CLAP -> {
                val c = w(t, 3.2f) * 0.5f + 0.5f
                p.nSa = 80f; p.fSa = 80f; p.nEb = 62f + 28f * (1f - c); p.fEb = 62f + 28f * (1f - c)
                p.lift = c * 1.2f
            }
            SAnim.BOW -> {
                val u = (t / 1.3f).coerceIn(0f, 1f)
                val k = sin(u * 3.1416f)
                p.lean = 62f * k; p.head = 20f * k; p.nSa = 20f * k; p.fSa = 15f * k
                p.nHa = -8f * k; p.fHa = 8f * k
            }
            SAnim.SIT -> {
                p.nHa = 88f; p.fHa = 88f; p.nKb = 80f; p.fKb = 80f
                p.nSa = 35f; p.nEb = 30f; p.fSa = 25f; p.fEb = 30f
                p.lean = 3f + w(t, 0.4f)
            }
            SAnim.SLEEP -> {
                p.rot = -90f; p.dx = 9f; p.nSa = 20f; p.fSa = 10f; p.nHa = 6f; p.fHa = -4f
                p.nKb = 18f; p.fKb = 24f; p.lean = 0f
            }
            SAnim.SCARED -> {
                val s = w(t, 9f) * 1.2f
                p.nSa = 120f; p.fSa = 120f; p.nEb = 100f; p.fEb = 100f
                p.nHa = 12f; p.fHa = -12f; p.nKb = 25f; p.fKb = 25f; p.dx = s; p.lean = -6f
            }
            SAnim.LAUGH -> {
                val b = w(t, 4f)
                p.lean = -8f + b * 6f; p.nSa = 40f; p.fSa = 40f; p.nEb = 70f; p.fEb = 70f
                p.lift = max(0f, b) * 2.5f; p.head = -12f
            }
            SAnim.THINK -> {
                p.nSa = 95f; p.nEb = 135f; p.fSa = 50f; p.fEb = 100f; p.head = 8f + w(t, 0.6f) * 3f
                p.lean = 3f; p.nHa = 4f; p.fHa = -4f
            }
            SAnim.FLEX -> {
                val e = ease(t / 0.3f); val b = w(t, 1.8f) * 0.5f + 0.5f
                p.nSa = 90f * e; p.fSa = 90f * e; p.nEb = (150f + 8f * b) * e; p.fEb = (150f + 8f * b) * e
                p.nHa = 10f; p.fHa = -10f
            }
            SAnim.FALL -> {
                val u = ease(t / 0.55f)
                p.rot = -90f * u; p.nSa = 150f * u; p.fSa = 110f * u; p.nHa = 20f * u; p.fHa = -15f * u
                p.nKb = 20f * u; p.dx = 9f * u
            }
            SAnim.SALUTE -> {
                val e = ease(t / 0.2f)
                p.nSa = 135f * e; p.nEb = 100f * e; p.fSa = 4f; p.nHa = 3f; p.fHa = -3f
            }
            SAnim.THUMBS -> {
                val e = ease(t / 0.2f); val b = w(t, 2f)
                p.nSa = 85f * e; p.nEb = 80f * e; p.fSa = 4f; p.thumb = true; p.lift = max(0f, b) * 1.5f
            }
            SAnim.FACEPALM -> {
                p.nSa = 110f; p.nEb = 130f; p.fSa = 6f; p.head = 14f; p.lean = 5f
                p.dx = w(t, 0.7f) * 0.5f
            }
            SAnim.BECKON -> {
                p.nSa = 100f; p.nEb = 20f + w(t, 2.4f) * 45f; p.fSa = 5f
            }
            SAnim.STOP -> {
                val e = ease(t / 0.2f)
                p.nSa = 100f * e; p.nEb = 5f; p.fSa = 4f; p.lean = -3f * e
            }
            SAnim.HEART -> {
                val b = w(t, 1.2f) * 0.5f + 0.5f
                p.nSa = 150f; p.fSa = 150f; p.nEb = 80f + 10f * b; p.fEb = 80f + 10f * b
            }
            SAnim.PEACE -> {
                val e = ease(t / 0.2f)
                p.nSa = 150f * e; p.nEb = 20f; p.fSa = 4f; p.head = -6f * e
            }
            SAnim.KISS -> {
                val u = (t / 1f).coerceIn(0f, 1f)
                p.nSa = 120f * (1f - u * 0.3f); p.nEb = 100f - 70f * u; p.head = -6f; p.lean = -3f
                p.lift = if (u > 0.5f) 2f else 0f
            }
            SAnim.HIGHFIVE -> {
                val e = ease(t / 0.25f)
                p.nSa = 165f * e; p.nEb = 0f; p.fSa = 4f; p.lean = 4f; p.nHa = 4f; p.fHa = -4f
            }
            SAnim.HUG -> {
                val e = ease(t / 0.4f)
                p.nSa = 80f * e; p.fSa = 80f * e; p.nEb = 30f * e; p.fEb = 30f * e; p.lean = 8f * e
                p.nHa = 6f; p.fHa = -6f
            }
            SAnim.PUSH -> {
                p.lean = 22f; p.nSa = 90f; p.fSa = 88f; p.nEb = 0f; p.fEb = 0f
                p.nHa = 30f + w(t, 2f) * 4f; p.fHa = -22f; p.nKb = 8f; p.fKb = 25f
            }
            SAnim.CARRIED -> {
                val s = w(t, 1.6f)
                p.nSa = 165f + s * 10f; p.fSa = 165f - s * 10f; p.nHa = s * 10f; p.fHa = -s * 10f
                p.nKb = 20f; p.fKb = 25f; p.dx = 0f; p.lift = 0f
            }
            SAnim.GETUP -> {
                val u = ease(t / 0.6f)
                p.dx = 9f * (1f - u); p.rot = -90f * (1f - u); p.nSa = 40f * (1f - u); p.fSa = 20f * (1f - u)
                p.lean = 12f * sin(u * 3.1416f)
            }
            SAnim.SPIN -> {
                val b = w(t, 1.6f)
                p.nSa = 90f; p.fSa = 90f; p.nEb = 0f; p.fEb = 0f; p.lift = 3f + abs(b) * 5f
                p.nHa = 8f; p.fHa = -8f
                p.front = b > 0f // التبديل يعطي إحساس الدوران
            }
            SAnim.NOD -> {
                val b = w(t, 2f)
                p.head = 12f * b; p.nSa = 4f; p.fSa = -4f; p.nEb = 8f; p.fEb = 8f
            }
            SAnim.LOOKAROUND -> {
                val b = w(t, 0.7f)
                p.head = 10f * b; p.nSa = 5f; p.fSa = -3f; p.nEb = 20f; p.fEb = 15f; p.dx = b * 0.8f
            }

            SAnim.FSTANCE, SAnim.SHUFFLE -> {
                val b = w(t, 1.7f)
                val sh = if (a == SAnim.SHUFFLE) w(t, 4.2f) * 9f else 0f
                p.lean = 9f + b * 1.2f; p.nHa = 28f + sh; p.nKb = 26f; p.fHa = -22f - sh; p.fKb = 22f
                p.nSa = 78f + b * 3f; p.nEb = 92f; p.fSa = 66f; p.fEb = 104f
            }
            SAnim.WINDUP -> {
                val u = ease(t / 0.3f)
                p.nSa = 165f * u + 78f * (1f - u); p.nEb = 25f * u + 92f * (1f - u)
                p.fSa = 66f * (1f - u) + 40f * u; p.fEb = 100f
                p.lean = 9f - 19f * u; p.nHa = 22f; p.nKb = 30f; p.fHa = -18f; p.fKb = 26f
            }
            SAnim.LUNGE -> {
                p.nSa = 150f; p.nEb = 10f; p.fSa = -30f; p.fEb = 10f
                p.lean = 26f; p.nHa = 42f; p.nKb = 0f; p.fHa = -38f; p.fKb = 34f; p.lift = 2f
            }
            SAnim.SLASH -> {
                val u = ease(t / 0.2f)
                p.nSa = 165f - 115f * u; p.nEb = 25f * (1f - u); p.fSa = 40f + 40f * u; p.fEb = 60f
                p.lean = -6f + 30f * u; p.nHa = 36f; p.nKb = 8f; p.fHa = -28f; p.fKb = 24f
            }
            SAnim.KICK -> {
                val u = sin(3.1416f * (t / 0.42f).coerceIn(0f, 1f))
                p.nHa = 104f * u; p.nKb = 55f * (1f - u); p.fHa = -6f; p.fKb = 8f
                p.lean = -16f * u; p.nSa = 60f * u; p.fSa = -35f * u; p.nEb = 30f; p.fEb = 30f
            }
            SAnim.HIT -> {
                val k = 1f - 0.6f * ease(t / 0.5f)
                p.lean = -30f * k; p.head = -26f * k; p.nSa = 135f * k; p.fSa = 95f * k; p.nEb = 30f; p.fEb = 30f
                p.nKb = 22f * k; p.nHa = -8f * k; p.fHa = 10f * k
            }
            SAnim.BLOCK -> {
                p.nSa = 108f; p.nEb = 118f; p.fSa = 102f; p.fEb = 112f; p.lean = -5f
                p.nHa = 26f; p.nKb = 24f; p.fHa = -26f; p.fKb = 20f
                p.dx = if (t < 0.18f) w(t, 22f) * 0.8f else 0f
            }
            SAnim.FLYBACK -> {
                val u = (t / 0.8f).coerceIn(0f, 1f)
                p.lift = 4f * u * (1f - u) * 17f
                p.rot = -90f * ease(u) - 28f * sin(3.1416f * u)
                p.nSa = 150f; p.fSa = 120f; p.nHa = 24f; p.fHa = -16f; p.nKb = 20f; p.dx = 9f * u
            }
            SAnim.KOED -> {
                p.rot = -90f; p.dx = 9f; p.nSa = 100f; p.fSa = 70f; p.nHa = 14f; p.fHa = -10f
                p.nKb = 16f; p.fKb = 30f; p.lean = w(t, 0.5f) * 1.2f
            }
            SAnim.CHARGE -> {
                p.nHa = 30f; p.nKb = 56f; p.fHa = -28f; p.fKb = 50f; p.lean = 14f
                p.nSa = 26f; p.nEb = 40f; p.fSa = 18f; p.fEb = 40f; p.dx = w(t, 26f) * 0.8f
            }
            SAnim.BEAM -> {
                val k = ease(t / 0.15f)
                p.lean = -10f * k + w(t, 20f) * 1.4f; p.nSa = 92f * k; p.fSa = 95f * k; p.nEb = -2f; p.fEb = -2f
                p.nHa = 38f; p.fHa = -32f; p.nKb = 10f; p.fKb = 20f; p.dx = w(t, 27f) * 0.6f
            }
            SAnim.SLAM -> {
                val u = (t / 0.62f).coerceIn(0f, 1f)
                p.lift = 30f * sin(3.1416f * u)
                val down = ease((u - 0.72f) / 0.28f)
                p.nSa = 172f - 118f * down; p.nEb = 8f; p.fSa = 150f - 90f * down; p.fEb = 20f
                p.nHa = 40f; p.nKb = 62f * (1f - down); p.fHa = -10f; p.fKb = 70f * (1f - down)
                p.lean = -6f + 34f * down
            }
            SAnim.VICTORY -> {
                val b = w(t, 1.3f)
                p.nSa = 172f; p.nEb = 4f; p.fSa = 24f; p.fEb = 20f; p.lean = -7f
                p.lift = max(0f, b) * 3f; p.nHa = 10f; p.fHa = -10f
            }
            SAnim.SPINATK -> {
                val b = w(t, 7f)
                p.nSa = 90f; p.fSa = 90f; p.nEb = 0f; p.fEb = 0f; p.lift = 5f
                p.nHa = 20f; p.fHa = -20f; p.nKb = 30f; p.fKb = 30f; p.front = b > 0f
            }
            SAnim.TIRED -> {
                val b = w(t, 0.5f)
                p.lean = 10f + b * 2f; p.head = 14f; p.nSa = -2f; p.fSa = -6f; p.nEb = 5f; p.fEb = 5f
                p.nHa = 4f; p.fHa = -4f
            }

            // ── حركات سينمائية: المعنى من الجسد وحده (ترقّب → ضربة → متابعة) ──
            SAnim.PROWL -> { // تسلل منخفض بطيء: ترقّب قبل الغارة
                val b = w(t, 1.1f)
                p.lean = 18f + b * 3f; p.nHa = 34f + b * 10f; p.nKb = 58f; p.fHa = -30f; p.fKb = 64f
                p.nSa = 30f - b * 8f; p.nEb = 70f; p.fSa = 22f + b * 8f; p.fEb = 82f
                p.dx = w(t, 2.2f) * 1.2f
            }
            SAnim.TENSE -> { // قوة مشدودة: قبضتان ترتجفان، رقبة مفتوحة
                val s = w(t, 11f)
                p.nSa = 96f; p.fSa = 96f; p.nEb = 128f + s * 4f; p.fEb = 128f - s * 4f
                p.lean = 6f; p.nHa = 20f; p.fHa = -20f; p.nKb = 16f; p.fKb = 16f
            }
            SAnim.BACKFLIP -> { // شقلبة خلفية كاملة حول الورك
                val u = (t / 0.62f).coerceIn(0f, 1f)
                p.rot = -360f * ease(u)
                p.lift = 22f * sin(3.1416f * u)
                p.nSa = 150f * (1f - u) + 20f * u; p.fSa = p.nSa
                p.nKb = 70f * (1f - abs(2f * u - 1f)); p.fKb = p.nKb
                p.nHa = 18f; p.fHa = -18f
            }
            SAnim.DODGE -> { // تلقاء سريع للخلف: خطوة واحدة ملتوية
                val u = (t / 0.28f).coerceIn(0f, 1f)
                val k = sin(3.1416f * u)
                p.lean = -34f * k; p.dx = -10f * k
                p.nSa = 60f * k + 20f * (1f - k); p.fSa = 40f * k
                p.nEb = 80f; p.fEb = 90f; p.nHa = 24f; p.fKb = 40f * k + 12f
                p.head = -10f * k
            }
            SAnim.COMBO -> { // ضربتان متتاليتان: وجهة ثم عرضية
                val u = (t / 0.5f).coerceIn(0f, 1f)
                val swing = if (u < 0.5f) ease(u * 4f) else ease((1f - u) * 4f)
                val v = if (u < 0.5f) 1f else 0.6f
                p.nSa = 150f - 110f * swing * v; p.nEb = 24f * (1f - swing)
                p.fSa = 40f + 50f * swing * v; p.lean = -4f + 26f * swing
                p.nHa = 34f; p.nKb = 10f; p.fHa = -26f; p.fKb = 26f
            }
            SAnim.SLIDE -> { // انزلاق على الورك بقدم ممدودة
                p.rot = -68f; p.dx = 6f
                p.fHa = 78f; p.fKb = 4f; p.nHa = 30f; p.nKb = 66f
                p.nSa = 30f; p.fSa = 130f; p.fEb = 40f; p.lean = -6f
            }
            SAnim.HANDSTAND -> { // وقوف على اليدين: جسم مقلوب ثابت مع توازن طفيف
                p.rot = 180f; p.nSa = 172f; p.fSa = 172f; p.nEb = 4f; p.fEb = 4f
                p.nHa = 6f + w(t, 1.3f) * 3f; p.fHa = -6f - w(t, 1.3f) * 3f
                p.head = -6f
            }
            SAnim.MEDITATE -> { // جلوس التأمل: أرجل متشابكة ويانعة على الركبتين
                p.nHa = 96f; p.fHa = 96f; p.nKb = 79f; p.fKb = 79f
                p.nSa = 26f; p.nEb = 58f; p.fSa = 22f; p.fEb = 58f
                p.lean = 1f + w(t, 0.3f) * 0.8f; p.head = -4f + w(t, 0.3f) * 2f
            }
            SAnim.PAT -> { // ربّة على الكتف: يد قريبة تنخفض بلطف بإيقاع
                val b = w(t, 2.6f) * 0.5f + 0.5f
                p.nSa = 96f; p.nEb = 96f - 14f * b; p.fSa = 4f
                p.lean = 7f; p.head = 5f; p.nHa = 6f; p.fHa = -4f
            }
            SAnim.RISE -> { // نهوض بطولي: يبدأ راكعاً ويرتفع مع فتح الصدر
                val u = ease(t / 0.9f)
                p.lean = 34f * (1f - u) - 6f * u; p.head = 12f * (1f - u) - 8f * u
                p.nSa = 60f * (1f - u) + 10f * u; p.fSa = 55f * (1f - u) - 6f * u
                p.nEb = 40f * (1f - u) + 6f; p.fEb = p.nEb
                p.nHa = 40f * (1f - u) + 4f * u; p.nKb = 60f * (1f - u)
                p.fHa = -40f * (1f - u) - 4f * u; p.fKb = 60f * (1f - u)
                p.lift = 1.5f * sin(3.1416f * u)
            }

            SAnim.CROUCH -> { // على أربع: ظهر منحنٍ يهيئ القفز فوقه
                val b = w(t, 0.8f)
                p.lean = 68f + b * 2f; p.head = -42f
                p.nSa = -4f + b * 2f; p.nEb = 6f; p.fSa = -2f - b * 2f; p.fEb = 8f
                p.nHa = -58f + b * 3f; p.nKb = 78f; p.fHa = -50f - b * 3f; p.fKb = 74f
            }
            SAnim.VAULT -> { // قفزة فوق ظهر: دفع باليدين ثم حبو الرجلين
                val u = (t / 0.58f).coerceIn(0f, 1f)
                val k = sin(3.1416f * u)
                p.lift = 25f * k
                p.lean = 24f + 46f * k; p.head = -30f * k
                p.nSa = 62f * k; p.fSa = 54f * k; p.nEb = 12f * k; p.fEb = 14f * k
                p.nHa = -68f * k; p.fHa = -54f * k; p.nKb = 80f * k; p.fKb = 70f * k
                p.dx = 6f * ease(u)
            }
            SAnim.TUG -> { // شدّ الحبل: ميل خلفي وشدّتان بإيقاع
                val pull = max(0f, w(t, 0.75f))
                p.lean = -18f - 8f * pull
                p.nSa = 84f - 12f * pull; p.fSa = 80f - 12f * pull
                p.nEb = -8f + 20f * pull; p.fEb = -6f + 20f * pull
                p.nHa = 26f - 12f * pull; p.fHa = -8f - 16f * pull
                p.nKb = 24f + 6f * pull; p.fKb = 34f + 10f * pull
                p.dx = -1.6f * pull
            }
            SAnim.CATCH -> { // التقاط الساقط: ذراعان تندفعان للأعلى ثم تنثنيان تحت الوزن
                val u = (t / 0.9f).coerceIn(0f, 1f)
                val reach = ease(u / 0.45f)
                val give = ease((u - 0.55f) / 0.45f)
                p.lean = -8f * reach + 15f * give
                p.nSa = 18f + 132f * reach - 22f * give; p.fSa = p.nSa - 6f
                p.nEb = 10f - 6f * give; p.fEb = p.nEb
                p.nHa = 8f; p.fHa = -6f; p.nKb = 10f + 24f * give; p.fKb = 8f + 20f * give
            }
            SAnim.STRUT -> { // مشية الفخر: صدر مفتوح وكتفان يتمايلان
                val c = w(t, 0.575f); val b = w(t, 1.15f)
                p.lean = -6f + c * 2f; p.head = -3f
                p.nSa = 28f + b * 10f; p.fSa = 26f - b * 10f
                p.nEb = 64f + b * 8f; p.fEb = 60f - b * 8f
                p.nHa = 16f * c; p.fHa = -16f * c
                p.nKb = 20f * max(0f, -c); p.fKb = 20f * max(0f, c)
                p.lift = abs(c) * 2.5f; p.dx = c * 1.2f
            }
            SAnim.STOMP -> { // تحدٍّ: رفع ركبة وذراعين، ثم دقّ الأرض، ثم استقرار بصدر مفتوح
                val up = ease(t / 0.34f)
                val down = ease((t - 0.34f) / 0.16f)
                val settle = ease((t - 0.50f) / 0.35f)
                p.lift = 5f * up - 5f * down
                p.nHa = 56f * up - 62f * down + 8f * settle
                p.nKb = 80f * up - 82f * down + 8f * settle
                p.fHa = -6f * up + 6f * down; p.fKb = 12f * up
                p.lean = -8f * up + 20f * down - 16f * settle
                p.head = -4f * up + 8f * down
                p.nSa = -26f * up + 78f * down - 50f * settle
                p.fSa = p.nSa - 8f
                p.nEb = 18f * up + 10f * down + 6f * settle; p.fEb = p.nEb
            }
            SAnim.ROLL -> { // شقلبة أرضية: انطواء ثم دورة كاملة حول الورك ثم فتح
                val c = ease(t / 0.20f) * (1f - ease((t - 0.66f) / 0.29f))
                p.rot = 360f * ease((t - 0.12f) / 0.62f)
                p.lean = 58f * c; p.head = -34f * c
                p.nHa = 62f * c; p.nKb = 82f * c; p.fHa = 58f * c; p.fKb = 80f * c
                p.nSa = 85f * c; p.nEb = 115f * c; p.fSa = 80f * c; p.fEb = 110f * c
                p.lift = 2.5f * sin(3.1416f * c)
            }
            SAnim.TOSS -> { // رمية عالية: سحب للخلف ثم دفع للأعلى ثم متابعة بانحناء
                val a1 = ease(t / 0.26f)
                val a2 = ease((t - 0.28f) / 0.16f)
                val a3 = ease((t - 0.52f) / 0.32f)
                p.lean = -12f * a1 + 26f * a2 - 18f * a3
                p.head = -5f * a1 + 6f * a2 - 3f * a3
                p.nSa = -28f * a1 + 168f * a2 - 66f * a3
                p.fSa = p.nSa - 8f
                p.nEb = 32f * a1 + 4f * a2 + 26f * a3; p.fEb = p.nEb
                p.nHa = 12f * a1 - 14f * a2 + 6f * a3
                p.fHa = -10f * a1 + 18f * a2 - 6f * a3
                p.nKb = 22f * a1; p.fKb = 18f * a1
                p.lift = 1.5f * a2 - 1.5f * a3
            }
            SAnim.DUCK -> { // انحناء سريع تحت عائق ثم ارتفاع: نزول ثم صعود بلا توقف
                val u = ease(t / 0.20f) * (1f - ease((t - 0.40f) / 0.30f))
                p.lean = 54f * u; p.head = -22f * u
                p.nHa = 48f * u; p.nKb = 80f * u; p.fHa = 42f * u; p.fKb = 78f * u
                p.nSa = 72f * u; p.nEb = 108f * u; p.fSa = 66f * u; p.fEb = 104f * u
            }
            SAnim.MARCH -> { // مسيرة: ركبة عالية وذراع معاكس وإيقاع ثابت
                val ph = w(t, 1.7f)
                p.nHa = 36f * ph; p.fHa = -36f * ph
                p.nKb = 74f * max(0f, ph); p.fKb = 74f * max(0f, -ph)
                p.nSa = 30f - 26f * ph; p.fSa = 30f + 26f * ph
                p.nEb = 70f + 12f * ph; p.fEb = 70f - 12f * ph
                p.lean = -3f; p.head = -2f; p.lift = abs(ph) * 2.5f
            }
            SAnim.STRETCH -> { // تمدّد: ذراعان للأعلى وميل جانبي بطيء ثم عودة
                val b = w(t, 0.45f); val s = w(t, 0.9f, 0.25f)
                p.nSa = 162f + 6f * b; p.fSa = 162f - 6f * b
                p.nEb = 4f + 3f * s; p.fEb = 8f - 3f * s
                p.lean = 8f * b; p.head = -4f * b; p.dx = 1.2f * b
                p.nHa = 5f; p.fHa = -5f; p.lift = 1.2f + max(0f, b)
            }
            SAnim.TIPTOE -> { // تسلّل: انخفاض حذر ثم خطوات قصيرة على أطراف الأصابع ثم استقرار
                val low = ease(t / 0.34f) * (1f - ease((t - 1.35f) / 0.45f))
                val st = w(t, 1.9f)
                val up = max(0f, st); val dn = max(0f, -st)
                p.lean = 17f * low; p.head = -9f * low
                p.nSa = (26f + 5f * st) * low; p.nEb = 52f * low
                p.fSa = (24f - 5f * st) * low; p.fEb = 50f * low
                p.nHa = (24f + 6f * up) * low; p.nKb = (44f + 10f * up) * low
                p.fHa = (22f + 6f * dn) * low; p.fKb = (42f + 10f * dn) * low
                p.lift = 1.2f * abs(st) * low
            }
            SAnim.PUSHUP -> { // تمرين الضغط: نزول إلى وضع الضغط، دفعتان، ثم وقوف منتصر
                val on = ease(t / 0.36f) * (1f - ease((t - 1.20f) / 0.40f))
                val rep = ease((t - 0.40f) / 0.16f) * (1f - ease((t - 0.56f) / 0.16f)) +
                        ease((t - 0.74f) / 0.16f) * (1f - ease((t - 0.90f) / 0.16f))
                p.lean = 78f * on; p.head = -44f * on
                p.nSa = 8f * on; p.fSa = 10f * on
                p.nEb = (10f + 46f * rep) * on; p.fEb = (12f + 46f * rep) * on
                p.nHa = -12f * on; p.fHa = -14f * on
                p.nKb = 10f * on; p.fKb = 8f * on
            }
            SAnim.ROPE -> { // قفز الحبل: وثبات سريعة صغيرة واليدان تدوران مع الحبل
                val on = ease(t / 0.24f) * (1f - ease((t - 1.55f) / 0.35f))
                val j = max(0f, w(t, 2.4f))
                val sw = w(t, 2.4f, 0.25f)
                p.lift = 4.5f * j * on
                p.nKb = (10f + 24f * (1f - j)) * on; p.fKb = (12f + 24f * (1f - j)) * on
                p.nHa = (4f + 6f * j) * on; p.fHa = (2f + 6f * j) * on
                p.nSa = 34f * on + 16f * sw * on; p.fSa = 34f * on - 16f * sw * on
                p.nEb = 46f * on; p.fEb = 46f * on
                p.lean = (5f - 4f * j) * on; p.head = -3f * on
            }
            SAnim.PULL -> { // سحب ثقيل: التقاط ثم شدّتان يعتمد فيهما على وزن الجسم
                val grab = ease(t / 0.30f) * (1f - ease((t - 1.55f) / 0.40f))
                val h1 = ease((t - 0.34f) / 0.28f) * (1f - ease((t - 0.78f) / 0.26f))
                val h2 = ease((t - 0.92f) / 0.28f) * (1f - ease((t - 1.36f) / 0.26f))
                val h = maxOf(h1, h2)
                p.lean = 24f * grab - 40f * h
                p.head = -8f * grab + 12f * h
                p.nSa = 84f * grab - 48f * h; p.fSa = 80f * grab - 46f * h
                p.nEb = 8f * grab + 40f * h; p.fEb = 12f * grab + 38f * h
                p.nHa = 34f * grab - 30f * h; p.fHa = 30f * grab - 28f * h
                p.nKb = 46f * grab - 26f * h; p.fKb = 40f * grab - 24f * h
                p.dx = 2.5f * h
            }
            SAnim.WOBBLE -> { // فقدان التوازن: ميلان يتأرجح وذراعان تدوران ثم استعادة الوقوف
                val amp = ease(t / 0.16f) * (1f - ease((t - 1.25f) / 0.45f))
                val s = w(t, 0.55f)
                val w1 = w(t, 1.2f); val w2 = w(t, 1.2f, 0.5f)
                p.lean = 16f * s * amp; p.head = -9f * s * amp
                p.nSa = (132f + 58f * w1) * amp; p.fSa = (132f + 58f * w2) * amp
                p.nEb = 34f * amp; p.fEb = 34f * amp
                p.nHa = (14f + 12f * s) * amp; p.fHa = (-14f + 12f * s) * amp
                p.nKb = (20f + 14f * abs(s)) * amp; p.fKb = (18f + 14f * abs(s)) * amp
                p.dx = 3.5f * s * amp; p.lift = 0.8f * abs(s) * amp
            }
            SAnim.DUSTOFF -> { // نفض الغبار: فرش الكتفين بضربات قصيرة متعاقبة ثم وقفة مستقيمة
                val on = ease(t / 0.24f) * (1f - ease((t - 1.30f) / 0.35f))
                val b = w(t, 2.8f)
                p.nSa = (92f + 24f * b) * on; p.nEb = (86f + 28f * b) * on
                p.fSa = (92f - 24f * b) * on; p.fEb = (86f - 28f * b) * on
                p.nHa = 6f * on; p.fHa = -6f * on
                p.lean = (5f + 2f * b) * on; p.head = (-5f + 3f * b) * on
            }
            SAnim.SCRATCH -> { // حكّ الرأس: يد إلى قمة الرأس بحركة حكّ، والأخرى على الخاصرة
                val on = ease(t / 0.30f) * (1f - ease((t - 1.30f) / 0.40f))
                val sc = w(t, 3.4f)
                p.nSa = (124f + 6f * sc) * on; p.nEb = (100f + 10f * sc) * on
                p.fSa = 20f * on; p.fEb = 34f * on
                p.nHa = 9f * on; p.fHa = -9f * on
                p.lean = 9f * on; p.head = -11f * on + 3f * sc * on
                p.nKb = 11f * on; p.fKb = 6f * on
                p.dx = 1.6f * on
            }
            SAnim.KNEEL -> { // ركوع لشدّ الحذاء: نزول إلى ركبة، انحناء اليدين للأرض، ثم نهوض
                val on = ease(t / 0.42f) * (1f - ease((t - 1.30f) / 0.45f))
                val reach = ease((t - 0.46f) / 0.24f) * (1f - ease((t - 1.06f) / 0.24f))
                p.lean = 32f * on + 12f * reach; p.head = -14f * on - 8f * reach
                p.nHa = 64f * on; p.fHa = 34f * on
                p.nKb = 78f * on; p.fKb = 58f * on
                p.nSa = 30f * on + 34f * reach; p.fSa = 26f * on + 26f * reach
                p.nEb = 26f * on + 44f * reach; p.fEb = 22f * on + 38f * reach
            }
            SAnim.CARTWHEEL -> { // عجلة: انحناء ثم دورة كاملة حول الورك على الأذرع ثم هبوط
                val prep = ease(t / 0.16f) * (1f - ease((t - 0.90f) / 0.22f))
                val u = ((t - 0.16f) / 0.72f).coerceIn(0f, 1f)
                val spin = ease(u)
                p.rot = 360f * spin
                p.lift = 24f * sin(3.1416f * u)
                p.nSa = (150f + 14f * spin) * prep; p.fSa = (150f + 14f * spin) * prep
                p.nEb = 10f * prep; p.fEb = 10f * prep
                p.nHa = 52f * prep; p.fHa = -48f * prep
                p.nKb = 6f * prep; p.fKb = 4f * prep
                p.lean = 8f * prep * (1f - u)
                p.head = -4f * prep
            }
            SAnim.SKIP -> { // سكيب: وثبة على ساق تتناوب، الذراعان تتأرجحان عكسها
                val ph = w(t, 1.25f)
                val j = max(0f, w(t, 1.25f))
                p.lift = 9f * j
                p.nHa = 52f * max(0f, ph) - 16f * max(0f, -ph)
                p.fHa = -16f * ph
                p.nKb = 68f * max(0f, ph) + 8f
                p.fKb = 10f + 22f * max(0f, -ph)
                p.nSa = 18f + 52f * max(0f, -ph); p.fSa = 18f + 52f * max(0f, ph)
                p.nEb = 40f; p.fEb = 40f
                p.lean = 8f - 5f * j; p.head = -6f
                p.dx = 3.4f * ph
            }
            SAnim.CRAWL -> { // زحف منخفض: جسم مائل على الأطراف، تناوب ذراع وقدم
                val on = ease(t / 0.30f)
                val ph = w(t, 0.9f)
                val alt = max(0f, ph); val alt2 = max(0f, -ph)
                p.lean = (60f + 4f * abs(ph)) * on; p.head = -26f * on
                p.nHa = (16f + 16f * alt2) * on; p.fHa = (-6f + 16f * alt) * on
                p.nKb = (70f + 8f * alt) * on; p.fKb = (66f + 10f * alt2) * on
                p.nSa = (54f + 40f * alt) * on; p.fSa = (54f + 40f * alt2) * on
                p.nEb = (28f + 10f * alt2) * on; p.fEb = (28f + 10f * alt) * on
                p.lift = 1.4f * abs(ph) * on
                p.dx = 2.6f * ph * on
            }
            SAnim.SHIVER -> { // رجفة برد: كتفان مضمومان والذراعان على الصدر وارتجاف سريع
                val on = ease(t / 0.22f)
                val sh = w(t, 7.5f)
                p.nSa = (38f + 3f * sh) * on; p.fSa = (43f + 3f * sh) * on
                p.nEb = (118f + 4f * sh) * on; p.fEb = (122f + 4f * sh) * on
                p.nHa = 5f * on; p.fHa = -5f * on
                p.nKb = (14f + 2f * sh) * on; p.fKb = (16f - 2f * sh) * on
                p.lean = (7f + 2f * sh) * on; p.head = (9f + 2f * sh) * on
                p.dx = 1.3f * sh * on
                p.lift = 0.7f * max(0f, sh) * on
            }
            SAnim.KNOCK -> { // طرق باب: رفع اليد وطرقتان ثم إصغاء بانحناءة خفيفة
                val raise = ease(t / 0.22f) * (1f - ease((t - 1.15f) / 0.30f))
                val k1 = ease((t - 0.34f) / 0.08f) * (1f - ease((t - 0.44f) / 0.08f))
                val k2 = ease((t - 0.60f) / 0.08f) * (1f - ease((t - 0.70f) / 0.08f))
                val k = maxOf(k1, k2)
                val listen = ease((t - 0.86f) / 0.26f) * (1f - ease((t - 1.42f) / 0.30f))
                p.nSa = (96f - 6f * k) * raise; p.nEb = (62f - 34f * k) * raise
                p.fSa = 12f * raise; p.fEb = 28f * raise
                p.lean = 8f * raise + 5f * k + 12f * listen; p.head = 2f * raise - 3f * k + 10f * listen
                p.nKb = 10f * raise; p.fKb = 6f * raise
                p.nHa = 6f * raise; p.fHa = -6f * raise
                p.dx = 2.2f * k
            }
            SAnim.HOIST -> { // رفع ثقيل: نزول للقبض ثم شدّ إلى فوق الرأس وارتجاف الحِمل
                val bend = ease(t / 0.26f) * (1f - ease((t - 0.62f) / 0.22f))
                val up = ease((t - 0.66f) / 0.42f) * (1f - ease((t - 1.55f) / 0.40f))
                val strain = w(t, 6f) * up
                p.lean = 44f * bend - 7f * up; p.head = 10f * bend - 14f * up + 2f * strain
                p.nKb = 64f * bend + 7f * up; p.fKb = 60f * bend + 5f * up
                p.nHa = 26f * bend; p.fHa = 22f * bend
                p.nSa = (26f * bend + 168f * up); p.fSa = (26f * bend + 168f * up)
                p.nEb = 24f * bend + 7f * up; p.fEb = 24f * bend + 7f * up
                p.lift = 2.2f * up
                p.dx = 1.6f * strain
            }
            SAnim.CLIMB -> { // تسلّق جدار: الذراعان تتناوبان فوق الرأس والركبتان تقاومان، والرأس مرفوع للنظر أعلى
                val on = ease(t / 0.26f) * (1f - ease((t - 1.72f) / 0.34f))
                val ph = w(t, 1.05f)
                val l = max(0f, ph); val r = max(0f, -ph)
                p.lean = (14f + 3f * l) * on; p.head = (-16f - 4f * r) * on
                p.nSa = (148f + 30f * l) * on; p.nEb = (-14f - 8f * l) * on
                p.fSa = (148f + 30f * r) * on; p.fEb = (-14f - 8f * r) * on
                p.nHa = (8f + 26f * r) * on; p.nKb = (20f + 52f * r) * on
                p.fHa = (-2f + 22f * l) * on; p.fKb = (18f + 48f * l) * on
                p.lift = 2.4f * abs(ph) * on; p.dx = 0.9f * ph * on
            }
            SAnim.PEER -> { // استطلاع بعيد: ميل للأمام ويد كقناع على الجبهة ثم مسح بطيء للاتجاه
                val on = ease(t / 0.30f) * (1f - ease((t - 1.80f) / 0.36f))
                val scan = w(t, 0.30f)
                p.lean = (15f + 3f * scan) * on; p.head = (-9f + 7f * scan) * on
                p.nSa = (126f + 6f * scan) * on; p.nEb = (-94f - 4f * scan) * on
                p.fSa = (22f + 6f * scan) * on; p.fEb = 26f * on
                p.nHa = 9f * on; p.fHa = -7f * on
                p.nKb = (7f + 4f * max(0f, scan)) * on; p.fKb = 7f * on
                p.dx = 1.1f * scan * on
            }
            SAnim.SQUAT -> { // قرفصاء: نزول عميق بالركبتين والذراعان للأمام للتوازن ثم نهوض ونفض
                val down = ease(t / 0.42f) * (1f - ease((t - 1.02f) / 0.40f))
                p.lean = 24f * down; p.head = -13f * down
                p.nHa = 52f * down; p.nKb = 78f * down
                p.fHa = 48f * down; p.fKb = 76f * down
                p.nSa = 94f * down; p.fSa = 90f * down
                p.nEb = 8f * down; p.fEb = 10f * down
                p.dx = -1.1f * down
            }
            SAnim.TWIRL -> { // دُوار على ساق واحدة: ارتفاع على الأصابع وساق مرفوعة تدور، والذراعان يفتحان ويغلقان
                val on = ease(t / 0.26f) * (1f - ease((t - 1.32f) / 0.34f))
                val sp = w(t, 0.95f)                       // دورة كاملة تقريباً كل ثانية
                val cs = w(t, 0.95f, 0.25f)
                p.lift = (1.6f + 0.9f * abs(sp)) * on
                p.lean = (3f * sp) * on; p.head = (-3f + 2f * cs) * on
                p.nSa = (80f + 22f * cs) * on; p.fSa = (80f - 22f * cs) * on
                p.nEb = (-6f + 10f * sp) * on; p.fEb = (-6f - 10f * sp) * on
                p.nHa = 4f * on; p.nKb = 4f * on
                p.fHa = (26f + 10f * sp) * on; p.fKb = 38f * on   // الساق المرفوعة تدور مع الجسد
                p.dx = 1.8f * cs * on
            }
            SAnim.SNEEZE -> { // عطسة: شهيق وميل خلفي ثم انحناءة حادة ثم مسح الأنف
                val inhale = ease(t / 0.30f) * (1f - ease((t - 0.60f) / 0.10f))
                val burst = ease((t - 0.56f) / 0.10f) * (1f - ease((t - 0.92f) / 0.26f))
                val wipe = ease((t - 1.00f) / 0.28f) * (1f - ease((t - 1.52f) / 0.28f))
                p.lean = -15f * inhale + 42f * burst + 4f * wipe
                p.head = -19f * inhale + 32f * burst + 6f * wipe
                p.nSa = 34f * inhale + 70f * burst + 94f * wipe
                p.nEb = 10f * inhale + 38f * burst - 72f * wipe
                p.fSa = 28f * inhale + 66f * burst - 6f * wipe
                p.fEb = 12f * inhale + 36f * burst
                p.nHa = -4f * burst + 5f * wipe; p.nKb = 6f + 20f * burst + 9f * wipe
                p.fHa = 2f * burst; p.fKb = 6f + 18f * burst
                p.dx = -2.2f * inhale + 1.8f * burst
            }
            SAnim.BACKPEDAL -> { // تراجع حذر: خطوات للخلف والجسم مائل للأمام والذراعان مرفوعتان دفاعاً
                val ph = w(t, 1.15f)
                p.lean = 12f - 4f * ph; p.head = -8f
                p.nHa = -32f * ph; p.fHa = 32f * ph
                p.nKb = 26f + 38f * max(0f, ph); p.fKb = 26f + 38f * max(0f, -ph)
                p.nSa = 94f + 8f * ph; p.fSa = 98f - 8f * ph
                p.nEb = 18f; p.fEb = 16f
                p.lift = abs(ph) * 2f; p.dx = -3f * ph
            }
            SAnim.LEAP -> { // قفزة طويلة: تحفّز بقرفصاء، اندفاع وضمّ الساقين، هبوط على قدمين ثم نهوض
                val pre = ease(t / 0.26f) * (1f - ease((t - 0.26f) / 0.14f))
                val fly = ease((t - 0.34f) / 0.16f) * (1f - ease((t - 1.02f) / 0.14f))
                val land = ease((t - 1.04f) / 0.12f) * (1f - ease((t - 1.36f) / 0.26f))
                val up = ease((t - 1.34f) / 0.28f) * (1f - ease((t - 1.94f) / 0.26f))
                val arc = sin(3.1416f * ((t - 0.34f) / 0.72f).coerceIn(0f, 1f))
                p.lift = 26f * arc
                p.dx = 9f * ease((t - 0.34f) / 0.84f)
                p.lean = 30f * pre + 12f * fly + 28f * land - 6f * up
                p.head = -10f * pre - 6f * fly - 12f * land + 5f * up
                p.nSa = 34f * pre + 74f * fly + 44f * land + 150f * up
                p.fSa = 30f * pre + 70f * fly + 40f * land + 146f * up
                p.nEb = 46f * pre + 10f * fly + 24f * land + 10f * up
                p.fEb = 44f * pre + 12f * fly + 26f * land + 12f * up
                p.nHa = -10f * pre + 36f * fly + 4f * land
                p.fHa = -6f * pre + 32f * fly + 2f * land
                p.nKb = 78f * pre + 70f * fly + 76f * land + 6f * up
                p.fKb = 76f * pre + 66f * fly + 74f * land + 6f * up
            }
            SAnim.HOPSCOTCH -> { // حجلة: قفزات متتابعة على قدم والركبة الأخرى مرفوعة والذراعان تتأرجحان
                val on = ease(t / 0.20f) * (1f - ease((t - 1.90f) / 0.34f))
                val h = w(t, 1.55f)
                val up = max(0f, h); val dn = max(0f, -h)
                val swing = w(t, 1.55f, 0.25f)
                p.lift = 13f * up * on
                p.dx = 4.2f * ease(t / 2.2f) * on
                p.lean = (7f + 4f * up) * on
                p.head = (-4f + 3f * dn) * on
                p.nHa = (-6f + 26f * up) * on
                p.nKb = (18f + 58f * up) * on
                p.fHa = (-2f - 30f * up) * on
                p.fKb = (58f + 12f * up) * on
                p.nSa = (26f + 40f * swing) * on; p.fSa = (26f - 40f * swing) * on
                p.nEb = 18f * on; p.fEb = 22f * on
            }
            SAnim.TWIST -> { // التواء: الجذع يلفّ ذهاباً وإياباً والذراعان تكتسحان أمام الجسم معاً والرأس يقود
                val on = ease(t / 0.22f) * (1f - ease((t - 1.86f) / 0.36f))
                val s = w(t, 0.62f); val s2 = w(t, 0.62f, 0.25f)
                p.lean = (4f + 12f * s2) * on
                p.rot = 11f * s * on
                p.head = (-2f + 30f * s) * on
                p.nSa = (40f + 70f * s) * on; p.fSa = (40f + 60f * s) * on
                p.nEb = (-18f - 12f * s) * on; p.fEb = (-14f - 12f * s) * on
                p.nHa = (16f * s2) * on; p.fHa = (-16f * s2) * on
                p.nKb = (8f + 14f * abs(s)) * on; p.fKb = (8f + 14f * abs(s)) * on
                p.dx = -9f * s * on
            }
            SAnim.STUMBLE -> { // تعثّر: خطوة ثم عثرة بميل حاد وذراعان تدوران، خطوة تعويض ثم استقامة
                val walkP = w(t, 2.0f)
                val trip = ease((t - 0.42f) / 0.16f) * (1f - ease((t - 0.98f) / 0.26f))
                val catch = ease((t - 1.00f) / 0.16f) * (1f - ease((t - 1.46f) / 0.30f))
                val calm = ease((t - 1.60f) / 0.34f) * (1f - ease((t - 2.10f) / 0.26f))
                val wind = w(t, 1.35f)
                p.lean = 6f * walkP + 40f * trip + 22f * catch - 4f * calm
                p.head = -6f + 6f * walkP - 16f * trip - 6f * catch + 4f * calm
                p.nSa = 20f + 14f * walkP + (110f + 34f * wind) * trip + 70f * catch + 30f * calm
                p.fSa = 20f - 14f * walkP + (60f - 34f * wind) * trip + 40f * catch + 26f * calm
                p.nEb = 10f + 30f * trip + 10f * catch
                p.fEb = 10f + 34f * trip + 12f * catch
                p.nHa = 24f * walkP + 10f * trip
                p.fHa = -24f * walkP - 26f * catch
                p.nKb = 8f + 20f * max(0f, walkP) + 34f * trip + 18f * catch
                p.fKb = 8f + 20f * max(0f, -walkP) + 30f * trip + 16f * catch
                p.dx = 2.4f * trip + 1.4f * catch
            }
            SAnim.SHOO -> { // طرد: ميل خلفي والذراعان تكنسان الهواء مرتين والرأس يرفض وخطوة للخلف
                val on = ease(t / 0.22f) * (1f - ease((t - 1.80f) / 0.36f))
                val s = w(t, 0.85f)
                p.lean = (-10f - 3f * abs(s)) * on
                p.head = (6f - 8f * s) * on
                p.nSa = (56f + 32f * s) * on; p.fSa = (52f - 26f * abs(s)) * on
                p.nEb = (24f + 12f * s) * on; p.fEb = (20f - 10f * s) * on
                p.nHa = 6f * on; p.fHa = -8f * on
                p.nKb = (8f + 5f * abs(s)) * on; p.fKb = 8f * on
                p.dx = -2.6f * (0.5f - 0.5f * s) * on
            }
            SAnim.LIMBO -> { // تحت العارضة: نزول وظهر مقوّس للخلف وركبتان مثنيتان وخطوة بطيئة ثم استقامة
                val on = ease(t / 0.42f) * (1f - ease((t - 1.74f) / 0.42f))
                val walkP = w(t, 1.35f)
                p.lean = (-52f - 4f * walkP) * on
                p.head = (30f + 3f * walkP) * on
                p.nSa = (-40f + 5f * walkP) * on
                p.fSa = (-38f - 5f * walkP) * on
                p.nEb = 16f * on; p.fEb = 18f * on
                p.nHa = (52f + 10f * walkP) * on
                p.fHa = (46f - 10f * walkP) * on
                p.nKb = (54f + 8f * max(0f, walkP)) * on
                p.fKb = (50f + 8f * max(0f, -walkP)) * on
                p.dx = 7f * ease(t / 2.3f) * on
            }
            SAnim.SWIM -> { // سباحة زحف: الجسم أفقي والذراعان تدوران بالتناوب والقدمان ترفرفان بسرعة
                val s = w(t, 0.62f); val fl = w(t, 1.9f)
                p.lean = 76f
                p.head = -28f
                p.nSa = 84f + 104f * s; p.fSa = 84f - 104f * s
                p.nEb = 16f + 12f * s; p.fEb = 16f - 12f * s
                p.nHa = -74f + 11f * fl; p.fHa = -74f - 11f * fl
                p.nKb = 16f + 9f * max(0f, fl); p.fKb = 16f + 9f * max(0f, -fl)
                p.lift = 1.4f + 1.2f * w(t, 0.9f)
            }
            SAnim.WADE -> { // خوض الماء: ركبتان ترتفعان عالياً والجسم يتكئ للأمام والذراعان للتوازن
                val ph = w(t, 0.85f)
                val up = max(0f, ph); val dn = max(0f, -ph)
                p.lean = 22f + 5f * ph
                p.head = -16f - 3f * ph
                p.nHa = 30f + 46f * up; p.fHa = 30f + 46f * dn
                p.nKb = 24f + 54f * up; p.fKb = 24f + 54f * dn
                p.nSa = 58f + 56f * ph; p.fSa = 58f - 56f * ph
                p.nEb = 26f - 14f * ph; p.fEb = 26f + 14f * ph
                p.lift = 4.2f * abs(ph)
                p.dx = 2.4f * ph
            }
            SAnim.HULA -> { // رقص الخصر: الوركان تدوران دائرة واسعة والجسم يتمايل والذراعان كطوق أمام البطن
                val s = w(t, 0.55f); val c = w(t, 0.55f, 0.25f)
                p.lean = 17f * s
                p.head = -11f * s
                p.nSa = 74f + 30f * c; p.fSa = 74f + 24f * c
                p.nEb = -32f - 18f * c; p.fEb = -26f - 18f * c
                p.nHa = 15f * c; p.fHa = -15f * c
                p.nKb = 11f + 15f * max(0f, c); p.fKb = 11f + 15f * max(0f, -c)
                p.dx = 13f * c
                p.lift = 1.2f * abs(s)
            }
            SAnim.LIMP -> { // مشية عرجاء: ساق واحدة لا تنثني، والجسم يهبط ويميل بقوة على كل خطوة مصابة
                val ph = w(t, 0.95f)
                val bad = max(0f, -ph)
                p.lean = 9f + 9f * bad
                p.head = -5f + 7f * bad
                p.nHa = 30f * ph; p.fHa = -26f * ph
                p.nKb = 10f + 30f * max(0f, ph)
                p.fKb = 4f
                p.nSa = 18f - 12f * ph; p.fSa = 22f + 12f * ph
                p.nEb = 16f + 8f * bad; p.fEb = 16f + 8f * bad
                p.lift = 1.8f * max(0f, ph)
                p.dx = 1.6f * ph
            }
            SAnim.WINDMILL -> { // طاحونة هواء: ذراعان دائرة كاملة في اتجاهين متعاكسين والجسم يميل مع الريح
                val s = w(t, 0.8f)
                p.lean = 12f + 7f * s
                p.head = -9f - 4f * s
                p.nSa = 90f + 150f * s; p.fSa = 90f - 150f * s
                p.nEb = 8f; p.fEb = 8f
                p.nHa = 15f + 9f * s; p.fHa = -15f + 9f * s
                p.nKb = 9f + 4f * abs(s); p.fKb = 9f + 4f * abs(s)
                p.lift = 0.8f * abs(s)
            }
            SAnim.SKATE -> { // تزلج: ميل عميق للأمام، قدم تدفع للخلف والأخرى تنزلق والذراعان تكتسحان الجانبين
                val s = w(t, 0.72f); val push = w(t, 1.44f)
                val pN = max(0f, push); val pF = max(0f, -push)
                p.lean = 25f + 3f * s
                p.head = -17f
                p.nHa = -8f + 34f * pN; p.fHa = -6f + 38f * pF
                p.nKb = 16f + 32f * pN; p.fKb = 16f + 34f * pF
                p.nSa = 42f + 48f * s; p.fSa = 42f - 48f * s
                p.nEb = 28f - 14f * s; p.fEb = 28f + 14f * s
                p.dx = 5.0f * s
                p.lift = 1.2f * abs(push)
            }
            SAnim.CHOP -> { // حَطْب: الدارعان ترتفعان معاً فوق الرأس، ثم ضربة هابطة بثقل الجسم، ثم استقامة
                val raise = ease(t / 0.24f) * (1f - ease((t - 0.56f) / 0.16f))
                val hit = ease((t - 0.56f) / 0.12f) * (1f - ease((t - 1.10f) / 0.30f))
                val end = ease((t - 1.12f) / 0.34f) * (1f - ease((t - 1.90f) / 0.28f))
                p.lean = -10f * raise + 44f * hit + 12f * end
                p.head = -12f * raise + 20f * hit
                p.nSa = 172f * raise + 12f * hit + 24f * end
                p.fSa = 168f * raise + 10f * hit + 24f * end
                p.nEb = 12f * raise + 26f * hit + 18f * end
                p.fEb = 8f * raise + 26f * hit + 18f * end
                p.nKb = 6f + 26f * hit
                p.fKb = 6f + 24f * hit
                p.nHa = -8f * raise
                p.fHa = 6f * hit
                p.lift = 1.8f * raise
                p.dx = 2.4f * hit
            }
            SAnim.SWEEP -> { // كنس: انحناءة أمامية طويلة والذراعان تكتسحان الأرض يمنة ويسرة بخطوة صغيرة
                val on = ease(t / 0.30f) * (1f - ease((t - 1.92f) / 0.34f))
                val s = w(t, 0.62f)
                p.lean = (40f + 4f * s) * on
                p.head = 20f * on
                p.nSa = (54f + 26f * s) * on; p.fSa = (52f + 24f * s) * on
                p.nEb = (14f + 4f * s) * on; p.fEb = (16f + 4f * s) * on
                p.nHa = 6f * s * on; p.fHa = -6f * s * on
                p.nKb = (16f + 6f * abs(s)) * on; p.fKb = (16f + 6f * abs(s)) * on
                p.dx = 2.6f * s * on
            }
            SAnim.PITCH -> { // رمي كرة: تحفّز بلفّ الجذع ورفع القدم، ثم إطلاق فوق الكتف ومتابعة، ثم وقفة
                val wind = ease(t / 0.40f) * (1f - ease((t - 0.60f) / 0.14f))
                val thr = ease((t - 0.60f) / 0.14f) * (1f - ease((t - 1.30f) / 0.36f))
                val set = ease((t - 1.28f) / 0.30f) * (1f - ease((t - 1.96f) / 0.26f))
                p.lean = -12f * wind + 22f * thr + 6f * set
                p.rot = -12f * wind + 10f * thr
                p.head = 6f * wind - 14f * thr
                p.nSa = -35f * wind + 170f * thr + 54f * set
                p.nEb = 104f * wind + 22f * set
                p.fSa = 70f * wind + 34f * thr + 28f * set
                p.fEb = 16f * wind + 12f * thr
                p.nHa = 36f * wind - 16f * thr
                p.nKb = 48f * wind + 8f * thr
                p.fHa = -8f * wind
                p.fKb = 12f + 10f * wind
                p.lift = 2.4f * wind
                p.dx = 4.5f * thr
            }
            SAnim.PACE -> { // تسكّع قلق: اليدان خلف الظهر، الرأس منخفض، وخطوات قصيرة تذهب وتعود
                val on = ease(t / 0.34f) * (1f - ease((t - 2.06f) / 0.40f))
                val ph = w(t, 0.55f)
                p.nHa = 12f * ph * on; p.fHa = -12f * ph * on
                p.nKb = 16f * max(0f, sin((t * 0.55f + 0.25f) * TAU)) * on
                p.fKb = 16f * max(0f, sin((t * 0.55f + 0.75f) * TAU)) * on
                p.nSa = -58f * on; p.fSa = -60f * on
                p.nEb = 70f * on; p.fEb = 72f * on
                p.lean = 10f * on; p.head = 16f * on
                p.dx = 6f * w(t, 0.17f) * on
            }
            SAnim.FLINCH -> { // تفزّع: اندفاع الظهر وذراعان تحجبان الوجه وخطوة تراجع ثم رجفة تهدأ
                val jolt = ease((t - 0.10f) / 0.07f) * (1f - ease((t - 1.16f) / 0.34f))
                val tr = w(t, 7.5f) * 0.5f * max(0f, 1f - t / 1.2f)
                p.lean = -20f * jolt
                p.rot = -9f * jolt
                p.head = 12f * jolt
                p.nSa = 92f * jolt; p.fSa = 86f * jolt
                p.nEb = 102f * jolt; p.fEb = 98f * jolt
                p.nHa = (4f + 3f * tr) * jolt; p.fHa = (-18f + 3f * tr) * jolt
                p.nKb = 20f * jolt; p.fKb = 24f * jolt
                p.dx = -5f * ease(t / 0.34f) * jolt
            }
            SAnim.SITUP -> { // تمرين بطن: يستلقي، ثم يجلس مرتين ببطء وبطيء العودة عند النهاية
                val down = ease(t / 0.28f) * (1f - ease((t - 2.02f) / 0.30f))
                val c = max(0f, w(t, 0.8f)); val cr = c * c
                p.rot = (-90f + 52f * cr) * down
                p.head = (10f + 8f * cr) * down
                p.lean = 8f * down
                p.nSa = (56f + 26f * cr) * down; p.fSa = (58f + 24f * cr) * down
                p.nEb = (70f - 20f * cr) * down; p.fEb = (72f - 20f * cr) * down
                p.nHa = (54f - 14f * cr) * down; p.fHa = (56f - 16f * cr) * down
                p.nKb = (78f - 6f * cr) * down; p.fKb = (76f - 4f * cr) * down
            }
            SAnim.ROW -> { // تجديف: جالس متكئ للخلف، الذراعان تمتدان أماماً ثم تشدّان إلى الصدر مع تأرجح الجذع
                val on = ease(t / 0.24f) * (1f - ease((t - 1.86f) / 0.34f))
                val s = w(t, 0.85f)              // -1 = الالتقاط أماماً، +1 = نهاية الشدّ
                val catch = (1f - s) * 0.5f
                val pull = 1f - catch
                p.rot = (-8f - 24f * pull) * on  // جالس: يتكئ للخلف مع الشدّ فقط
                p.lean = (16f * catch - 3f * pull) * on
                p.head = (2f - 6f * pull) * on
                p.nSa = (34f + 44f * catch) * on; p.fSa = (30f + 46f * catch) * on
                p.nEb = (18f + 90f * catch) * on; p.fEb = (20f + 88f * catch) * on
                p.nHa = 78f * on; p.fHa = 74f * on
                p.nKb = (76f + 4f * catch) * on; p.fKb = (72f + 4f * catch) * on
                p.dx = (-1.6f * pull) * on
            }
            SAnim.BOWL -> { // بولينج: اندفاع منخفض، ذراع للخلف ثم رمية منخفضة أماماً مع خطوة انزلاق
                val on = ease(t / 0.30f) * (1f - ease((t - 1.94f) / 0.30f))
                val back = ease((t - 0.30f) / 0.24f) * (1f - ease((t - 0.86f) / 0.18f))
                val rel = ease((t - 0.86f) / 0.16f) * (1f - ease((t - 1.46f) / 0.34f))
                p.lean = (22f + 6f * back + 12f * rel) * on
                p.head = (-6f + 4f * back + 8f * rel) * on
                p.nSa = (-26f * back + 74f * rel) * on
                p.nEb = (34f + 16f * back + 4f * rel) * on
                p.fSa = (-18f * back + 26f * rel) * on
                p.fEb = (40f + 12f * back) * on
                p.nHa = (-24f - 30f * rel) * on
                p.nKb = (12f + 26f * back + 8f * rel) * on
                p.fHa = (44f + 20f * (back + rel)) * on
                p.fKb = (52f + 14f * back) * on
                p.lift = 1.2f * back * on
                p.dx = (2f + 5.5f * rel) * on
            }
            SAnim.HAMMER -> { // مطرقة: رفع بكلتا اليدين، ثم ضربتان هابطتان إلى سطح منخفض، ثم انتصاب
                val up = (ease(t / 0.26f) * (1f - ease((t - 0.46f) / 0.12f)) +
                          ease((t - 0.96f) / 0.14f) * (1f - ease((t - 1.10f) / 0.10f))).coerceAtMost(1f)
                val hit = (ease((t - 0.46f) / 0.10f) * (1f - ease((t - 0.92f) / 0.28f)) +
                           ease((t - 1.10f) / 0.10f) * (1f - ease((t - 1.56f) / 0.26f))).coerceAtMost(1f)
                p.lean = (-16f * up + 50f * hit).coerceAtMost(54f)   // قوس للخلف ثم هبوط حادّ
                p.head = (-14f * up + 20f * hit).coerceAtMost(26f)
                p.nSa = 160f * up + 26f * hit                         // مرفوعة فوق الرأس على شكل V
                p.fSa = 146f * up + 22f * hit
                p.nEb = 26f * up + 6f * hit
                p.fEb = 36f * up + 4f * hit                           // اليدان معاً على المقبض
                p.nHa = -8f * up + 14f * hit
                p.fHa = 16f * hit
                p.nKb = 12f + 44f * hit
                p.fKb = 10f + 40f * hit
                p.lift = 2.0f * up
                p.dx = 2.0f * hit
            }
            SAnim.PANT -> { // لهاث: انحناء بالكفّين على الركبتين، صدر يعلو ويهبط، ورجفة إجهاد تتلاشى
                val on = ease(t / 0.30f) * (1f - ease((t - 2.00f) / 0.34f))
                val b = w(t, 1.6f)
                val tr = w(t, 6.0f) * 0.35f * max(0f, 1f - t / 1.1f)
                p.lean = (52f + 4f * b) * on
                p.head = (26f - 5f * b) * on
                p.nSa = (54f + 2f * b) * on; p.fSa = (52f + 2f * b) * on
                p.nEb = (70f + 9f * b) * on; p.fEb = (72f + 9f * b) * on
                p.nHa = (16f + 2f * tr) * on; p.fHa = (-10f + 2f * tr) * on
                p.nKb = (36f - 2f * b) * on; p.fKb = (32f - 2f * b) * on
                p.lift = 0.8f * max(0f, b) * on
            }
            SAnim.HOOK -> { // صيد: يتراجع بالصنارة ثم يرميها بعيداً، ويشدّ الخيط بهزّتين وينحني للفحص
                val on = ease(t / 0.22f) * (1f - ease((t - 1.92f) / 0.30f))
                val back = ease((t - 0.14f) / 0.20f) * (1f - ease((t - 0.40f) / 0.14f))
                val cast = ease((t - 0.40f) / 0.14f) * (1f - ease((t - 0.72f) / 0.22f))
                val reel = ease((t - 0.94f) / 0.18f)
                val jerk = max(0f, sin(t * 8.5f)) * reel
                // اليدان على القصبة أمام الصدر دائماً: الرمي يرفعها، والشدّ يسحبها إلى الجسد
                p.nSa = (98f - 40f * back + 26f * cast - 30f * jerk) * on
                p.nEb = (22f + 10f * back + 44f * jerk) * on
                p.fSa = (94f - 26f * back + 22f * cast - 34f * jerk) * on
                p.fEb = (44f + 10f * back + 38f * jerk) * on
                p.lean = (-8f * back + 14f * cast + 10f * jerk) * on
                p.head = (4f * back - 8f * cast + 6f * reel) * on
                p.nHa = (-12f) * on; p.fHa = 20f * on
                p.nKb = (8f + 12f * cast) * on; p.fKb = 6f * on
                p.dx = (-2f * back + 1.6f * cast) * on
            }
            SAnim.CARRY -> { // حمل ثقيل أمام الصدر: الذراعان مطوّقتان، ميل خلفي للموازنة، وخطوات قصيرة مرتجفة
                val on = ease(t / 0.28f) * (1f - ease((t - 2.02f) / 0.32f))
                val ph = w(t, 0.95f)
                val st = w(t, 0.95f, 0.25f)
                p.lean = (-11f + 2f * abs(ph)) * on
                p.head = 8f * on
                p.nSa = 16f * on; p.fSa = 14f * on
                p.nEb = 88f * on; p.fEb = 86f * on
                p.nHa = 14f * ph * on; p.fHa = -14f * ph * on
                p.nKb = (12f + 22f * max(0f, sin((t * 0.95f + 0.25f) * TAU))) * on
                p.fKb = (12f + 22f * max(0f, sin((t * 0.95f + 0.75f) * TAU))) * on
                p.lift = 1.0f * max(0f, st) * on
                p.dx = 3.4f * ease(t / 2.3f) * on
            }
            SAnim.GOLF -> { // غولف: ينحني على الكرة، يرفع العصا خلف رأسه، ثم أرجحة هابطة ووقفة متابعة
                val on = ease(t / 0.24f) * (1f - ease((t - 2.08f) / 0.32f))
                val addr = ease((t - 0.06f) / 0.22f)
                val back = ease((t - 0.40f) / 0.46f) * (1f - ease((t - 0.94f) / 0.14f))
                val swing = ease((t - 0.94f) / 0.18f) * (1f - ease((t - 1.42f) / 0.32f))
                val hold = ease((t - 1.42f) / 0.30f)
                p.rot = (-18f * back + 14f * swing) * on
                p.lean = (22f * addr + 6f * back + 4f * swing + 10f * hold) * on
                p.head = (6f * addr - 10f * back - 8f * swing) * on
                // اليدان معاً على المقبض: خلف الرأس ثم تهبطان وتطاردان الكرة حتى فوق الكتف
                p.nSa = (36f * addr - 150f * back + 96f * swing + 128f * hold) * on
                p.fSa = (32f * addr - 144f * back + 90f * swing + 122f * hold) * on
                p.nEb = (20f + 18f * back + 8f * swing + 54f * hold) * on
                p.fEb = (18f + 16f * back + 6f * swing + 50f * hold) * on
                p.nHa = (10f * addr - 8f * back - 18f * swing) * on
                p.fHa = (-12f * addr + 10f * back + 20f * swing) * on
                p.nKb = (16f * addr + 8f * back + 8f * swing) * on
                p.fKb = (14f * addr + 6f * back) * on
                p.dx = 2.6f * swing * on
            }
            SAnim.SERVE -> { // إرسال تنس: رمية الكرة بيد، قوس للخلف، ثم ضربة علوية هابطة فوق الرأس
                val on = ease(t / 0.24f) * (1f - ease((t - 2.16f) / 0.32f))
                val toss = ease((t - 0.14f) / 0.30f) * (1f - ease((t - 0.86f) / 0.24f))
                val arch = ease((t - 0.34f) / 0.30f) * (1f - ease((t - 1.06f) / 0.28f))
                val snap = ease((t - 1.02f) / 0.12f) * (1f - ease((t - 1.60f) / 0.34f))
                val rest = ease((t - 1.62f) / 0.34f)
                p.lean = (-14f * arch + 24f * snap + 4f * rest) * on
                p.head = (-12f * arch + 14f * snap) * on
                p.rot = (-10f * arch + 8f * snap) * on
                p.nSa = (10f + 158f * arch - 78f * snap + 22f * rest) * on
                p.nEb = (26f + 14f * arch - 18f * snap) * on
                p.fSa = (8f + 96f * toss + 78f * arch - 120f * snap) * on
                p.fEb = (30f + 6f * toss - 22f * snap) * on
                p.nHa = (-6f * arch - 14f * snap) * on
                p.fHa = (20f * arch + 4f * snap) * on
                p.nKb = (10f + 16f * arch + 10f * snap) * on
                p.fKb = (12f + 20f * arch) * on
                p.lift = 2.6f * arch * on
                p.dx = 3.6f * snap * on
            }
            SAnim.DIVE -> { // غطسة: قرفصاء تستعد، ثم جسم أفقي وذراعان أماماً، ثم هبوط بثني
                val on = ease(t / 0.28f) * (1f - ease((t - 1.90f) / 0.34f))
                val crouch = ease((t - 0.08f) / 0.26f) * (1f - ease((t - 0.44f) / 0.14f))
                val fly = ease((t - 0.44f) / 0.20f) * (1f - ease((t - 1.08f) / 0.26f))
                val land = ease((t - 1.08f) / 0.20f) * (1f - ease((t - 1.62f) / 0.30f))
                p.lean = (34f * crouch + 80f * fly + 22f * land) * on
                p.head = (-18f * crouch - 30f * fly + 20f * land) * on
                p.nSa = (60f * crouch + 118f * fly + 26f * land) * on
                p.fSa = (58f * crouch + 112f * fly + 24f * land) * on
                p.nEb = (104f * crouch + 2f * fly + 44f * land) * on
                p.fEb = (100f * crouch + 2f * fly + 42f * land) * on
                p.nHa = (64f * crouch - 60f * fly + 18f * land) * on
                p.fHa = (60f * crouch - 56f * fly + 16f * land) * on
                p.nKb = (78f * crouch + 6f * fly + 40f * land) * on
                p.fKb = (74f * crouch + 6f * fly + 38f * land) * on
                p.lift = 3.4f * fly * on
                p.dx = 6.0f * ease((t - 0.44f) / 0.72f) * on
            }
            SAnim.SHOVEL -> { // مجرفة: ينحني ويدفع الحديدة في الأرض، يرفع حمولة، ثم يرميها جانباً
                val on = ease(t / 0.26f) * (1f - ease((t - 2.04f) / 0.32f))
                val dig = ease((t - 0.10f) / 0.30f) * (1f - ease((t - 0.74f) / 0.18f))
                val scoop = ease((t - 0.74f) / 0.18f) * (1f - ease((t - 1.30f) / 0.22f))
                val toss = ease((t - 1.30f) / 0.22f) * (1f - ease((t - 1.76f) / 0.26f))
                p.lean = (44f * dig + 30f * scoop + 12f * toss) * on
                p.head = (-16f * dig + 4f * scoop + 6f * toss) * on
                p.nSa = (56f * dig + 28f * scoop - 44f * toss) * on
                p.nEb = (44f * dig + 34f * scoop + 8f * toss) * on
                p.fSa = (52f * dig + 24f * scoop - 58f * toss) * on
                p.fEb = (40f * dig + 30f * scoop) * on
                p.nHa = (8f * dig - 12f * toss) * on
                p.fHa = (-10f * dig - 22f * toss) * on
                p.nKb = (28f * dig + 18f * scoop) * on
                p.fKb = (16f * dig + 10f * scoop) * on
                p.dx = 2.2f * toss * on
            }
            SAnim.BALANCE -> { // توازن على عارضة: ذراعان ممدودتان، خطوات حذرة، وتمايل خفيف يصحّح نفسه
                val on = ease(t / 0.30f) * (1f - ease((t - 2.10f) / 0.34f))
                val ph = w(t, 0.45f)
                val sway = w(t, 0.28f)
                p.nSa = (88f + 4f * sway) * on; p.fSa = (88f - 4f * sway) * on
                p.nEb = (6f + 4f * sway) * on; p.fEb = (6f - 4f * sway) * on
                p.nHa = 11f * ph * on; p.fHa = -11f * ph * on
                p.nKb = (12f + 14f * max(0f, sin((t * 0.45f + 0.25f) * TAU))) * on
                p.fKb = (12f + 14f * max(0f, sin((t * 0.45f + 0.75f) * TAU))) * on
                p.lean = 3f * sway * on; p.rot = 4f * sway * on
                p.dx = 2.4f * ph * on
            }
            SAnim.YAWN -> { // تثاؤب: الذراعان ترتفعان وتتسعان والظهر يقوس والرأس يميل، ثم ارتخاء وهزّة انتباه
                val on = ease(t / 0.30f) * (1f - ease((t - 1.96f) / 0.36f))
                val up = ease((t - 0.10f) / 0.44f) * (1f - ease((t - 1.28f) / 0.40f))
                val arch = ease((t - 0.28f) / 0.38f) * (1f - ease((t - 1.24f) / 0.34f))
                val shake = max(0f, 1f - abs(t - 1.72f) / 0.28f)
                p.nSa = (150f * up + 6f) * on; p.fSa = (150f * up + 6f) * on
                p.nEb = (-14f * up) * on; p.fEb = (-14f * up) * on
                p.lean = -13f * arch * on
                p.head = (-18f * arch + 3f * shake * w(t, 9f)) * on
                p.nHa = (-4f * arch) * on; p.fHa = (4f * arch) * on
                p.nKb = (4f + 8f * up) * on; p.fKb = (4f + 8f * up) * on
                p.lift = 2.2f * up * on
                p.dx = 1.4f * arch * on
            }
            SAnim.SAW -> { // منشار: وقفة متباعدة، الذراعان تدفعان المنشار أماماً وتشدّانه إلى الصدر، والجذع يتأرجح معه
                val on = ease(t / 0.26f) * (1f - ease((t - 2.02f) / 0.34f))
                val s = w(t, 0.70f)                  // +1 دفع أماماً، -1 شدّ إلى الصدر
                val push = (s + 1f) * 0.5f
                p.lean = (10f + 16f * push) * on
                p.head = (2f + 6f * push) * on
                p.nSa = (46f + 46f * push) * on; p.fSa = (44f + 44f * push) * on
                p.nEb = (74f - 58f * push) * on; p.fEb = (72f - 56f * push) * on
                p.nHa = 24f * on; p.fHa = -14f * on
                p.nKb = (20f + 6f * push) * on; p.fKb = 12f * on
                p.dx = 2.0f * push * on
            }
            SAnim.CHURN -> { // خضّ اللبن: اليدان معاً على المدقة تنزلان من عند الوجه إلى الخصر، والركبتان تنثنيان مع النزلة
                val on = ease(t / 0.28f) * (1f - ease((t - 2.04f) / 0.34f))
                val ph = w(t, 0.55f)
                val down = (ph + 1f) * 0.5f          // 1 = المدقة في القاع
                p.lean = (8f + 10f * down) * on
                p.head = (4f + 6f * down) * on
                p.nSa = (78f - 34f * down) * on; p.fSa = (76f - 34f * down) * on
                p.nEb = (86f - 56f * down) * on; p.fEb = (84f - 54f * down) * on
                p.nKb = (8f + 16f * down) * on; p.fKb = (8f + 16f * down) * on
                p.nHa = 4f * down * on; p.fHa = -4f * down * on
                p.dx = 0.8f * down * on
            }
            SAnim.SNOWBALL -> { // كرة ثلج: ينحني يجمع الثلج ويكوّره عند صدره، ثم يرفعه خلف رأسه ويقذفه بكل جسده
                val on = ease(t / 0.24f) * (1f - ease((t - 2.14f) / 0.34f))
                val scoop = ease((t - 0.06f) / 0.34f) * (1f - ease((t - 0.62f) / 0.18f))
                val pack = ease((t - 0.62f) / 0.20f) * (1f - ease((t - 1.02f) / 0.16f))
                val wind = ease((t - 1.02f) / 0.22f) * (1f - ease((t - 1.42f) / 0.10f))
                val hurl = ease((t - 1.42f) / 0.14f) * (1f - ease((t - 1.90f) / 0.30f))
                p.lean = (46f * scoop + 20f * pack - 18f * wind + 30f * hurl) * on
                p.head = (-8f * scoop + 6f * pack - 12f * wind - 10f * hurl) * on
                p.nSa = (34f * scoop + 84f * pack + 150f * wind + 40f * hurl) * on
                p.fSa = (30f * scoop + 78f * pack + 132f * wind + 68f * hurl) * on
                p.nEb = (30f * scoop + 100f * pack + 96f * wind + 8f * hurl) * on
                p.fEb = (26f * scoop + 96f * pack + 84f * wind + 30f * hurl) * on
                p.nHa = 10f * scoop * on; p.fHa = -8f * scoop * on
                p.nKb = (30f * scoop + 8f * pack) * on; p.fKb = 16f * scoop * on
                p.dx = (2f * scoop - 5f * hurl) * on
            }
            SAnim.TIGHTROPE -> { // حبل مشدود: ذراعان ممدودتان للتوزان، خطوات حذرة قصيرة، والجسم يترنح ويصحّح نفسه
                val on = ease(t / 0.34f) * (1f - ease((t - 2.24f) / 0.36f))
                val ph = w(t, 0.34f)
                val sway = w(t, 0.17f)
                p.nSa = (86f + 5f * sway) * on; p.fSa = (86f - 5f * sway) * on
                p.nEb = (-8f + 3f * sway) * on; p.fEb = (-8f - 3f * sway) * on
                p.nHa = 7f * max(0f, ph) * on; p.fHa = -7f * max(0f, -ph) * on
                p.nKb = (4f + 24f * max(0f, ph)) * on; p.fKb = (4f + 24f * max(0f, -ph)) * on
                p.lean = (2f + 3f * sway) * on; p.rot = 5f * sway * on
                p.head = -4f * on
                p.dx = 1.8f * ph * on
            }
            SAnim.FAN -> { // مروحة: يد تلوّح قرب الوجه بحركة سريعة، الرأس يسند للخلف، واليد الأخرى على الخصر
                val on = ease(t / 0.30f) * (1f - ease((t - 2.06f) / 0.34f))
                val ph = w(t, 1.60f)
                val lift = ease((t - 0.08f) / 0.36f) * (1f - ease((t - 1.86f) / 0.36f))
                p.nSa = (16f + 82f * lift + 6f * ph * lift) * on
                p.nEb = (14f + 58f * lift - 16f * ph * lift) * on
                p.fSa = (18f + 6f * lift) * on; p.fEb = (70f * lift) * on
                p.head = -10f * lift * on
                p.lean = (-4f * lift) * on
                p.nKb = (4f + 4f * lift) * on; p.fKb = (4f + 4f * lift) * on
            }
            SAnim.DRIBBLE -> { // تنطيط كرة: انحناء خفيف ويد تدفع الكرة إلى الأرض بإيقاع سريع، والجسم يهبط مع كل دفعة
                val on = ease(t / 0.24f) * (1f - ease((t - 2.0f) / 0.32f))
                val ph = w(t, 1.30f)
                val push = (ph + 1f) * 0.5f
                p.lean = (14f + 8f * push) * on
                p.head = 8f * on
                p.nSa = (52f - 24f * push) * on; p.nEb = (28f - 16f * push) * on
                p.fSa = 30f * on; p.fEb = 46f * on
                p.nHa = 8f * on; p.fHa = -8f * on
                p.nKb = (14f + 14f * push) * on; p.fKb = (12f + 14f * push) * on
                p.dx = 0.8f * push * on
            }
            SAnim.JUGGLE -> { // تنطيط بالركبة: ركبة ترتفع وتضرب الكرة، اليدان مفتوحتان للتوازن، والرأس يتابع الكرة
                val on = ease(t / 0.26f) * (1f - ease((t - 2.0f) / 0.34f))
                val ph = w(t, 0.95f)
                val up = max(0f, ph); val dn = max(0f, -ph)
                p.lean = (3f + 5f * max(up, dn)) * on
                p.head = 18f * on
                p.nHa = (6f + 68f * up) * on; p.nKb = (24f + 50f * up) * on
                p.fHa = (6f + 68f * dn) * on; p.fKb = (24f + 50f * dn) * on
                p.nSa = (24f + 10f * up) * on; p.fSa = (24f + 10f * dn) * on
                p.nEb = 34f * on; p.fEb = 34f * on
                p.lift = 3.0f * max(up, dn) * on
                p.dx = 0.6f * ph * on
            }
            SAnim.GALLOP -> { // عدْو الجواد: قفزات متتابعة، الذراعان تتحركان معاً، قدم تندفع أماماً والأخرى تدفع خلفاً
                val on = ease(t / 0.24f) * (1f - ease((t - 2.04f) / 0.34f))
                val ph = w(t, 1.25f)
                val bob = sin(t * 1.25f * TAU)
                p.lean = (20f + 4f * ph) * on
                p.head = -8f * on
                p.nHa = (48f * ph + 4f) * on; p.fHa = (-40f * ph + 4f) * on
                p.nKb = (14f + 56f * max(0f, ph)) * on; p.fKb = (14f + 56f * max(0f, -ph)) * on
                p.nSa = (16f - 40f * ph) * on; p.fSa = (16f - 40f * ph) * on
                p.nEb = 68f * on; p.fEb = 68f * on
                p.lift = 7f * max(0f, bob) * on
            }
            SAnim.DRAG -> { // شدّ ثقيل إلى الخلف: الجسم مائل للخلف والذراعان مشدودتان خلفاً، وخطوات تراجع تُدفع بالأرض
                val on = ease(t / 0.30f) * (1f - ease((t - 2.06f) / 0.34f))
                val ph = w(t, 1.05f)
                p.lean = (-20f - 3f * ph) * on
                p.head = 10f * on
                p.nSa = (-58f + 6f * ph) * on; p.fSa = (-54f + 6f * ph) * on
                p.nEb = 8f * on; p.fEb = 8f * on
                p.nHa = (-14f + 16f * ph) * on; p.fHa = (-14f - 16f * ph) * on
                p.nKb = (10f + 26f * max(0f, -ph)) * on; p.fKb = (10f + 26f * max(0f, ph)) * on
                p.dx = -1.2f * (1f + ph) * on
            }
            SAnim.TUCK -> { // قفزة مضمومة: انحناء وتحفّز، اندفاع والركبتان إلى الصدر والذراعان تعانقان، ثم هبوط
                val on = ease(t / 0.22f) * (1f - ease((t - 2.06f) / 0.34f))
                val crouch = ease((t - 0.06f) / 0.24f) * (1f - ease((t - 0.44f) / 0.12f))
                val air = ease((t - 0.44f) / 0.14f) * (1f - ease((t - 1.06f) / 0.16f))
                val land = ease((t - 1.06f) / 0.10f) * (1f - ease((t - 1.42f) / 0.28f))
                val arc = sin(3.1416f * ((t - 0.44f) / 0.62f).coerceIn(0f, 1f))
                p.lift = (2f * crouch + 30f * arc) * on
                p.lean = (30f * crouch + 26f * air + 22f * land) * on
                p.head = (8f * crouch + 14f * air + 6f * land) * on
                p.nHa = (8f + 30f * crouch + 86f * air + 14f * land) * on
                p.fHa = (-8f + 30f * crouch + 84f * air + 14f * land) * on
                p.nKb = (6f + 44f * crouch + 62f * air + 38f * land) * on
                p.fKb = (6f + 42f * crouch + 60f * air + 38f * land) * on
                p.nSa = (10f + 26f * crouch + 74f * air + 30f * land) * on
                p.fSa = (8f + 24f * crouch + 70f * air + 28f * land) * on
                p.nEb = (16f + 34f * crouch + 96f * air + 30f * land) * on
                p.fEb = (14f + 32f * crouch + 92f * air + 30f * land) * on
                p.dx = 6f * ease((t - 0.44f) / 0.62f) * on
            }
            SAnim.PAINT -> { // دهان: الذراع تمتد إلى أعلى الجدار وتنزل بضربة فرشاة طويلة، والجسم يصعد على أطراف الأصابع
                val on = ease(t / 0.26f) * (1f - ease((t - 2.04f) / 0.32f))
                val ph = w(t, 0.66f)
                val up = (ph + 1f) * 0.5f
                p.lean = (6f - 3f * up) * on
                p.head = (-4f + 14f * up) * on
                p.nSa = (54f + 76f * up) * on; p.nEb = (52f - 30f * up) * on
                p.fSa = 18f * on; p.fEb = 70f * on
                p.nHa = 6f * on; p.fHa = -6f * on
                p.nKb = (6f + 6f * up) * on; p.fKb = (10f - 4f * up) * on
                p.lift = 2.2f * up * on
                p.dx = 1.0f * (1f - up) * on
            }
            SAnim.BRAKE -> { // فرملة: ميل للخلف والذراعان تندفعان أماماً، ساق تمتد للأمام والأخرى تنثني خلفاً حتى الوقوف
                val on = ease(t / 0.18f) * (1f - ease((t - 1.86f) / 0.34f))
                val skid = ease((t - 0.06f) / 0.16f) * (1f - ease((t - 1.10f) / 0.30f))
                val settle = ease((t - 1.24f) / 0.24f) * (1f - ease((t - 1.80f) / 0.24f))
                p.lean = (-22f * skid + 2f * settle) * on
                p.rot = -6f * skid * on
                p.head = (-10f * skid + 4f * settle) * on
                p.nSa = (12f + 96f * skid + 8f * settle) * on
                p.fSa = (10f + 84f * skid + 6f * settle) * on
                p.nEb = (18f - 6f * skid) * on
                p.fEb = (16f - 4f * skid) * on
                p.nHa = (8f + 44f * skid + 6f * settle) * on; p.nKb = (10f + 6f * settle) * on
                p.fHa = (-10f - 28f * skid) * on; p.fKb = (12f + 64f * skid + 6f * settle) * on
                p.lift = 1.5f * skid * on
                p.dx = (-3f * skid + 1.2f * settle) * on
            }
            SAnim.SOW -> { // بذر: انحناء فوق الأرض، اليد تنثر الحبّ في قوس عريض من الخصر إلى أمام الوجه، والأخرى تحمل الكيس، وخطوات صغيرة
                val on = ease(t / 0.26f) * (1f - ease((t - 2.06f) / 0.34f))
                val ph = w(t, 0.72f)
                val arc = (ph + 1f) * 0.5f
                p.lean = (22f + 4f * arc) * on
                p.head = (12f + 7f * arc) * on
                p.nSa = (34f + 94f * arc) * on; p.nEb = (48f - 32f * arc) * on
                p.fSa = 24f * on; p.fEb = 104f * on
                p.nHa = (5f + 9f * max(0f, ph)) * on; p.fHa = (-5f - 9f * max(0f, -ph)) * on
                p.nKb = (10f + 12f * max(0f, -ph)) * on; p.fKb = (10f + 12f * max(0f, ph)) * on
                p.lift = 1.4f * abs(ph) * on
                p.dx = 1.6f * ph * on
            }
            SAnim.CHISEL -> { // نحت: انحناء على الحجر، يد تثبّت الإزميل منخفضاً ويد تنقر عليه بمطرقة صغيرة، والجذع يرتدّ مع كل نقرة
                val on = ease(t / 0.26f) * (1f - ease((t - 2.08f) / 0.34f))
                val beat = w(t, 2.10f)
                val tap = max(0f, beat)
                val back = max(0f, -beat)
                p.lean = (26f + 2.5f * tap * tap) * on
                p.head = (15f + 3f * tap * tap) * on
                p.nSa = (44f + 40f * back) * on; p.nEb = (70f - 26f * tap) * on
                p.fSa = 30f * on; p.fEb = 16f * on
                p.nHa = 12f * on; p.fHa = -10f * on
                p.nKb = 16f * on; p.fKb = 12f * on
                p.dx = 0.6f * tap * on
            }
            SAnim.SCOOP -> { // التقاط من الأرض: انحناء عميق ويد تنزل إلى الأرض تلتقط شيئاً، ثم ارتفاع واليد تُقرّبه من الصدر للنظر إليه
                val on = ease(t / 0.22f) * (1f - ease((t - 2.02f) / 0.34f))
                val down = ease((t - 0.08f) / 0.30f) * (1f - ease((t - 0.76f) / 0.18f))
                val up = ease((t - 0.86f) / 0.34f) * (1f - ease((t - 1.94f) / 0.30f))
                p.lean = (52f * down + 6f * up) * on
                p.head = (18f * down - 4f * up) * on
                p.nSa = (26f * down + 58f * up + 4f) * on
                p.nEb = (6f * down + 84f * up) * on
                p.fSa = (30f * down + 12f * up) * on; p.fEb = (54f * down + 6f * up) * on
                p.nHa = (-14f * down + 4f * up) * on; p.fHa = (16f * down) * on
                p.nKb = (58f * down + 6f * up) * on; p.fKb = (50f * down + 6f * up) * on
                p.dx = -1.2f * down * on
            }
            SAnim.FLAP -> { // رفرفة كطائر: انحناء أماماً والذراعان ترفرفان معاً منخفضتين ثم عاليتين فوق الكتفين، وقفزات صغيرة
                val on = ease(t / 0.24f) * (1f - ease((t - 2.04f) / 0.34f))
                val ph = w(t, 1.55f)
                val stepPh = w(t, 3.10f)
                val wing = 94f + 46f * ph
                p.lean = (24f + 5f * ph) * on
                p.head = (6f - 10f * ph) * on
                p.nSa = wing * on; p.fSa = (wing - 8f * ph) * on
                p.nEb = (16f - 12f * ph) * on; p.fEb = (16f - 12f * ph) * on
                p.nHa = 10f * stepPh * on; p.fHa = -10f * stepPh * on
                p.nKb = (8f + 26f * max(0f, stepPh)) * on; p.fKb = (8f + 26f * max(0f, -stepPh)) * on
                p.lift = 3.6f * abs(ph) * on
                p.dx = 1.4f * stepPh * on
            }
            SAnim.MOP -> { // مسح الأرضية: انحناء على الممسحة، اليدان منخفضتان تدفعان أماماً وتشدّان إلى القدمين، وخطوات تراجع
                val on = ease(t / 0.26f) * (1f - ease((t - 2.04f) / 0.34f))
                val ph = w(t, 0.60f)
                val push = (ph + 1f) * 0.5f
                p.lean = (34f + 9f * push) * on
                p.head = (14f + 3f * push) * on
                p.nSa = (26f + 52f * push) * on; p.fSa = (24f + 52f * push) * on
                p.nEb = (18f - 14f * push) * on; p.fEb = (16f - 14f * push) * on
                p.nHa = (10f + 12f * push) * on; p.fHa = (-10f - 12f * push) * on
                p.nKb = (26f + 10f * push) * on; p.fKb = (24f + 10f * push) * on
                p.dx = -1.8f * push * on
            }
            SAnim.STIR -> { // تحريك قدر: انحناء فوق القدر المنخفض، اليدان تمسكان الملعقة وترسمان دائرة كاملة، والجسم يتمايل معها
                val on = ease(t / 0.28f) * (1f - ease((t - 2.06f) / 0.34f))
                val sy = w(t, 0.45f); val sz = w(t, 0.45f, 0.25f)
                p.lean = (26f + 5f * sz) * on
                p.head = (14f + 2f * sz) * on
                p.nSa = (58f + 26f * sy) * on; p.fSa = (56f + 26f * sy) * on
                p.nEb = (34f + 26f * sz) * on; p.fEb = (32f + 26f * sz) * on
                p.nHa = 8f * on; p.fHa = -8f * on
                p.nKb = (16f + 6f * sz) * on; p.fKb = (16f - 6f * sz) * on
                p.rot = 2.2f * sz * on
            }
            SAnim.KNEAD -> { // عجن: انحناء فوق الطاولة، القبضتان تغوصان في العجين أماماً ثم تُطويانه إلى الصدر، والجذع يهبط مع كل ضغطة
                val on = ease(t / 0.26f) * (1f - ease((t - 2.04f) / 0.34f))
                val ph = w(t, 0.72f)
                val press = (ph + 1f) * 0.5f
                p.lean = (30f + 8f * press) * on
                p.head = (15f + 3f * press) * on
                p.nSa = (66f + 16f * press) * on; p.fSa = (60f + 14f * press) * on
                p.nEb = (-40f - 14f * press) * on; p.fEb = (-32f - 12f * press) * on
                p.nHa = 8f * on; p.fHa = -8f * on
                p.nKb = (14f + 12f * press) * on; p.fKb = (14f + 12f * press) * on
                p.dx = 0.9f * press * on
            }
            SAnim.SHARPEN -> { // شحذ: انحناء فوق المسنّ، اليد القريبة تثبّت النصل منخفضاً، والبعيدة تدفع على طوله ثم تعود بخطفة والصدر يتابع
                val on = ease(t / 0.26f) * (1f - ease((t - 2.06f) / 0.34f))
                val stroke = (w(t, 1.15f) + 1f) * 0.5f
                p.lean = (36f + 4f * stroke) * on
                p.head = 16f * on
                p.nSa = (10f + 6f * stroke) * on; p.nEb = -6f * on
                p.fSa = (46f + 62f * stroke) * on; p.fEb = (-30f - 20f * (1f - stroke)) * on
                p.nHa = 6f * on; p.fHa = -6f * on
                p.nKb = (20f + 6f * stroke) * on; p.fKb = (20f + 6f * stroke) * on
                p.dx = 0.7f * stroke * on
            }
            SAnim.SPRAY -> { // رشّ: اليد تكنس الجدار بمروحة أفقية والمعصم ينقر في نهاية كل كنسة، والأخرى على الخصر، والجسم يتمايل معها
                val on = ease(t / 0.24f) * (1f - ease((t - 2.04f) / 0.34f))
                val ph = w(t, 0.62f)
                val tick = w(t, 4.4f)
                p.lean = (8f + 4f * ph) * on
                p.head = (-3f - 5f * ph) * on
                p.nSa = (78f + 20f * ph) * on; p.nEb = (6f + 12f * tick) * on
                p.fSa = (68f + 16f * ph) * on; p.fEb = (8f + 10f * tick) * on
                p.rot = 1.6f * ph * on
                p.nHa = 5f * on; p.fHa = -5f * on
                p.nKb = 10f * on; p.fKb = 10f * on
            }
            SAnim.PLANT -> { // غرس شتلة: ينزل قرفصاءً ويدفن اليد في التراب ويضغط حول الساق، ثم ينهض وينفض يديه
                val on = ease(t / 0.26f) * (1f - ease((t - 2.10f) / 0.34f))
                val down = ease((t - 0.10f) / 0.36f) * (1f - ease((t - 1.44f) / 0.30f))
                val pat = w(t, 1.5f)
                p.lean = 54f * down * on
                p.head = 20f * down * on
                p.nSa = (10f + 26f * down) * on; p.nEb = (-4f - 8f * down) * on
                p.fSa = (14f + 24f * down) * on; p.fEb = (34f + 20f * down + 6f * pat * down) * on
                p.nHa = 40f * down * on; p.fHa = -30f * down * on
                p.nKb = (10f + 62f * down) * on; p.fKb = (12f + 52f * down) * on
                p.dx = 1f * down * on
            }
            SAnim.VOLLEY -> { // ضربة طائرة: قرفصاء ثم وثبة والذراعان ترتفعان معاً فوق الرأس، الكف يضرب الكرة أماماً ثم يهبط على القدمين
                val on = ease(t / 0.24f) * (1f - ease((t - 2.16f) / 0.32f))
                val crouch = ease((t - 0.06f) / 0.30f) * (1f - ease((t - 0.48f) / 0.16f))
                val air = ease((t - 0.52f) / 0.26f) * (1f - ease((t - 1.16f) / 0.24f))
                val spike = ease((t - 0.92f) / 0.16f) * (1f - ease((t - 1.22f) / 0.26f))
                val land = ease((t - 1.30f) / 0.20f) * (1f - ease((t - 1.72f) / 0.26f))
                p.lean = (6f * crouch - 10f * air + 4f * land) * on
                p.head = (-12f * air + 6f * land) * on
                p.nSa = (60f * crouch + 172f * air) * on; p.nEb = (-14f * air - 30f * spike) * on
                p.fSa = (56f * crouch + 168f * air) * on; p.fEb = (-12f * air - 26f * spike) * on
                p.nKb = (46f * crouch + 20f * air + 36f * land) * on
                p.fKb = (46f * crouch + 20f * air + 36f * land) * on
                p.nHa = 10f * crouch * on; p.fHa = -10f * crouch * on
                p.lift = 34f * air * on
            }
            SAnim.CRANK -> { // إدارة مرفاع: اليدان على بكرة أمام الصدر تتبادلان الصعود والهبوط في دورة كاملة، والأرداف تدفع مع كل جذب
                val on = ease(t / 0.28f) * (1f - ease((t - 2.06f) / 0.34f))
                val sy = w(t, 0.50f); val sz = w(t, 0.50f, 0.25f)
                p.lean = (14f + 5f * sz) * on
                p.head = (6f + 3f * sz) * on
                p.nSa = (52f + 16f * sy) * on; p.nEb = (52f + 48f * sz) * on
                p.fSa = (52f - 16f * sy) * on; p.fEb = (52f - 48f * sz) * on
                p.nHa = 6f * on; p.fHa = -6f * on
                p.nKb = (16f + 8f * sz) * on; p.fKb = (16f + 8f * sz) * on
            }
            SAnim.SHIELD -> { // تصدٍّ: الساعدان يرتفعان متصالبين أمام الوجه، الرأس ينحني خلفهما، والركبتان تنثنيان ثم يرتخي
                val on = ease(t / 0.22f) * (1f - ease((t - 2.02f) / 0.36f))
                val up = ease((t - 0.06f) / 0.24f) * (1f - ease((t - 1.70f) / 0.30f))
                val brace = w(t, 2.2f)
                p.lean = (-6f - 1.5f * brace) * up * on
                p.head = 6f * up * on
                p.nSa = (58f + 3f * brace) * up * on; p.nEb = (112f - 3f * brace) * up * on
                p.fSa = (60f - 3f * brace) * up * on; p.fEb = (100f + 3f * brace) * up * on
                p.nHa = (6f * up) * on; p.fHa = (-6f * up) * on
                p.nKb = (18f + 4f * up) * on; p.fKb = (16f + 4f * up) * on
                p.dx = (-1.4f) * up * on
            }
            SAnim.HOE -> { // عزق: رفع الفأسين فوق الرأس ثم نزولها إلى الأرض بخطوة، والجسم ينحني مع الضربة ويرتد
                val on = ease(t / 0.26f) * (1f - ease((t - 2.06f) / 0.34f))
                val raise = ease((t - 0.06f) / 0.34f) * (1f - ease((t - 0.80f) / 0.18f))
                val hit = ease((t - 0.84f) / 0.14f) * (1f - ease((t - 1.02f) / 0.16f))
                val pull = ease((t - 1.30f) / 0.24f) * (1f - ease((t - 1.68f) / 0.24f))
                p.lean = (-6f * raise + 46f * hit + 34f * pull) * on
                p.head = (10f * raise + 14f * hit) * on
                p.nSa = (168f * raise + 6f * hit + 12f * pull) * on
                p.nEb = (-4f * raise + 2f * hit + 8f * pull) * on
                p.fSa = (160f * raise + 4f * hit + 10f * pull) * on
                p.fEb = (-6f * raise + 2f * hit + 6f * pull) * on
                p.nHa = (8f * raise - 10f * hit) * on; p.fHa = (-8f * raise + 10f * hit) * on
                p.nKb = (6f + 34f * hit + 26f * pull) * on; p.fKb = (6f + 30f * hit + 22f * pull) * on
                p.dx = (2f * hit - 5f * pull) * on
            }
            SAnim.SWAT -> { // ضربة ذبابة: الكفّ ترتفع فوق الرأس ثم تنزل بقوس سريع أمام الصدر والرأس ينحّي نفسه، ثم مسحة ثانية
                val on = ease(t / 0.18f) * (1f - ease((t - 2.00f) / 0.30f))
                val r1 = ease((t - 0.08f) / 0.14f) * (1f - ease((t - 0.34f) / 0.10f))
                val s1 = ease((t - 0.34f) / 0.08f) * (1f - ease((t - 0.60f) / 0.12f))
                val r2 = ease((t - 0.74f) / 0.14f) * (1f - ease((t - 1.00f) / 0.10f))
                val s2 = ease((t - 1.00f) / 0.08f) * (1f - ease((t - 1.26f) / 0.12f))
                val track = w(t, 1.1f)
                p.lean = (-4f * (s1 + s2) + 3f * (r1 + r2)) * on
                p.head = (-26f * (s1 + s2) + 8f * (r1 + r2)) * on
                p.nSa = (152f * (r1 + r2) + 22f * (s1 + s2) + 4f * track) * on
                p.nEb = (-18f * (r1 + r2) + 44f * (s1 + s2)) * on
                p.fSa = (26f + 8f * (s1 + s2) + 5f * track) * on; p.fEb = (34f + 10f * (s1 + s2)) * on
                p.nHa = 6f * on; p.fHa = -6f * on
                p.nKb = (8f + 14f * (s1 + s2)) * on; p.fKb = 8f * on
                p.rot = (-4f * s1 + 4f * s2) * on
            }
            SAnim.TAPDANCE -> { // نقر إيقاعي: على أطراف القدمين، الكعبان يتبادلان النقر، والذراعان تنخفضان للتوازن والجسم يتمايل
                val on = ease(t / 0.24f) * (1f - ease((t - 2.10f) / 0.34f))
                val ph = w(t, 1.15f)
                val up = max(0f, ph); val dn = max(0f, -ph)
                p.lean = (2f + 2f * ph) * on
                p.head = -3f * on
                p.nSa = (-20f + 12f * ph) * on; p.fSa = (-20f - 12f * ph) * on
                p.nEb = (26f + 8f * dn) * on; p.fEb = (26f + 8f * up) * on
                p.nHa = (12f * up - 6f) * on; p.fHa = (12f * dn - 6f) * on
                p.nKb = (8f + 22f * dn) * on; p.fKb = (8f + 22f * up) * on
                p.lift = 1.6f * max(up, dn) * on
                p.rot = 2.2f * ph * on
                p.dx = 0.5f * ph * on
            }
            SAnim.BUNT -> { // ضربة خفيفة: القبضة أمام البطن، عصا مستوية، دفعة قصيرة حادة إلى الأمام ثم ارتداد، والركبتان تنثنيان
                val on = ease(t / 0.22f) * (1f - ease((t - 2.04f) / 0.32f))
                val stance = ease((t - 0.06f) / 0.26f) * (1f - ease((t - 1.82f) / 0.28f))
                val jab = ease((t - 0.52f) / 0.10f) * (1f - ease((t - 0.74f) / 0.14f))
                val jab2 = ease((t - 1.06f) / 0.10f) * (1f - ease((t - 1.28f) / 0.14f))
                p.lean = (10f * stance - 4f * (jab + jab2)) * on
                p.head = (8f * stance) * on
                p.nSa = (66f + 22f * (jab + jab2)) * on; p.nEb = (12f - 6f * (jab + jab2)) * on
                p.fSa = (62f + 22f * (jab + jab2)) * on; p.fEb = (14f - 6f * (jab + jab2)) * on
                p.nHa = (12f * stance) * on; p.fHa = (-12f * stance) * on
                p.nKb = (22f + 8f * stance) * on; p.fKb = (20f + 8f * stance) * on
                p.dx = (1.8f * (jab + jab2)) * on
            }
            SAnim.TIE -> { // ربط حذاء: انحناء عميق واليدان عند القدم، سحب الخيط مرتين، ثم ينهض ويختبر القدم
                val on = ease(t / 0.24f) * (1f - ease((t - 2.16f) / 0.34f))
                val down = ease((t - 0.08f) / 0.34f) * (1f - ease((t - 1.42f) / 0.26f))
                val tug = w(t, 1.9f)
                val rise = ease((t - 1.62f) / 0.24f) * (1f - ease((t - 1.96f) / 0.24f))
                p.lean = (62f * down) * on
                p.head = (26f * down - 8f * rise) * on
                p.nSa = (18f + 30f * down + 4f * tug * down) * on
                p.nEb = (-6f - 26f * down + 4f * tug * down) * on
                p.fSa = (14f + 34f * down - 4f * tug * down) * on
                p.fEb = (-4f - 22f * down - 4f * tug * down) * on
                p.nHa = (4f + 30f * down - 12f * rise) * on
                p.fHa = (-4f + 18f * down) * on
                p.nKb = (10f + 58f * down + 14f * rise) * on
                p.fKb = (10f + 46f * down) * on
                p.dx = (2f * down) * on
            }
            SAnim.RAKE -> { // جرف أوراق: انحناء أمامي والذراعان تمسكان المذراة منخفضين، والجسم يتأرجح بين مدّ طويل وسحب نحو القدمين
                val on = ease(t / 0.24f) * (1f - ease((t - 2.16f) / 0.30f))
                val bend = ease((t - 0.06f) / 0.26f) * (1f - ease((t - 1.96f) / 0.22f))
                val ph = w(t, 1.15f)
                val pull = max(0f, ph); val reach = max(0f, -ph)
                p.lean = (16f + 26f * reach) * bend * on
                p.head = (14f - 6f * reach) * bend * on
                p.nSa = (44f + 12f * reach) * bend * on
                p.nEb = (12f + 8f * pull) * bend * on
                p.fSa = (36f + 10f * reach) * bend * on
                p.fEb = (16f + 8f * pull) * bend * on
                p.nHa = (12f * bend) * on; p.fHa = (-10f * bend) * on
                p.nKb = (24f - 6f * reach) * bend * on; p.fKb = (22f - 6f * reach) * bend * on
                p.dx = (-3f * pull) * bend * on
            }
            SAnim.CAST -> { // رمي صنارة: الذراع إلى الخلف فوق الكتف، ثم قصبة إلى الأمام والجسم يميل، ثم لفّ البكرة واليدان تدوران أمام الصدر
                val on = ease(t / 0.20f) * (1f - ease((t - 2.24f) / 0.30f))
                val back = ease((t - 0.10f) / 0.30f) * (1f - ease((t - 0.82f) / 0.10f))
                val fwd = ease((t - 0.82f) / 0.10f) * (1f - ease((t - 1.08f) / 0.20f))
                val reel = ease((t - 1.14f) / 0.20f) * (1f - ease((t - 1.92f) / 0.24f))
                val rz = w(t, 1.6f); val rz2 = w(t, 1.6f, 0.3f)
                p.lean = (-10f * back + 22f * fwd - 3f * reel) * on
                p.head = (8f * back + 12f * fwd - 5f * reel) * on
                p.nSa = (158f * back + 46f * fwd + (52f + 12f * rz) * reel) * on
                p.nEb = (18f * back - 4f * fwd + (58f + 20f * rz2) * reel) * on
                p.fSa = (18f + 14f * back + 4f * fwd + (48f - 12f * rz) * reel) * on
                p.fEb = (54f + 8f * back + (54f - 20f * rz2) * reel) * on
                p.nHa = (8f * back + 14f * fwd) * on; p.fHa = (-12f * fwd) * on
                p.nKb = (8f + 14f * fwd + 8f * reel) * on; p.fKb = (6f + 12f * fwd + 8f * reel) * on
                p.dx = (3f * fwd) * on
            }
            SAnim.WRING -> { // عصر قماشة: اليدان ملتصقتان أمام البطن والجسم يلتفت يمنة ويسرة مع اللفّ، والركبتان مثنيتان
                val on = ease(t / 0.22f) * (1f - ease((t - 2.02f) / 0.32f))
                val hold = ease((t - 0.08f) / 0.26f) * (1f - ease((t - 1.72f) / 0.24f))
                val tw = w(t, 1.25f)
                p.lean = (14f + 5f * tw) * hold * on
                p.head = (10f + 2f * tw) * hold * on
                p.nSa = (30f + 8f * tw) * hold * on
                p.nEb = (46f - 16f * tw) * hold * on
                p.fSa = (30f - 8f * tw) * hold * on
                p.fEb = (46f + 16f * tw) * hold * on
                p.nHa = 8f * hold * on; p.fHa = -8f * hold * on
                p.nKb = (18f + 5f * max(0f, tw)) * hold * on; p.fKb = (18f + 5f * max(0f, -tw)) * hold * on
                p.rot = 6f * tw * hold * on
                p.dx = 1.2f * tw * hold * on
            }
            SAnim.POUR -> { // صبّ من إبريق: اليدان إلى الأمام عند الصدر تحملان الإبريق، ثم تميلان إلى أسفل والجسم ينحني والرأس يتتبّع الكوب
                val on = ease(t / 0.22f) * (1f - ease((t - 2.10f) / 0.30f))
                val lift = ease((t - 0.08f) / 0.26f) * (1f - ease((t - 1.86f) / 0.24f))
                val tip = ease((t - 0.50f) / 0.24f) * (1f - ease((t - 1.24f) / 0.26f))
                val shake = w(t, 2.6f) * tip
                p.lean = (3f + 16f * tip + 0.8f * shake) * on
                p.head = (4f * lift + 20f * tip) * on
                p.nSa = (58f * lift + 14f * tip + 1.4f * shake) * on
                p.nEb = (20f * lift + 26f * tip) * on
                p.fSa = (52f * lift + 12f * tip - 1.4f * shake) * on
                p.fEb = (24f * lift + 24f * tip) * on
                p.nHa = (4f - 4f * tip) * on; p.fHa = (-4f + 4f * tip) * on
                p.nKb = (8f + 12f * tip) * on; p.fKb = (6f + 6f * tip) * on
                p.dx = (1.5f * tip) * on
            }
            SAnim.BRUSH -> { // تمشيط شعر: اليد القريبة تبقى عند أعلى الرأس والساعد يمسح نزولاً خلفه، والرأس يميل مع كل مشطة
                val on = ease(t / 0.22f) * (1f - ease((t - 2.10f) / 0.34f))
                val up = ease((t - 0.06f) / 0.24f) * (1f - ease((t - 1.76f) / 0.28f))
                val a = (w(t, 1.4f) + 1f) / 2f
                p.lean = (-2f + 3f * a) * up * on
                p.head = (6f - 10f * a) * up * on
                p.nSa = (108f + 26f * a) * up * on
                p.nEb = (94f - 34f * a) * up * on
                p.fSa = 26f * up * on; p.fEb = 84f * up * on
                p.nHa = 4f * up * on; p.fHa = -4f * up * on
                p.nKb = 6f * up * on; p.fKb = 6f * up * on
            }
            SAnim.WHIP -> { // ضربة سوط: اليد تصعد خلف الكتف، ثم تنزل بقوس أمامي حاد والجسم يرتدّ للخلف قبل أن يعتدل
                val on = ease(t / 0.20f) * (1f - ease((t - 2.10f) / 0.30f))
                val back = ease((t - 0.10f) / 0.34f) * (1f - ease((t - 0.90f) / 0.10f))
                val crack = ease((t - 0.90f) / 0.10f) * (1f - ease((t - 1.06f) / 0.24f))
                val recoil = ease((t - 1.06f) / 0.16f) * (1f - ease((t - 1.60f) / 0.30f))
                p.lean = (-18f * back + 24f * crack - 8f * recoil) * on
                p.head = (10f * back + 6f * crack - 4f * recoil) * on
                p.nSa = (176f * back + 30f * crack + 6f * recoil) * on
                p.nEb = (20f * back + 6f * crack + 8f * recoil) * on
                p.fSa = 12f * on; p.fEb = 62f * on
                p.nHa = (-10f * back + 12f * crack) * on; p.fHa = (10f * back - 12f * crack) * on
                p.nKb = (6f + 16f * crack) * on; p.fKb = (6f + 12f * crack) * on
                p.dx = (2f * crack) * on
            }
            SAnim.WEAVE -> { // نسج: الجسم يتمايل يميناً ويساراً واليدان معاً تعبران يساراً ويميناً أمام الصدر كالمكوك
                val on = ease(t / 0.22f) * (1f - ease((t - 2.20f) / 0.32f))
                val hold = ease((t - 0.08f) / 0.26f) * (1f - ease((t - 1.92f) / 0.26f))
                val ph = w(t, 1.35f)
                p.rot = 7f * ph * hold * on
                p.lean = (6f + 2f * ph) * hold * on
                p.head = 8f * hold * on
                p.nSa = (40f - 14f * ph) * hold * on
                p.nEb = (74f + 12f * ph) * hold * on
                p.fSa = (40f + 14f * ph) * hold * on
                p.fEb = (74f - 12f * ph) * hold * on
                p.nHa = 6f * hold * on; p.fHa = -6f * hold * on
                p.nKb = (14f + 6f * ph) * hold * on; p.fKb = (14f - 6f * ph) * hold * on
                p.dx = (1.6f * ph) * hold * on
            }
            SAnim.LADDER -> { // تسلّق سُلَّم: اليدان تناوباً ترتفعان فوق الرأس والرجل ترفع مع كل ربة، والجسم ممتد
                val on = ease(t / 0.20f) * (1f - ease((t - 2.26f) / 0.30f))
                val ph = w(t, 1.5f)
                val l = max(0f, ph); val r = max(0f, -ph)
                p.nSa = (120f + 40f * r) * on
                p.nEb = (30f + 18f * r) * on
                p.fSa = (120f + 40f * l) * on
                p.fEb = (30f + 18f * l) * on
                p.nHa = 6f * on; p.fHa = 6f * on
                p.nKb = (30f + 46f * l) * on
                p.fKb = (30f + 46f * r) * on
                p.head = 8f * on
                p.lean = 3f * on
                p.lift = (2f * max(l, r)) * on
            }
            SAnim.STAKE -> { // تثبيت أوتاد: اليدان معاً ترتفعان فوق الكتف بمطرقة ثقيلة ثم تنزلان بقوة على وتد أمام القدم
                val on = ease(t / 0.18f) * (1f - ease((t - 2.20f) / 0.28f))
                val up = ease((t - 0.08f) / 0.34f) * (1f - ease((t - 1.02f) / 0.12f))
                val strike = ease((t - 1.02f) / 0.10f) * (1f - ease((t - 1.22f) / 0.30f))
                val again = ease((t - 1.50f) / 0.24f) * (1f - ease((t - 1.92f) / 0.10f)) * (1f - ease((t - 2.02f) / 0.14f))
                val high = max(up, again)
                p.lean = (-14f * high + 26f * strike) * on
                p.head = (10f * high + 14f * strike) * on
                p.nSa = (170f * high + 34f * strike) * on
                p.nEb = (24f * high + 8f * strike) * on
                p.fSa = (168f * high + 34f * strike) * on
                p.fEb = (24f * high + 8f * strike) * on
                p.nHa = (-6f * high + 8f * strike) * on; p.fHa = (-6f * high + 8f * strike) * on
                p.nKb = (8f + 20f * strike) * on; p.fKb = (8f + 16f * strike) * on
                p.dx = (3f * strike) * on
            }
            SAnim.POLISH -> { // تلميع: الجسم منحنٍ قليلاً واليد القريبة تحرّك دوائر سريعة على سطح منخفض والذراع الأخرى ثابتة عند الركبة
                val on = ease(t / 0.22f) * (1f - ease((t - 2.16f) / 0.30f))
                val hold = ease((t - 0.08f) / 0.26f) * (1f - ease((t - 1.88f) / 0.26f))
                val cx = w(t, 2.6f); val cy = w(t, 2.6f, 0.25f)
                p.lean = (20f + 3f * cx) * hold * on
                p.head = (18f + 4f * cx) * hold * on
                p.nSa = (48f + 14f * cx) * hold * on
                p.nEb = (58f + 18f * cy) * hold * on
                p.fSa = 30f * hold * on
                p.fEb = (66f + 6f * cx) * hold * on
                p.nHa = 5f * hold * on; p.fHa = -4f * hold * on
                p.nKb = (26f + 6f * cy) * hold * on; p.fKb = 22f * hold * on
                p.dx = (1.2f * cx) * hold * on
            }
            SAnim.HURDLE -> { // قفز حواجز: اندفاعة أمامية، الرجل الأمامية ممدودة فوق الحاجز والخلفية للخلف، ثم هبوط واستقرار
                val on = ease(t / 0.18f) * (1f - ease((t - 2.24f) / 0.30f))
                val prep = ease((t - 0.06f) / 0.28f) * (1f - ease((t - 0.58f) / 0.10f))
                val air = ease((t - 0.58f) / 0.12f) * (1f - ease((t - 1.34f) / 0.34f))
                val land = ease((t - 1.34f) / 0.18f) * (1f - ease((t - 1.90f) / 0.30f))
                val arc = sin(((t - 0.58f) / 0.76f).coerceIn(0f, 1f) * PI.toFloat())
                p.lean = (10f * prep + 22f * air - 14f * land) * on
                p.head = (6f * prep + 10f * air - 6f * land) * on
                p.nSa = (60f * prep + 110f * air + 40f * land) * on
                p.nEb = (40f * prep + 20f * air + 50f * land) * on
                p.fSa = (50f * prep - 60f * air + 44f * land) * on
                p.fEb = (44f * prep + 70f * air + 40f * land) * on
                p.nKb = (34f * prep + 8f * air + 42f * land) * on
                p.fKb = (34f * prep + 10f * air + 38f * land) * on
                p.lift = (26f * arc) * air * on
                p.dx = (10f * air) * on
            }
            SAnim.DIAL -> { // قرص خزنة: الجسم جانبي واليد القريبة تدور دوائر صغيرة أمام الصدر، ثم تثبّت ويديه على المقبض والجسم يشدّ
                val on = ease(t / 0.20f) * (1f - ease((t - 2.26f) / 0.30f))
                val spin = ease((t - 0.10f) / 0.26f) * (1f - ease((t - 1.50f) / 0.22f))
                val pull = ease((t - 1.62f) / 0.26f) * (1f - ease((t - 2.02f) / 0.22f))
                val ph = w(t, 1.9f)
                p.rot = 14f * spin * on
                p.lean = (-2f - 6f * pull) * on
                p.head = 8f * spin * on
                p.nSa = (52f + 16f * ph) * spin * on + (58f - 20f * pull) * pull * on
                p.nEb = (70f + 14f * ph) * spin * on + (40f * pull) * on
                p.fSa = (44f - 12f * ph) * spin * on + (50f * pull) * on
                p.fEb = (78f - 16f * ph) * spin * on + (48f * pull) * on
                p.nHa = 6f * on; p.fHa = -6f * on
                p.nKb = (10f + 14f * pull) * on; p.fKb = (10f + 12f * pull) * on
                p.dx = (-3f * pull) * on
            }
            SAnim.KNIT -> { // حياكة: الرأس منحنٍ واليدان معاً أمام البطن، الإبرتان تتناوبان بلمسات صغيرة سريعة والجسم يتأرجح قليلاً
                val on = ease(t / 0.22f) * (1f - ease((t - 2.20f) / 0.30f))
                val hold = ease((t - 0.08f) / 0.26f) * (1f - ease((t - 1.92f) / 0.26f))
                val ph = w(t, 2.4f); val ph2 = w(t, 2.4f, 0.25f)
                p.lean = (14f + 2f * ph) * hold * on
                p.head = (24f + 3f * ph2) * hold * on
                p.nSa = (26f + 8f * ph) * hold * on
                p.nEb = (92f + 18f * ph2) * hold * on
                p.fSa = (26f - 8f * ph) * hold * on
                p.fEb = (92f - 18f * ph2) * hold * on
                p.nHa = 4f * hold * on; p.fHa = -4f * hold * on
                p.nKb = (12f + 3f * ph) * hold * on; p.fKb = (12f - 3f * ph) * hold * on
                p.dx = (0.8f * ph) * hold * on
            }
            SAnim.ARCHER -> { // رمي قوس: وقفة جانبية، ذراع ممتدة أماماً بالقوس والأخرى تسحب الوتر إلى الخد ثم تفلته فتنفتح اليدان
                val on = ease(t / 0.18f) * (1f - ease((t - 2.20f) / 0.30f))
                val raise = ease((t - 0.06f) / 0.30f) * (1f - ease((t - 1.86f) / 0.30f))
                val draw = ease((t - 0.44f) / 0.36f) * (1f - ease((t - 1.10f) / 0.08f))
                val rel = ease((t - 1.10f) / 0.10f) * (1f - ease((t - 1.58f) / 0.40f))
                p.rot = 8f * raise * on
                p.lean = (-4f * draw + 8f * rel) * on
                p.head = (4f * raise + 4f * rel) * on
                p.nSa = 96f * raise * on
                p.nEb = (4f + 2f * rel) * raise * on
                p.fSa = (80f + 26f * rel - 6f * draw) * raise * on
                p.fEb = (16f + 112f * draw - 100f * rel) * raise * on
                p.nHa = (16f - 4f * rel) * raise * on; p.fHa = (-14f + 4f * rel) * raise * on
                p.nKb = (10f + 8f * draw) * on; p.fKb = (8f + 6f * draw) * on
                p.dx = (-3f * draw + 4f * rel) * on
            }
            SAnim.BELLRING -> { // قرع جرس: اليدان معاً فوق الرأس تمسكان حبلاً، ثم تنزلان بالجسم كله مع ثني الركبتين وترتفعان مرتين
                val on = ease(t / 0.18f) * (1f - ease((t - 2.26f) / 0.30f))
                val hang = ease((t - 0.06f) / 0.26f) * (1f - ease((t - 1.90f) / 0.30f))
                val p1 = ease((t - 0.34f) / 0.28f) * (1f - ease((t - 0.72f) / 0.32f))
                val p2 = ease((t - 1.10f) / 0.26f) * (1f - ease((t - 1.52f) / 0.34f))
                val pull = max(p1, p2)
                p.lean = (4f + 10f * pull) * on
                p.head = (-10f * hang + 12f * pull) * on
                p.nSa = (174f - 88f * pull) * hang * on
                p.nEb = (10f + 22f * pull) * hang * on
                p.fSa = (174f - 88f * pull) * hang * on
                p.fEb = (10f + 22f * pull) * hang * on
                p.nHa = (2f + 14f * pull) * on; p.fHa = (-2f - 8f * pull) * on
                p.nKb = (4f + 46f * pull) * on; p.fKb = (4f + 38f * pull) * on
                p.dx = (1.5f * pull) * on
            }
            SAnim.SIEVE -> { // نخل: الذراعان ممدودتان أمام الخصر واليدان تهزّان الغربال يميناً ويساراً بسرعة والجسم يتمايل معهما
                val on = ease(t / 0.20f) * (1f - ease((t - 2.16f) / 0.30f))
                val hold = ease((t - 0.06f) / 0.24f) * (1f - ease((t - 1.88f) / 0.28f))
                val sx = w(t, 3.0f); val sy = w(t, 3.0f, 0.25f)
                p.lean = (10f + 2f * sx) * hold * on
                p.head = 16f * hold * on
                p.nSa = (62f + 12f * sx) * hold * on
                p.nEb = (58f + 14f * sy) * hold * on
                p.fSa = (62f - 12f * sx) * hold * on
                p.fEb = (58f - 14f * sy) * hold * on
                p.nHa = 6f * hold * on; p.fHa = -6f * hold * on
                p.nKb = (14f + 4f * sx) * hold * on; p.fKb = (14f - 4f * sx) * hold * on
                p.dx = (2.6f * sx) * hold * on
            }
            SAnim.SHELFWIPE -> { // مسح رفّ عالٍ: الذراعان مرفوعتان عالياً تكتسحان يميناً ويساراً أمام الرأس والجسم يرتفع على أطراف الأصابع
                val on = ease(t / 0.20f) * (1f - ease((t - 2.20f) / 0.30f))
                val hold = ease((t - 0.10f) / 0.28f) * (1f - ease((t - 1.90f) / 0.28f))
                val sw = w(t, 1.3f)
                p.lean = (-4f + 5f * sw) * hold * on
                p.head = (-10f - 4f * sw) * hold * on
                p.nSa = (168f + 30f * sw) * hold * on
                p.nEb = (16f + 6f * sw) * hold * on
                p.fSa = (168f + 30f * sw) * hold * on
                p.fEb = (16f + 6f * sw) * hold * on
                p.nHa = (4f + 3f * sw) * hold * on; p.fHa = (-4f + 3f * sw) * hold * on
                p.nKb = 4f * hold * on; p.fKb = 4f * hold * on
                p.lift = (2.5f * abs(sw)) * hold * on
                p.dx = (2f * sw) * hold * on
            }
            SAnim.GLIDE -> { // تحليق: الذراعان مفرودتان كجناحين، الجسم يميل مع الانعطاف ويهبط ثم يعلو والركبة الخلفية تنثني في الهواء
                val on = ease(t / 0.24f) * (1f - ease((t - 2.20f) / 0.34f))
                val hold = ease((t - 0.06f) / 0.30f) * (1f - ease((t - 1.86f) / 0.32f))
                val bank = w(t, 0.75f); val up = w(t, 1.5f)
                p.rot = 8f * bank * hold * on
                p.lean = (22f + 3f * up) * hold * on
                p.head = -14f * hold * on
                p.nSa = (78f + 12f * bank) * hold * on
                p.nEb = 6f * hold * on
                p.fSa = (78f - 12f * bank) * hold * on
                p.fEb = 6f * hold * on
                p.nHa = (-8f + 4f * bank) * hold * on
                p.fHa = (24f - 4f * bank) * hold * on
                p.nKb = (8f + 6f * up) * hold * on
                p.fKb = (34f - 6f * up) * hold * on
                p.lift = (10f + 4f * up) * hold * on
                p.dx = (6f * bank) * hold * on
            }
            SAnim.PLUCK -> { // قطف من غصن عالٍ: الجسم يرتفع على الأطراف وذراع تمتد عالياً وتشدّ الثمرة للأسفل، والذراع الأخرى تلتقط بالتناوب ثم تنزل نحو السلة
                val on = ease(t / 0.22f) * (1f - ease((t - 2.42f) / 0.34f))
                val v = w(t, 1.1f)
                val rN = max(0f, v); val dN = max(0f, -v)
                val rF = dN; val dF = rN
                val up = max(rN, rF)
                p.lean = (-8f * rN + 11f * dN) * on
                p.head = (-17f * rN + 17f * dN) * on
                p.nSa = (96f + 74f * rN - 44f * dN) * on; p.nEb = (20f + 10f * rN + 46f * dN) * on
                p.fSa = (96f + 74f * rF - 44f * dF) * on; p.fEb = (20f + 10f * rF + 46f * dF) * on
                p.nHa = 5f * on; p.fHa = -5f * on
                p.nKb = (4f + 10f * up) * on; p.fKb = (4f + 10f * up) * on
                p.lift = 2.4f * up * on
            }
            SAnim.CARVE -> { // نحت الخشب: انحناء خفيف والرأس مطرق، يد تثبّت القطعة أمام الصدر والأخرى تدفع السكين بعيداً بلمسات قصيرة سريعة
                val on = ease(t / 0.24f) * (1f - ease((t - 2.26f) / 0.34f))
                val hold = ease((t - 0.06f) / 0.24f) * (1f - ease((t - 2.00f) / 0.28f))
                val push = max(0f, w(t, 1.8f)); val ret = max(0f, -w(t, 1.8f))
                p.lean = (15f + 3f * push) * hold * on
                p.head = (17f + 2f * push) * hold * on
                p.nSa = (30f + 9f * push) * hold * on; p.nEb = (84f - 34f * push + 10f * ret) * hold * on
                p.fSa = 40f * hold * on; p.fEb = (78f - 8f * push) * hold * on
                p.nHa = 6f * hold * on; p.fHa = -6f * hold * on
                p.nKb = 13f * hold * on; p.fKb = 11f * hold * on
                p.dx = 0.8f * push * hold * on
            }
            SAnim.STOKE -> { // إشعال النار: قرفصاء منخفضة أمام الموقد، اليدان تدفعان عصا طويلة إلى الأمام وتشدّانها بطعنات سريعة والجذع يتأرجح
                val on = ease(t / 0.22f) * (1f - ease((t - 2.14f) / 0.32f))
                val jab = w(t, 1.5f); val jab2 = w(t, 1.5f, 0.1f)
                p.lean = (25f + 5f * jab) * on
                p.head = (-13f + 3f * jab) * on
                p.nSa = (68f + 10f * jab) * on; p.nEb = (42f - 24f * jab) * on
                p.fSa = (76f + 10f * jab2) * on; p.fEb = (38f - 20f * jab2) * on
                p.nHa = 36f * on; p.fHa = 32f * on
                p.nKb = (58f + 4f * jab) * on; p.fKb = 56f * on
                p.dx = 1.8f * jab * on; p.rot = 1.5f * jab * on
            }
            SAnim.SKETCH -> { // رسم على جدار: ذراع ممدودة أماماً ترسم أقواساً سريعة صعوداً وهبوطاً واليد الأخرى تحمل اللوحة عند الخصر، ثم يتراجع خطوة ويميل برأسه يتفحّص
                val on = ease(t / 0.20f) * (1f - ease((t - 2.30f) / 0.34f))
                val draw = w(t, 1.4f)
                val back = ease((t - 1.72f) / 0.26f) * (1f - ease((t - 2.16f) / 0.20f))
                val act = (1f - 0.55f * back)
                p.lean = (6f - 13f * back) * on
                p.head = (-4f + 9f * draw + 6f * back) * on
                p.nSa = (96f + 26f * draw) * act * on; p.nEb = (30f + 20f * draw) * act * on
                p.fSa = (26f + 12f * back) * on; p.fEb = (84f - 10f * back) * on
                p.nHa = (5f - 8f * back) * on; p.fHa = (-5f - 12f * back) * on
                p.nKb = 8f * on; p.fKb = (8f + 8f * back) * on
                p.dx = -1.8f * back * on
            }
            SAnim.SCOUT -> { // استطلاع بمنظار: يد ترفع المنظار إلى العين والأخرى تسنده أماماً، والجسم يمسح الأفق ببطء يميناً ويساراً ثم يخفض المنظار ويميل متفحّصاً
                val on = ease(t / 0.24f) * (1f - ease((t - 2.44f) / 0.34f))
                val hold = ease((t - 0.08f) / 0.28f) * (1f - ease((t - 2.10f) / 0.30f))
                val scan = w(t, 0.40f)
                p.lean = (6f + 3f * scan) * hold * on
                p.head = (-4f + 10f * scan) * hold * on
                p.rot = 2.4f * scan * hold * on
                p.nSa = (100f + 6f * scan) * hold * on; p.nEb = 128f * hold * on
                p.fSa = (72f + 8f * scan) * hold * on; p.fEb = 50f * hold * on
                p.nHa = 6f * hold * on; p.fHa = -6f * hold * on
                p.nKb = 6f * hold * on; p.fKb = 6f * hold * on
                p.dx = 2.6f * scan * hold * on
            }
            SAnim.CONDUCT -> { // قيادة أوركسترا: الذراع القريبة عالية تكتسح أقواساً واسعة والبعيدة ترسم نبضة أخفض، والركبتان تنبضان مع الإيقاع
                val on = ease(t / 0.24f) * (1f - ease((t - 2.42f) / 0.34f))
                val hold = ease((t - 0.06f) / 0.26f) * (1f - ease((t - 2.12f) / 0.28f))
                val sw = w(t, 1.0f); val sw2 = w(t, 2.0f, 0.25f)
                p.lean = (4f + 6f * sw) * hold * on
                p.rot = 3f * sw * hold * on
                p.head = (-6f + 5f * sw2) * hold * on
                p.nSa = (122f + 34f * sw) * hold * on; p.nEb = (40f + 26f * sw2) * hold * on
                p.fSa = (72f + 24f * sw2) * hold * on; p.fEb = (68f - 20f * sw) * hold * on
                p.nHa = 5f * hold * on; p.fHa = -5f * hold * on
                p.nKb = (8f + 7f * max(0f, sw2)) * hold * on; p.fKb = (8f + 7f * max(0f, -sw2)) * hold * on
                p.lift = 1.6f * abs(sw2) * hold * on
            }
            SAnim.PUMP -> { // منفاخ دراجة: انحناء أماماً واليدان تمسكان المقبض وتضغطان للأسفل مع ثني الركبتين ثم ترتفعان
                val on = ease(t / 0.22f) * (1f - ease((t - 2.10f) / 0.34f))
                val dn = w(t, 1.4f)
                val push = max(0f, dn); val rise = max(0f, -dn)
                p.lean = (22f + 14f * push - 8f * rise) * on
                p.head = (12f + 7f * push) * on
                p.nSa = (48f + 24f * push - 14f * rise) * on; p.nEb = (54f - 26f * push + 18f * rise) * on
                p.fSa = (48f + 24f * push - 14f * rise) * on; p.fEb = (54f - 26f * push + 18f * rise) * on
                p.nHa = 14f * on; p.fHa = 12f * on
                p.nKb = (16f + 30f * push) * on; p.fKb = (16f + 30f * push) * on
                p.dx = 0.8f * push * on
            }
            SAnim.POTTERY -> { // خزّاف على الدولاب: جلوس منخفض وانحناء واليدان تحيطان بالطينة وتتشكلان ببطء مع دورانها
                val on = ease(t / 0.24f) * (1f - ease((t - 2.20f) / 0.34f))
                val sp = w(t, 1.6f); val sp2 = w(t, 1.6f, 0.25f); val slow = w(t, 0.5f)
                p.lean = (30f + 3f * slow) * on
                p.head = (18f + 2f * slow) * on
                p.nSa = (66f + 6f * sp) * on; p.nEb = (50f + 10f * sp2) * on
                p.fSa = (66f + 6f * sp2) * on; p.fEb = (50f - 10f * sp) * on
                p.nHa = (58f + 2f * slow) * on; p.fHa = 56f * on
                p.nKb = (72f + 2f * slow) * on; p.fKb = 70f * on
                p.dx = 1.2f * slow * on
            }
            SAnim.TAICHI -> { // دفع تايتشي: حركة بطيئة متدفقة، الذراعان تدفعان أماماً ثم تنسحبان إلى الصدر والوزن يتنقل بركبتين لينتين
                val on = ease(t / 0.28f) * (1f - ease((t - 2.24f) / 0.36f))
                val fl = w(t, 0.45f)
                val fwd = max(0f, fl); val back = max(0f, -fl)
                p.lean = (4f + 9f * fwd - 7f * back) * on
                p.head = (-4f - 4f * fwd) * on
                p.rot = 3f * fl * on
                p.nSa = (56f + 46f * fwd - 22f * back) * on; p.nEb = (74f - 46f * fwd + 28f * back) * on
                p.fSa = (56f + 46f * fwd - 22f * back) * on; p.fEb = (74f - 54f * fwd + 30f * back) * on
                p.nHa = (10f + 8f * fwd - 6f * back) * on; p.fHa = (10f + 8f * fwd - 6f * back) * on
                p.nKb = (20f + 8f * fwd) * on; p.fKb = (20f + 8f * fwd) * on
                p.dx = 3.2f * fl * on
            }
            SAnim.KITE -> { // تطيير طائرة ورقية: اليدان مرفوعتان أماماً تمسكان الخيط والجسم يميل للخلف ويشدّ الخيط في موجات
                val on = ease(t / 0.24f) * (1f - ease((t - 2.18f) / 0.34f))
                val tug = w(t, 0.9f); val pull = max(0f, tug); val slack = max(0f, -tug)
                p.lean = (-14f - 6f * pull + 5f * slack) * on
                p.head = (-14f - 3f * pull) * on
                p.nSa = (128f + 14f * pull - 10f * slack) * on; p.nEb = (26f - 14f * pull + 10f * slack) * on
                p.fSa = (118f + 14f * pull - 10f * slack) * on; p.fEb = (34f - 14f * pull + 10f * slack) * on
                p.nHa = (14f - 8f * pull) * on; p.fHa = (-10f - 6f * pull) * on
                p.nKb = (10f + 8f * pull) * on; p.fKb = (12f + 6f * pull) * on
                p.dx = -1.6f * pull * on
            }
            SAnim.SQUEEGEE -> { // مسح الزجاج: ذراع ممدودة عالياً تمسح ضربة طويلة للأسفل والجسم ينزل على الركبتين ثم يعود على أطراف القدمين
                val on = ease(t / 0.22f) * (1f - ease((t - 2.18f) / 0.34f))
                val s = w(t, 0.85f)
                val up = max(0f, s); val down = max(0f, -s)
                p.lean = (6f + 6f * up - 9f * down) * on
                p.head = (-10f + 10f * down) * on
                p.nSa = (150f - 52f * down + 10f * up) * on; p.nEb = (18f + 26f * down) * on
                p.fSa = (14f + 8f * down) * on; p.fEb = (22f - 6f * down) * on
                p.nHa = 6f * down * on; p.fHa = -6f * on
                p.nKb = (6f + 22f * down) * on; p.fKb = (6f + 22f * down) * on
                p.lift = 2.2f * up * on
            }
            SAnim.STACK -> { // رفع صناديق: انحناء عميق مع ثني الركبتين لالتقاط الصندوق ثم انتصاب ورفع الذراعين عالياً لوضعه على رفّ ثم النزول من جديد
                val on = ease(t / 0.24f) * (1f - ease((t - 2.24f) / 0.34f))
                val c = w(t, 0.446f)
                val bend = max(0f, -c); val high = max(0f, c)
                p.lean = (42f * bend - 5f * high) * on
                p.head = (16f * bend - 10f * high) * on
                p.nSa = (52f - 3f * bend + 116f * high) * on; p.nEb = (18f + 30f * bend) * on
                p.fSa = (52f - 3f * bend + 116f * high) * on; p.fEb = (18f + 30f * bend) * on
                p.nHa = 34f * bend * on; p.fHa = 30f * bend * on
                p.nKb = (10f + 64f * bend) * on; p.fKb = (10f + 60f * bend) * on
                p.lift = 1.4f * high * on
            }
            SAnim.VIOLIN -> { // عزف الكمان: الذراع القريبة تمسك عنق الكمان أمام الكتف والبعيدة تسحب القوس ذهاباً وإياباً والرأس يميل عليه
                val on = ease(t / 0.24f) * (1f - ease((t - 2.26f) / 0.34f))
                val hold = ease((t - 0.06f) / 0.26f) * (1f - ease((t - 2.02f) / 0.30f))
                val bow = w(t, 1.5f)
                p.lean = (-3f + 3f * bow) * hold * on
                p.head = (14f + 3f * bow) * hold * on
                p.rot = 2f * bow * hold * on
                p.nSa = (80f - 6f * bow) * hold * on; p.nEb = (70f + 8f * bow) * hold * on
                p.fSa = (58f + 36f * bow) * hold * on; p.fEb = (92f + 34f * bow) * hold * on
                p.nHa = 6f * hold * on; p.fHa = -6f * hold * on
                p.nKb = (8f + 5f * max(0f, bow)) * hold * on; p.fKb = (8f + 5f * max(0f, -bow)) * hold * on
            }
            SAnim.FENCE -> { // مبارزة: وقفة طويلة بقدم أمامية وركبة مثنية، الذراع القريبة تشير بالسيف والبعيدة مرفوعة خلفاً، ثم صدّ واندفاع
                val on = ease(t / 0.20f) * (1f - ease((t - 2.04f) / 0.34f))
                val hold = ease((t - 0.04f) / 0.24f) * (1f - ease((t - 1.80f) / 0.30f))
                val s = w(t, 0.85f)
                val thrust = max(0f, s); val parry = max(0f, -s)
                p.lean = (10f + 8f * thrust - 4f * parry) * hold * on
                p.head = (-4f - 3f * thrust) * hold * on
                p.nSa = (88f + 8f * thrust + 34f * parry) * hold * on; p.nEb = (8f - 4f * thrust + 52f * parry) * hold * on
                p.fSa = (-52f - 10f * thrust) * hold * on; p.fEb = (28f + 8f * thrust) * hold * on
                p.nHa = (34f + 8f * thrust) * hold * on; p.fHa = (-30f - 6f * thrust) * hold * on
                p.nKb = (44f + 10f * thrust) * hold * on; p.fKb = 10f * hold * on
                p.dx = (4f + 5f * thrust) * hold * on
            }
            SAnim.WELD -> { // لحام: جثوم منخفض وانحناء أماماً، يد تمسك اللهب قريباً من الأرض والأخرى تسند فوقها، وارتجافة سريعة مع شرر
                val on = ease(t / 0.22f) * (1f - ease((t - 2.24f) / 0.34f))
                val hold = ease((t - 0.06f) / 0.26f) * (1f - ease((t - 2.00f) / 0.28f))
                val jit = w(t, 7.0f); val jit2 = w(t, 5.5f, 0.2f)
                p.lean = (42f + 2f * jit2) * hold * on
                p.head = (20f + 2f * jit) * hold * on
                p.nSa = (46f + 4f * jit) * hold * on; p.nEb = (22f + 4f * jit2) * hold * on
                p.fSa = (68f + 3f * jit2) * hold * on; p.fEb = (62f + 4f * jit) * hold * on
                p.nHa = 44f * hold * on; p.fHa = 38f * hold * on
                p.nKb = (60f + 2f * jit2) * hold * on; p.fKb = 56f * hold * on
                p.dx = 0.6f * jit * hold * on
            }
            SAnim.FLAMENCO -> { // رقص فلامنكو: جسم منتصب وفخور، ذراع مقوّسة فوق الرأس وأخرى جانبية، والقدمان تدقّان الأرض بالتناوب مع التفاف
                val on = ease(t / 0.24f) * (1f - ease((t - 2.44f) / 0.34f))
                val hold = ease((t - 0.06f) / 0.26f) * (1f - ease((t - 2.14f) / 0.30f))
                val step = w(t, 1.8f); val sway = w(t, 0.9f); val armS = w(t, 0.9f, 0.25f)
                p.lean = (-5f + 4f * sway) * hold * on
                p.head = (-8f + 4f * sway) * hold * on
                p.rot = 7f * sway * hold * on
                p.nSa = (142f + 14f * armS) * hold * on; p.nEb = (66f + 18f * armS) * hold * on
                p.fSa = (44f + 20f * armS) * hold * on; p.fEb = (96f - 14f * armS) * hold * on
                p.nHa = (6f + 26f * max(0f, step)) * hold * on; p.fHa = (6f + 26f * max(0f, -step)) * hold * on
                p.nKb = (10f + 40f * max(0f, -step)) * hold * on; p.fKb = (10f + 40f * max(0f, step)) * hold * on
                p.lift = 1.8f * abs(step) * hold * on
            }
            SAnim.DRUM -> { // قرع الطبلة: وقوف بركبتين تنبضان، الذراعان ترفعان فوق الطبلة وتضربان بالتناوب والرأس يهتز مع الإيقاع
                val on = ease(t / 0.22f) * (1f - ease((t - 2.24f) / 0.34f))
                val hold = ease((t - 0.06f) / 0.24f) * (1f - ease((t - 2.00f) / 0.28f))
                val hit = w(t, 2.2f); val hit2 = w(t, 2.2f, 0.5f); val nod = w(t, 1.1f)
                p.lean = (10f + 4f * nod) * hold * on
                p.head = (7f + 5f * nod) * hold * on
                p.nSa = (76f + 14f * hit) * hold * on; p.nEb = (72f - 30f * hit) * hold * on
                p.fSa = (76f + 14f * hit2) * hold * on; p.fEb = (72f - 30f * hit2) * hold * on
                p.nHa = 8f * hold * on; p.fHa = -8f * hold * on
                p.nKb = (16f + 10f * abs(nod)) * hold * on; p.fKb = (16f + 10f * abs(nod)) * hold * on
                p.lift = 1.2f * abs(nod) * hold * on
            }
            SAnim.PADDLE -> { // تجديف بالمجذاف: ركبتان مثنيتان وجسم مائل، اليدان تمسكان عموداً واحداً تدفعانه أماماً في الماء ثم تسحبانه إلى الخصر والجسم يلتوي
                val on = ease(t / 0.24f) * (1f - ease((t - 2.24f) / 0.34f))
                val hold = ease((t - 0.06f) / 0.26f) * (1f - ease((t - 2.00f) / 0.28f))
                val st = w(t, 0.8f)
                val dip = max(0f, st); val pull = max(0f, -st)
                p.lean = (14f + 9f * dip - 6f * pull) * hold * on
                p.head = (-4f + 5f * pull) * hold * on
                p.rot = (16f * pull - 8f * dip) * hold * on
                p.nSa = (74f + 38f * dip - 60f * pull) * hold * on; p.nEb = (22f - 8f * dip + 36f * pull) * hold * on
                p.fSa = (34f + 38f * dip - 44f * pull) * hold * on; p.fEb = (34f - 10f * dip + 38f * pull) * hold * on
                p.nHa = (12f + 10f * dip - 8f * pull) * hold * on; p.fHa = (-8f - 8f * pull) * hold * on
                p.nKb = (26f + 12f * dip) * hold * on; p.fKb = (22f + 10f * pull) * hold * on
                p.dx = 1.6f * st * hold * on
            }
            SAnim.JAVELIN -> { // رمي الرمح: اندفاع بخطوة واسعة، الذراع البعيدة تسحب الرمح خلف الرأس والجسم يلتوي، ثم رمية أمامية بمدّ كامل وذراع متابعة منخفضة
                val on = ease(t / 0.20f) * (1f - ease((t - 2.04f) / 0.34f))
                val back = ease((t - 0.08f) / 0.34f) * (1f - ease((t - 0.88f) / 0.10f))
                val thr = ease((t - 0.88f) / 0.10f) * (1f - ease((t - 1.16f) / 0.22f))
                val rest = ease((t - 1.22f) / 0.26f) * (1f - ease((t - 1.96f) / 0.30f))
                p.lean = (-16f * back + 26f * thr + 6f * rest) * on
                p.head = (4f * back - 8f * thr) * on
                p.rot = (-16f * back + 22f * thr + 4f * rest) * on
                p.fSa = (170f * back + 62f * thr + 16f * rest) * on; p.fEb = (22f * back - 2f * thr + 14f * rest) * on
                p.nSa = (88f * back + 24f * thr + 12f * rest) * on; p.nEb = (8f * back + 12f * thr + 16f * rest) * on
                p.nHa = (-16f * back + 34f * thr + 10f * rest) * on; p.nKb = (16f + 16f * back + 24f * thr) * on
                p.fHa = (22f * back - 22f * thr) * on; p.fKb = (12f + 18f * back + 8f * thr) * on
                p.dx = (3f * thr + 2f * rest) * on
            }
            SAnim.HARP -> { // عزف القيثارة: وقوف منتصب يميل قليلاً للخلف والرأس مائل، الذراعان أماماً عالياً والأصابع تنتقل بين الأوتار بالتناوب والجسم يتمايل بلطف
                val on = ease(t / 0.24f) * (1f - ease((t - 2.26f) / 0.34f))
                val hold = ease((t - 0.06f) / 0.26f) * (1f - ease((t - 2.02f) / 0.30f))
                val h1 = w(t, 2.4f); val h2 = w(t, 2.4f, 0.5f); val sway = w(t, 0.7f)
                p.lean = (-4f + 3f * sway) * hold * on
                p.head = (10f + 3f * sway) * hold * on
                p.rot = 5f * sway * hold * on
                p.nSa = (70f + 9f * h1) * hold * on; p.nEb = (62f - 28f * h1) * hold * on
                p.fSa = (78f + 9f * h2) * hold * on; p.fEb = (54f - 28f * h2) * hold * on
                p.nHa = 4f * hold * on; p.fHa = -4f * hold * on
                p.nKb = (10f + 6f * abs(sway)) * hold * on; p.fKb = (10f + 6f * abs(sway)) * hold * on
                p.lift = 0.6f * abs(sway) * hold * on
            }
            SAnim.MILK -> { // حلب البقرة: جالس على مقعد منخفض يميل أماماً والركبتان مرتفعتان واليدان قرب الركبتين تعصران بالتناوب مع ميل الجذع
                val on = ease(t / 0.24f) * (1f - ease((t - 2.24f) / 0.34f))
                val hold = ease((t - 0.06f) / 0.26f) * (1f - ease((t - 2.00f) / 0.30f))
                val sq = w(t, 1.6f); val sq2 = w(t, 1.6f, 0.5f); val rock = w(t, 0.8f)
                p.rot = (-16f + 2f * rock) * hold * on
                p.lean = (20f + 4f * rock) * hold * on
                p.head = (12f + 2f * sq) * hold * on
                p.nSa = (58f + 8f * sq) * hold * on; p.nEb = (30f + 22f * sq) * hold * on
                p.fSa = (58f + 8f * sq2) * hold * on; p.fEb = (30f + 22f * sq2) * hold * on
                p.nHa = 70f * hold * on; p.fHa = 64f * hold * on
                p.nKb = (70f + 3f * rock) * hold * on; p.fKb = (66f + 3f * rock) * hold * on
                p.dx = 0.8f * rock * hold * on
            }
            SAnim.SKI -> { // تزلج بالعصي: جثوم أمامي، العصوان تدفعان بالتناوب إلى الخلف والجسم يميل مع الانعطاف وركبتان ممتصّتان
                val on = ease(t / 0.24f) * (1f - ease((t - 2.44f) / 0.34f))
                val hold = ease((t - 0.06f) / 0.26f) * (1f - ease((t - 2.14f) / 0.30f))
                val bank = w(t, 0.9f); val push = w(t, 1.8f)
                val pN = max(0f, push); val pF = max(0f, -push)
                p.lean = (30f + 6f * bank) * hold * on
                p.head = -18f * hold * on
                p.rot = 8f * bank * hold * on
                p.nSa = (58f - 34f * pN) * hold * on; p.nEb = (14f + 18f * pN) * hold * on
                p.fSa = (58f - 34f * pF) * hold * on; p.fEb = (14f + 18f * pF) * hold * on
                p.nHa = 12f * hold * on; p.fHa = -8f * hold * on
                p.nKb = (46f + 10f * pN) * hold * on; p.fKb = (46f + 10f * pF) * hold * on
                p.dx = 4f * bank * hold * on
                p.lift = 1.0f * abs(bank) * hold * on
            }
            SAnim.TRUMPET -> { // عزف البوق: واقف بظهر مائل للخلف وقامة عالية، يد عند الفم والأخرى على الصمامات تهتز، وركبتان ترفعان بالتناوب مع اللحن
                val on = ease(t / 0.24f) * (1f - ease((t - 2.24f) / 0.34f))
                val hold = ease((t - 0.06f) / 0.26f) * (1f - ease((t - 2.00f) / 0.30f))
                val beat = w(t, 1.0f); val pump = w(t, 2.0f)
                p.lean = (-5f + 3f * beat) * hold * on
                p.head = (-10f - 3f * pump) * hold * on
                p.nSa = (62f + 4f * pump) * hold * on; p.nEb = (122f + 6f * pump) * hold * on
                p.fSa = (78f + 5f * pump) * hold * on; p.fEb = (52f - 12f * pump) * hold * on
                p.nHa = (10f + 14f * max(0f, pump)) * hold * on; p.nKb = (12f + 26f * max(0f, pump)) * hold * on
                p.fHa = (10f + 14f * max(0f, -pump)) * hold * on; p.fKb = (12f + 26f * max(0f, -pump)) * hold * on
                p.lift = 1.2f * abs(beat) * hold * on
            }
            SAnim.SHEAR -> { // جزّ الصوف: انحناء أمامي، الذراعان تنفتحان وتنغلقان أماماً كالمقصّ، وخطوات جانبية قصيرة والركبتان مثنيتان
                val on = ease(t / 0.24f) * (1f - ease((t - 2.24f) / 0.34f))
                val hold = ease((t - 0.06f) / 0.26f) * (1f - ease((t - 2.00f) / 0.30f))
                val snip = w(t, 2.2f); val step = w(t, 0.7f)
                p.lean = (34f + 4f * snip) * hold * on
                p.head = 10f * hold * on
                p.nSa = (50f + 18f * snip) * hold * on; p.nEb = (28f - 12f * snip) * hold * on
                p.fSa = (50f - 18f * snip) * hold * on; p.fEb = (28f + 12f * snip) * hold * on
                p.nHa = (6f + 16f * max(0f, step)) * hold * on; p.fHa = (6f + 16f * max(0f, -step)) * hold * on
                p.nKb = (30f + 4f * abs(step)) * hold * on; p.fKb = (30f + 4f * abs(step)) * hold * on
                p.dx = 3f * step * hold * on
                p.lift = 1.2f * abs(step) * hold * on
            }
            else -> {} // مكتبة الحركات تُحسب قبل when
        }
    }

    private fun walk(t: Float, hz: Float, legAmp: Float, kneeAmp: Float, armK: Float, p: SPose) {
        val ph = w(t, hz)
        val ph2 = w(t, hz, 0.25f)
        p.nHa = legAmp * ph; p.fHa = -legAmp * ph
        // كل ركبة تنثني في نصف دورة الساق الأخرى: خطوة متعاقبة لا قفزة مزدوجة
        p.nKb = kneeAmp * max(0f, sin((t * hz + 0.25f) * TAU))
        p.fKb = kneeAmp * max(0f, sin((t * hz + 0.75f) * TAU))
        p.nSa = -legAmp * 0.8f * ph * armK; p.fSa = legAmp * 0.8f * ph * armK
        p.nEb = 20f + 14f * max(0f, ph2); p.fEb = 20f + 14f * max(0f, -ph2)
        p.lean = 4f; p.lift = 0f
    }
}
