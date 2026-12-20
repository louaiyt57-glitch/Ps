package com.pixelpet.app

import java.io.File
import org.junit.Test

/** يرسم 8 لقطات متتابعة لكل مشهد جديد في ملف SVG واحد للمعاينة. */
class SceneSheetTest {
    private val cw = 600f
    private val ch = 210f
    private val sc = 0.55f

    private fun draw(sb: StringBuilder, a: StickActor, ox: Float, oy: Float, xy: FloatArray) {
        StickSolve.solve(a.pose, xy)
        val flip = if (a.facingVis < 0f) -1f else 1f
        fun px(k: Int) = ox + a.x * sc + xy[2 * k] * sc * flip
        fun py(k: Int) = oy + xy[2 * k + 1] * sc
        fun seg(p: Int, q: Int, w: Float, col: String) =
            sb.append("<line x1='${px(p)}' y1='${py(p)}' x2='${px(q)}' y2='${py(q)}' stroke='$col' stroke-width='$w' stroke-linecap='round'/>")
        val far = "#6E7688"; val near = "#E8EAF0"
        listOf(StickSolve.SH to StickSolve.ELB_F, StickSolve.ELB_F to StickSolve.HND_F,
            StickSolve.HIP to StickSolve.KNE_F, StickSolve.KNE_F to StickSolve.FOT_F)
            .forEach { (p, q) -> seg(p, q, 3f, far) }
        seg(StickSolve.HIP, StickSolve.NECKP, 5f, near)
        listOf(StickSolve.SH to StickSolve.ELB_N, StickSolve.ELB_N to StickSolve.HND_N,
            StickSolve.HIP to StickSolve.KNE_N, StickSolve.KNE_N to StickSolve.FOT_N)
            .forEach { (p, q) -> seg(p, q, 4.5f, near) }
        sb.append("<circle cx='${px(StickSolve.HEAD)}' cy='${py(StickSolve.HEAD)}' r='${StickSolve.HEAD_R * sc}' fill='#F2F4F8'/>")
    }

    private fun sheet(k: Int, out: File) {
        val d = StickDirector(density = 2f, screenW = 1080)
        d.auto = false
        d.playScene(k)
        val times = listOf(0.6f, 1.4f, 2.2f, 3.0f, 4.0f, 5.2f, 6.6f, 7.8f)
        val cols = 2
        val rows = (times.size + cols - 1) / cols
        val sb = StringBuilder()
        sb.append("<svg xmlns='http://www.w3.org/2000/svg' width='100%' viewBox='0 0 ${(cw * cols).toInt()} ${(ch * rows).toInt()}'>")
        sb.append("<rect width='100%' height='100%' fill='#1E1E24'/>")
        val xy = FloatArray(StickSolve.N * 2)
        var t = 0f
        times.forEachIndexed { i, target ->
            while (t < target) { d.update(1f / 60f); t += 1f / 60f }
            val ox = cw * (i % cols); val oy = ch * (i / cols) + ch - 26f
            sb.append("<line x1='$ox' y1='$oy' x2='${ox + cw}' y2='$oy' stroke='#333845' stroke-width='2'/>")
            for (a in d.actors) draw(sb, a, ox, oy, xy)
            sb.append("<text x='${ox + 6}' y='${oy - ch + 18}' fill='#7E879A' font-size='11'>scene $k t=${"%.1f".format(target)}</text>")
        }
        sb.append("</svg>")
        out.parentFile?.mkdirs()
        out.writeText(sb.toString())
    }

    @Test
    fun renderNewSceneSheets() {
        val dir = File("build/preview/scenes")
        for (k in listOf(31, 33, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 55, 56, 57, 58, 59, 60, 61, 62, 63, 64, 65, 66, 67, 68, 69, 70, 71, 72, 73, 74, 75, 76, 77, 78, 79, 80, 81, 82, 83, 84, 85, 86, 87, 88, 89, 90, 91, 92, 93, 94, 95, 96)) sheet(k, File(dir, "scene$k.svg"))
        println("SCENES " + dir.absolutePath)
    }
}
