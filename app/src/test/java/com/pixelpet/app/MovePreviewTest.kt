package com.pixelpet.app

import java.io.File
import org.junit.Test

/**
 * معاينة PNG للحركات الجديدة (القسم 13): يرسم لكل حركة 6 لقطات في ملف SVG
 * ثم يُحوَّل إلى PNG بأمر خارجي. يقرأ من JVM فقط بلا أندرويد.
 */
class MovePreviewTest {
    private fun sheet(anim: SAnim, dur: Float, out: File) {
        val times = listOf(0.08f, 0.22f, 0.40f, 0.58f, 0.76f, 0.92f).map { it * dur }
        val cw = 150f; val ch = 220f
        val sb = StringBuilder()
        sb.append("<svg xmlns='http://www.w3.org/2000/svg' width='${(cw * times.size).toInt()}' height='${ch.toInt()}'><rect width='100%' height='100%' fill='#1E1E24'/>")
        val p = SPose()
        val xy = FloatArray(StickSolve.N * 2)
        times.forEachIndexed { i, t ->
            p.reset(); StickAnims.apply(anim, t, p); StickSolve.solve(p, xy)
            val ox = cw * i + cw / 2f
            val oy = ch - 18f
            fun px(k: Int) = ox + xy[2 * k] * 1.55f
            fun py(k: Int) = oy + xy[2 * k + 1] * 1.55f
            fun seg(a: Int, b: Int, w: Float) {
                sb.append("<line x1='${px(a)}' y1='${py(a)}' x2='${px(b)}' y2='${py(b)}' stroke='#E8EAF0' stroke-width='$w' stroke-linecap='round'/>")
            }
            val far = "#8A93A6"
            sb.append("<line x1='${ox - 55}' y1='$oy' x2='${ox + 55}' y2='$oy' stroke='#3A3F4B' stroke-width='2'/>")
            // الذراع البعيدة
            listOf(StickSolve.SH to StickSolve.ELB_F, StickSolve.ELB_F to StickSolve.HND_F).forEach { (a, b) ->
                sb.append("<line x1='${px(a)}' y1='${py(a)}' x2='${px(b)}' y2='${py(b)}' stroke='$far' stroke-width='6' stroke-linecap='round'/>")
            }
            listOf(StickSolve.HIP to StickSolve.KNE_F, StickSolve.KNE_F to StickSolve.FOT_F).forEach { (a, b) ->
                sb.append("<line x1='${px(a)}' y1='${py(a)}' x2='${px(b)}' y2='${py(b)}' stroke='$far' stroke-width='6' stroke-linecap='round'/>")
            }
            seg(StickSolve.HIP, StickSolve.NECKP, 10f)
            listOf(StickSolve.SH to StickSolve.ELB_N, StickSolve.ELB_N to StickSolve.HND_N,
                StickSolve.HIP to StickSolve.KNE_N, StickSolve.KNE_N to StickSolve.FOT_N)
                .forEach { (a, b) -> seg(a, b, 9f) }
            sb.append("<circle cx='${px(StickSolve.HEAD)}' cy='${py(StickSolve.HEAD)}' r='${StickSolve.HEAD_R * 1.55f}' fill='#F2F4F8'/>")
            sb.append("<text x='${ox - 60f}' y='18' fill='#7E879A' font-size='11'>${anim.name} t=${"%.2f".format(t)}</text>")
        }
        sb.append("</svg>")
        out.parentFile?.mkdirs()
        out.writeText(sb.toString())
    }

    @Test
    fun renderNewMoveSheets() {
        val dir = File("build/preview/moves")
        val durs = mapOf(
            SAnim.LEAP to 2.2f, SAnim.HOPSCOTCH to 2.2f, SAnim.TWIST to 2.2f,
            SAnim.STUMBLE to 2.2f, SAnim.SHOO to 2.2f, SAnim.LIMBO to 2.2f,
            SAnim.SWIM to 2.2f, SAnim.WADE to 2.2f, SAnim.HULA to 2.2f,
            SAnim.LIMP to 2.2f, SAnim.WINDMILL to 2.2f, SAnim.SKATE to 2.2f,
            SAnim.CHOP to 2.2f, SAnim.SWEEP to 2.2f, SAnim.PITCH to 2.2f,
            SAnim.PACE to 2.4f, SAnim.FLINCH to 2.2f, SAnim.SITUP to 2.4f,
            SAnim.ROW to 2.2f, SAnim.BOWL to 2.2f, SAnim.HAMMER to 2.2f,
            SAnim.PANT to 2.2f, SAnim.HOOK to 2.2f, SAnim.CARRY to 2.2f,
            SAnim.GOLF to 2.2f, SAnim.SERVE to 2.3f, SAnim.DIVE to 2.2f,
            SAnim.SHOVEL to 2.2f, SAnim.BALANCE to 2.3f, SAnim.YAWN to 2.2f,
            SAnim.SAW to 2.2f, SAnim.CHURN to 2.2f, SAnim.SNOWBALL to 2.2f,
            SAnim.TIGHTROPE to 2.4f, SAnim.FAN to 2.2f, SAnim.DRIBBLE to 2.2f,
            SAnim.JUGGLE to 2.3f, SAnim.GALLOP to 2.2f, SAnim.DRAG to 2.4f,
            SAnim.TUCK to 2.2f, SAnim.PAINT to 2.2f, SAnim.BRAKE to 2.2f,
            SAnim.SOW to 2.2f, SAnim.CHISEL to 2.2f, SAnim.SCOOP to 2.2f,
            SAnim.FLAP to 2.2f, SAnim.MOP to 2.2f, SAnim.STIR to 2.2f,
            SAnim.KNEAD to 2.2f, SAnim.SHARPEN to 2.2f, SAnim.SPRAY to 2.2f,
            SAnim.PLANT to 2.3f, SAnim.VOLLEY to 2.3f, SAnim.CRANK to 2.2f,
            SAnim.SHIELD to 2.4f, SAnim.HOE to 2.6f, SAnim.SWAT to 2.3f,
            SAnim.TAPDANCE to 2.6f, SAnim.BUNT to 2.4f, SAnim.TIE to 2.7f,
            SAnim.RAKE to 2.4f, SAnim.CAST to 2.6f, SAnim.WRING to 2.2f,
            SAnim.POUR to 2.2f, SAnim.BRUSH to 2.4f, SAnim.WHIP to 2.2f,
            SAnim.WEAVE to 2.5f, SAnim.LADDER to 2.6f, SAnim.STAKE to 2.5f,
            SAnim.POLISH to 2.4f, SAnim.HURDLE to 2.5f, SAnim.DIAL to 2.6f,
            SAnim.KNIT to 2.5f, SAnim.ARCHER to 2.5f, SAnim.BELLRING to 2.5f,
            SAnim.SIEVE to 2.4f, SAnim.SHELFWIPE to 2.5f, SAnim.GLIDE to 2.5f,
            SAnim.PLUCK to 2.8f, SAnim.CARVE to 2.6f, SAnim.STOKE to 2.5f,
            SAnim.SKETCH to 2.6f, SAnim.SCOUT to 2.8f, SAnim.CONDUCT to 2.8f,
            SAnim.PUMP to 2.6f, SAnim.POTTERY to 2.6f, SAnim.TAICHI to 2.8f,
            SAnim.KITE to 2.8f, SAnim.SQUEEGEE to 2.5f, SAnim.STACK to 2.6f,
            SAnim.VIOLIN to 2.6f, SAnim.FENCE to 2.4f, SAnim.WELD to 2.6f,
            SAnim.FLAMENCO to 2.8f, SAnim.DRUM to 2.6f, SAnim.PADDLE to 2.6f,
            SAnim.JAVELIN to 2.4f, SAnim.HARP to 2.6f, SAnim.MILK to 2.6f,
            SAnim.SKI to 2.8f, SAnim.TRUMPET to 2.6f, SAnim.SHEAR to 2.6f)
        for ((a, d) in durs) sheet(a, d, File(dir, "${a.name.lowercase()}.svg"))
        println("SHEETS " + dir.absolutePath)
    }
}
