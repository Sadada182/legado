package io.legado.app.ui.tts

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import io.legado.app.base.BaseDialogFragment
import io.legado.app.data.appDb
import io.legado.app.help.DefaultData
import io.legado.app.lib.theme.bottomBackground
import io.legado.app.lib.theme.primaryTextColor
import io.legado.app.lib.theme.accentColor
import io.legado.app.utils.dpToPx
import io.legado.app.utils.setLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.lifecycle.lifecycleScope

class TtsManageDialog : BaseDialogFragment(0) {

    override fun onStart() {
        super.onStart()
        setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    override fun onFragmentCreated(view: View, savedInstanceState: Bundle?) {}

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val ctx = requireContext()
        val textColor = ctx.primaryTextColor
        val accent = ctx.accentColor

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(ctx.bottomBackground)
            setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 32.dpToPx())
        }

        root.addView(TextView(ctx).apply {
            text = "听书引擎管理"
            textSize = 20f
            setTextColor(textColor)
            gravity = Gravity.CENTER
        })

        root.addView(TextView(ctx).apply {
            text = "微软Edge神经网络语音，媲美飞鸟听书\n免费、无需登录，多音色可选"
            textSize = 13f
            setTextColor(textColor)
            alpha = 0.7f
            gravity = Gravity.CENTER
            setPadding(0, 10.dpToPx(), 0, 22.dpToPx())
        })

        // 一键导入推荐引擎
        root.addView(createButton(ctx, "一键导入推荐引擎", accent) {
            lifecycleScope.launch {
                val btn = (it as? TextView)?.apply {
                    text = "导入中…"
                    isEnabled = false
                }
                try {
                    withContext(Dispatchers.IO) {
                        DefaultData.importDefaultHttpTTS()
                    }
                    val count = withContext(Dispatchers.IO) {
                        appDb.httpTTSDao.all.size
                    }
                    Toast.makeText(ctx, "已导入 $count 个朗读引擎", Toast.LENGTH_SHORT).show()
                    dismiss()
                } catch (e: Exception) {
                    btn?.apply { text = "一键导入推荐引擎"; isEnabled = true }
                    Toast.makeText(ctx, "导入失败: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            }
        })

        // 管理引擎
        root.addView(createButton(ctx, "管理已有引擎", accent) {
            try {
                val dialog = io.legado.app.ui.book.read.config.SpeakEngineDialog()
                dialog.show(parentFragmentManager, "speakEngine")
                dismiss()
            } catch (e: Exception) {
                Toast.makeText(ctx, "请在阅读界面中使用此功能", Toast.LENGTH_SHORT).show()
            }
        })

        // 提示信息
        root.addView(TextView(ctx).apply {
            text = "推荐引擎包含：\n• Edge TTS 晓晓（女声，飞鸟同款）\n• Edge TTS 云希（男声）\n• Edge TTS 云夏（男声）\n• Edge TTS 晓佳（广东话）\n• 百度、阿里云语音"
            textSize = 12f
            setTextColor(textColor)
            alpha = 0.5f
            gravity = Gravity.CENTER
            setPadding(0, 18.dpToPx(), 0, 6.dpToPx())
        })

        root.addView(TextView(ctx).apply {
            text = "更多引擎：朗读界面 → 设置 → 朗读引擎 → ⋮ → 导入"
            textSize = 11f
            setTextColor(textColor)
            alpha = 0.4f
            gravity = Gravity.CENTER
            setPadding(0, 4.dpToPx(), 0, 24.dpToPx())
        })

        root.addView(createButton(ctx, "关闭", textColor, alpha = 0.6f) {
            dismiss()
        })

        return root
    }

    private fun createButton(
        ctx: android.content.Context,
        text: String,
        color: Int,
        alpha: Float = 1f,
        onClick: (View) -> Unit
    ): TextView {
        return TextView(ctx).apply {
            this.text = text
            textSize = 15f
            setTextColor(color)
            this.alpha = alpha
            gravity = Gravity.CENTER
            setPadding(20.dpToPx(), 14.dpToPx(), 20.dpToPx(), 14.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 10.dpToPx()
            }
            setOnClickListener { onClick(it) }
        }
    }
}
