package dev.tvsc.effects

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import dev.tvsc.core.Effects
import dev.tvsc.core.dimAlpha
import dev.tvsc.core.nightAlpha

/**
 * Dono da janela de overlay (RF-01/RF-02): camada escura (brilho) + filtro âmbar (noturno).
 * Sem tocar entrada; FLAG_NOT_TOUCHABLE/NOT_FOCUSABLE (RNF-05/privacidade).
 */
class EffectsController(
    private val context: Context,
    private val canDraw: () -> Boolean = { Settings.canDrawOverlays(context) },
) {

    /* D-14r13: a janela de overlay pertence ao PROCESSO, não à ViewModel/
       Activity. Em "sair e voltar" com o processo em cache, uma instância por
       VM deixava a janela antiga no WM e criava uma segunda (tint duplicado =
       "níveis aumentam ao voltar"; com tudo em 0% a janela vazada mantinha o
       modo noturno). Singleton por applicationContext resolve: a relaunch
       reutiliza a mesma janela (alphas reposicionados in place) e clear()
       remove de fato. */
    companion object {
        private val instances = mutableMapOf<Context, EffectsController>()

        fun instance(context: Context): EffectsController =
            instances.getOrPut(context.applicationContext) { EffectsController(context.applicationContext) }
    }

    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var root: FrameLayout? = null

    fun canDrawOverlays(): Boolean = canDraw()

    /** Aplica os efeitos efetivos; adiciona a janela se ainda não estiver no WM. */
    fun apply(e: Effects) {
        if (!canDraw()) return
        // D-12/RNF-07: nada para exibir (0% + noturno desligado) → remove a janela.
        // Antes ela permanecia no WM com alphas 0 (janela translúcida persistente).
        if (e.dimAlpha <= 0f && e.nightAlpha <= 0f) {
            clear()
            return
        }
        val r = ensure()
        val dim = r.getChildAt(0) as View
        val night = r.getChildAt(1) as View
        dim.alpha = e.dimAlpha
        night.alpha = e.nightAlpha
        if (r.parent == null) wm.addView(r, layoutParams())
    }

    /** Janela de overlay presente no WindowManager (RNF-07: removida quando inativa). */
    fun isActive(): Boolean = root?.parent != null

    /** Remove a overlay (0% / inativo). */
    fun clear() {
        root?.let { if (it.parent != null) wm.removeView(it) }
    }

    private fun ensure(): FrameLayout {
        root?.let { return it }
        val r = FrameLayout(context)
        val dim = View(context)
        dim.setBackgroundColor(Color.BLACK)
        val night = View(context)
        night.setBackgroundColor(Color.parseColor("#FFC24B"))
        val lp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT,
        )
        r.addView(dim, lp)
        r.addView(night, lp)
        root = r
        return r
    }

    private fun layoutParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT,
    )
}