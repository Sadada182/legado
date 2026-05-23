package io.legado.app.ui.video

import android.annotation.SuppressLint
import android.content.Context
import androidx.lifecycle.lifecycleScope
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.legado.app.R
import io.legado.app.base.BaseDialogFragment
import io.legado.app.data.appDb
import io.legado.app.lib.theme.bottomBackground
import io.legado.app.lib.theme.primaryColor
import io.legado.app.lib.theme.primaryTextColor
import io.legado.app.model.remote.VideoSourceDiscover
import io.legado.app.model.remote.VideoSourcePack
import io.legado.app.utils.dpToPx
import io.legado.app.utils.gone
import io.legado.app.utils.invisible
import io.legado.app.utils.setLayout
import io.legado.app.utils.visible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import splitties.views.onClick

class VideoSourceDiscoverDialog : BaseDialogFragment(0) {

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvMsg: TextView
    private lateinit var adapter: PackAdapter

    override fun onStart() {
        super.onStart()
        dialog?.window?.run {
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
    }

    override fun onFragmentCreated(view: View, savedInstanceState: Bundle?) {}

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val context = requireContext()
        val textColor = context.primaryTextColor

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(context.bottomBackground)
            setPadding(20.dpToPx(), 20.dpToPx(), 20.dpToPx(), 20.dpToPx())
        }

        val titleView = TextView(context).apply {
            text = context.getString(R.string.discover_video_source)
            textSize = 20f
            setTextColor(textColor)
            gravity = android.view.Gravity.CENTER
        }
        root.addView(titleView)

        tvMsg = TextView(context).apply {
            textSize = 14f
            setTextColor(textColor)
            alpha = 0.7f
            gravity = android.view.Gravity.CENTER
            setPadding(0, 8.dpToPx(), 0, 8.dpToPx())
            text = getString(R.string.loading)
            visible()
        }
        root.addView(tvMsg)

        recyclerView = RecyclerView(context).apply {
            layoutManager = LinearLayoutManager(context)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                400.dpToPx()
            )
            gone()
        }
        root.addView(recyclerView)

        adapter = PackAdapter(context)
        recyclerView.adapter = adapter

        val closeBtn = TextView(context).apply {
            text = context.getString(R.string.cancel)
            textSize = 16f
            setTextColor(textColor)
            gravity = android.view.Gravity.CENTER
            setPadding(32.dpToPx(), 14.dpToPx(), 32.dpToPx(), 14.dpToPx())
            setOnClickListener { dismiss() }
        }
        val closeParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = android.view.Gravity.CENTER
            topMargin = 16.dpToPx()
        }
        root.addView(closeBtn, closeParams)

        loadPacks()

        return root
    }

    @SuppressLint("NotifyDataSetChanged")
    private fun loadPacks() {
        lifecycleScope.launch {
            tvMsg.text = getString(R.string.loading)
            tvMsg.visible()
            recyclerView.gone()

            val packs = withContext(Dispatchers.IO) {
                VideoSourceDiscover.fetchVideoSourcePacks()
            }

            if (packs.isEmpty()) {
                tvMsg.text = getString(R.string.no_source_found)
                tvMsg.visible()
                recyclerView.gone()
            } else {
                tvMsg.gone()
                recyclerView.visible()
                adapter.setItems(packs)
            }
        }
    }

    inner class PackAdapter(private val context: Context) :
        RecyclerView.Adapter<PackAdapter.VH>() {

        private val items = mutableListOf<VideoSourcePack>()

        fun setItems(list: List<VideoSourcePack>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val tv = TextView(context).apply {
                setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
                textSize = 15f
                setTextColor(context.primaryTextColor)
                setBackgroundColor(context.bottomBackground)
                maxLines = 3
            }
            return VH(tv)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            val tv = holder.itemView as TextView
            val countStr = if (item.count > 0) " (${item.count}个源)" else ""
            val descStr = if (item.description.isNotEmpty()) "\n${item.description}" else ""
            tv.text = "${item.name}$countStr$descStr"

            tv.onClick {
                if (item.url.startsWith("builtin://")) {
                    // 内置模板源
                    val sources = VideoSourceDiscover.getBuiltInVideoSources()
                    lifecycleScope.launch {
                        for (source in sources) {
                            withContext(Dispatchers.IO) {
                                appDb.videoSourceDao.insert(source)
                            }
                        }
                        Toast.makeText(context, "已导入${sources.size}个视频源模板", Toast.LENGTH_SHORT).show()
                        dismiss()
                    }
                } else {
                    lifecycleScope.launch {
                        try {
                            val sources = withContext(Dispatchers.IO) {
                                VideoSourceDiscover.fetchVideoSources(item.url)
                            }
                            for (source in sources) {
                                withContext(Dispatchers.IO) {
                                    appDb.videoSourceDao.insert(source)
                                }
                            }
                            Toast.makeText(context, "已导入${sources.size}个视频源", Toast.LENGTH_SHORT).show()
                            dismiss()
                        } catch (e: Exception) {
                            Toast.makeText(context, "导入失败: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }

        override fun getItemCount(): Int = items.size

        inner class VH(view: View) : RecyclerView.ViewHolder(view)
    }
}
