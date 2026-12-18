package com.pixelpet.app

import kotlin.math.PI
import kotlin.math.sin

/**
 * مكتبة 150 حركة مركّبة: 30 إيماءة ذراع × 5 وقفات قدمين.
 * كل حركة تمر بمراحل ترقّب ← فعل ← تجاوز ← استقرار، فتُقرأ من الجسد وحده
 * بلا رموز ولا كلام. الحساب نقي (بلا أندرويد) ليعمل في اختبارات JVM.
 */
object StickMoves {
    const val COUNT = 150

    private class Arm(
        val name: String,
        val nSa: Float, val nEb: Float, val fSa: Float, val fEb: Float,
        val lean: Float, val head: Float
    )

    private class Leg(
        val name: String,
        val nHa: Float, val fHa: Float, val nKb: Float, val fKb: Float,
        val lift: Float, val turn: Float
    )

    /** 30 إيماءة ذراع: كل واحدة بصمة كتف/مرفق مختلفة. */
    private val ARMS = arrayOf(
        Arm("رفع", 165f, 6f, 158f, 12f, -4f, -4f),
        Arm("كنس", 95f, 8f, 25f, 14f, 3f, 4f),
        Arm("لكمة", 95f, 2f, 18f, 112f, 8f, 3f),
        Arm("صدّ", 68f, 96f, 62f, 92f, -3f, 2f),
        Arm("تلويح", 138f, 44f, 18f, 12f, -2f, -3f),
        Arm("إشارة", 108f, 0f, 12f, 58f, 2f, -2f),
        Arm("تصفيق", 74f, 82f, 78f, 80f, 1f, 0f),
        Arm("استعراض", 42f, 112f, 36f, 108f, -6f, -2f),
        Arm("رمي", 150f, 8f, 58f, 18f, 6f, 2f),
        Arm("شدّ", 62f, 74f, 56f, 70f, -12f, 5f),
        Arm("دفع", 86f, 6f, 82f, 8f, 14f, 4f),
        Arm("التفاف", 32f, 112f, 26f, 116f, 4f, 6f),
        Arm("انحناء", 22f, 44f, 18f, 42f, 34f, 0f),
        Arm("احتضان ذاتي", 54f, 106f, 50f, 100f, 8f, 6f),
        Arm("مروحة", 124f, 4f, 58f, 6f, -3f, -2f),
        Arm("أفعى", 84f, 34f, 66f, 62f, 5f, 4f),
        Arm("تحية", 104f, 118f, 10f, 12f, -3f, -4f),
        Arm("تشابك", 44f, 62f, 48f, 66f, 2f, 2f),
        Arm("امتداد", 158f, 2f, 166f, 6f, -8f, -6f),
        Arm("اندفاع", -22f, 12f, -18f, 10f, 10f, 4f),
        Arm("غرف", 44f, 22f, 36f, 16f, 18f, 5f),
        Arm("درع", 122f, 96f, 116f, 92f, -4f, 3f),
        Arm("مطرقة", 172f, 8f, 162f, 12f, -6f, -5f),
        Arm("كنس أرضي", -26f, 12f, -30f, 6f, 26f, 6f),
        Arm("تصويب", 102f, 6f, 96f, 10f, 4f, -2f),
        Arm("فتح", 92f, 2f, -88f, 4f, -2f, -3f),
        Arm("حمل", 64f, 92f, 64f, 90f, -8f, 2f),
        Arm("رمي خلفي", -38f, 22f, -34f, 16f, -14f, 6f),
        Arm("ذراعان متعاكستان", 88f, 4f, -74f, 8f, 2f, 0f),
        Arm("منكب مفتوح", 58f, 92f, -12f, 88f, 3f, 2f)
    )

    /** 5 وقفات قدمين: الأرضية الثابتة التي تُبنى عليها كل إيماءة. */
    private val LEGS = arrayOf(
        Leg("واسع", 8f, -8f, 12f, 12f, 0f, 0f),
        Leg("اندفاع", 34f, -30f, 44f, 10f, 0f, 0f),
        Leg("ركبة", 52f, -10f, 74f, 14f, 3f, 0f),
        Leg("قرفصاء", 42f, 38f, 80f, 78f, 0f, 0f),
        Leg("دوران", 10f, -6f, 22f, 18f, 2f, 360f)
    )

    /** اسم الحركة من إيماءتها ووقفتها، للعرض في الاختبارات والمعاينة. */
    fun name(index: Int): String = ARMS[index / 5].name + " " + LEGS[index % 5].name

    private fun ease(x: Float): Float { val c = x.coerceIn(0f, 1f); return c * c * (3f - 2f * c) }

    private fun armFactor(u: Float): Float = when {
        u < 0.22f -> -0.30f * ease(u / 0.22f)
        u < 0.52f -> -0.30f + 1.30f * ease((u - 0.22f) / 0.30f)
        u < 0.70f -> 1.00f + 0.08f * ease((u - 0.52f) / 0.18f)
        else -> 1.08f - 0.96f * ease((u - 0.70f) / 0.30f)
    }

    private fun legFactor(u: Float): Float = when {
        u < 0.22f -> 0.45f * ease(u / 0.22f)
        u < 0.52f -> 0.45f + 0.55f * ease((u - 0.22f) / 0.30f)
        u < 0.80f -> 1f
        else -> 1f - 0.88f * ease((u - 0.80f) / 0.20f)
    }

    fun apply(index: Int, t: Float, p: SPose) {
        val a = ARMS[index / 5]
        val l = LEGS[index % 5]
        // إيقاع متفاوت قليلاً بين الحركات حتى لا تتطابق اللقطات
        val dur = 1.0f + (index % 4) * 0.09f
        val u = ((t + (index % 7) * 0.012f) / dur).coerceIn(0f, 1f)
        val ak = armFactor(u)
        val lk = legFactor(u)
        p.nSa = a.nSa * ak; p.nEb = a.nEb * ak
        p.fSa = a.fSa * ak; p.fEb = a.fEb * ak
        p.lean = a.lean * ak + l.nHa * 0.10f * lk
        p.head = a.head * ak
        p.nHa = l.nHa * lk; p.fHa = l.fHa * lk
        p.nKb = l.nKb * lk; p.fKb = l.fKb * lk
        p.lift = l.lift * sin(PI.toFloat() * u)
        val turn = if ((index / 5) % 2 == 0) l.turn else -l.turn
        p.rot = turn * ease((u - 0.18f) / 0.55f)
    }
}
