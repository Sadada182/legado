package io.legado.app.ui.video

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.legado.app.R
import io.legado.app.data.appDb
import io.legado.app.data.entities.Video
import io.legado.app.help.DefaultData
import io.legado.app.lib.dialogs.alert
import io.legado.app.lib.theme.accentColor
import io.legado.app.lib.theme.bottomBackground
import io.legado.app.lib.theme.primaryTextColor
import io.legado.app.lib.theme.primaryColor
import io.legado.app.model.remote.VideoRemote
import io.legado.app.model.remote.VideoSourceDiscover
import io.legado.app.ui.main.MainFragmentInterface
import io.legado.app.ui.video.player.VideoPlayerActivity
import io.legado.app.utils.dpToPx
import io.legado.app.utils.gone
import io.legado.app.utils.invisible
import io.legado.app.utils.showDialogFragment
import io.legado.app.utils.visible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import splitties.views.onClick
import splitties.views.onLongClick

class VideoMainFragment : Fragment(), MainFragmentInterface {

    override val position: Int? = null

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyContainer: LinearLayout
    private lateinit var adapter: VideoAdapter
    private val videos = mutableListOf<Video>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        recyclerView = RecyclerView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                1f
            )
            layoutManager = GridLayoutManager(context, 3)
            setBackgroundColor(requireContext().bottomBackground)
            gone()
        }
        root.addView(recyclerView)

        emptyContainer = createEmptyView()
        root.addView(emptyContainer)

        adapter = VideoAdapter(requireContext())
        recyclerView.adapter = adapter

        setHasOptionsMenu(true)
        loadVideos()

        return root
    }

    private fun createEmptyView(): LinearLayout {
        val ctx = requireContext()
        val textColor = ctx.primaryTextColor
        val accent = ctx.accentColor

        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32.dpToPx(), 60.dpToPx(), 32.dpToPx(), 60.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                1f
            )

            addView(TextView(ctx).apply {
                text = getString(R.string.no_video_data)
                textSize = 18f
                setTextColor(textColor)
                gravity = Gravity.CENTER
            })

            addView(TextView(ctx).apply {
                text = "点击右上角菜单发现或导入视频源\n或直接粘贴视频链接播放"
                textSize = 13f
                setTextColor(textColor)
                alpha = 0.6f
                gravity = Gravity.CENTER
                setPadding(0, 8.dpToPx(), 0, 24.dpToPx())
            })

            // 发现视频源按钮
            addView(createActionButton(ctx, "发现视频源", accent) {
                showDialogFragment(VideoSourceDiscoverDialog())
            })

            // 导入视频源链接
            addView(createActionButton(ctx, "导入视频源链接", accent) {
                showImportVideoSourceDialog()
            })

            // 直接播放
            addView(createActionButton(ctx, "粘贴视频链接播放", accent) {
                showAddDialog()
            })
        }
    }

    private fun createActionButton(
        ctx: android.content.Context,
        text: String,
        accentColor: Int,
        onClick: () -> Unit
    ): TextView {
        return TextView(ctx).apply {
            this.text = text
            textSize = 15f
            setTextColor(accentColor)
            gravity = Gravity.CENTER
            setPadding(24.dpToPx(), 14.dpToPx(), 24.dpToPx(), 14.dpToPx())
            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 12.dpToPx()
            }
            layoutParams = params
            setOnClickListener { onClick() }
        }
    }

    override fun onPrepareOptionsMenu(menu: Menu) {
        menu.clear()
        requireActivity().menuInflater.inflate(R.menu.video_main, menu)

        val searchItem = menu.findItem(R.id.menu_video_search)
        val searchView = searchItem?.actionView as? SearchView
        searchView?.queryHint = getString(R.string.search_video_hint)
        searchView?.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String): Boolean {
                searchOnline(query)
                return true
            }
            override fun onQueryTextChange(newText: String?): Boolean = false
        })
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.menu_video_refresh -> loadVideos()
            R.id.menu_video_add -> showAddDialog()
            R.id.menu_video_discover -> showDialogFragment(VideoSourceDiscoverDialog())
            R.id.menu_video_import -> showImportVideoSourceDialog()
        }
        return super.onOptionsItemSelected(item)
    }

    private fun loadVideos() {
        lifecycleScope.launch {
            // 首次打开时自动导入预置视频源
            val sources = withContext(Dispatchers.IO) { appDb.videoSourceDao.getAll() }
            if (sources.isEmpty()) {
                withContext(Dispatchers.IO) { DefaultData.importDefaultVideoSources() }
            }
            val list = withContext(Dispatchers.IO) { appDb.videoDao.getAll() }
            videos.clear()
            videos.addAll(list)
            adapter.setItems(videos)
            updateEmptyView()
        }
    }

    private fun searchOnline(query: String) {
        lifecycleScope.launch {
            val sources = withContext(Dispatchers.IO) {
                appDb.videoSourceDao.getAll()
            }
            if (sources.isEmpty()) {
                alert(getString(R.string.no_video_source)) {
                    okButton {
                        showDialogFragment(VideoSourceDiscoverDialog())
                    }
                }
                return@launch
            }
            val results = mutableListOf<Video>()
            for (source in sources.take(3)) {
                try {
                    val list = VideoRemote.searchVideo(source, query)
                    results.addAll(list)
                } catch (_: Exception) { }
            }
            videos.clear()
            videos.addAll(results)
            adapter.setItems(videos)
            updateEmptyView()
            if (results.isEmpty()) {
                Toast.makeText(requireContext(), "未找到相关影片", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAddDialog() {
        val editText = EditText(requireContext()).apply {
            hint = getString(R.string.input_video_url)
            setSingleLine(true)
            setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx())
        }
        alert(R.string.add_video) {
            customView { editText }
            okButton {
                val url = editText.text.toString().trim()
                if (url.isNotEmpty()) {
                    playVideo(url, editText.text.toString())
                }
            }
            cancelButton()
        }
    }

    private fun showImportVideoSourceDialog() {
        val editText = EditText(requireContext()).apply {
            hint = "输入视频源JSON地址（例如 https://...）"
            setSingleLine(true)
            setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx())
        }
        alert(R.string.import_video_source) {
            customView { editText }
            okButton {
                val url = editText.text.toString().trim()
                if (url.isNotEmpty()) {
                    lifecycleScope.launch {
                        try {
                            val sources = withContext(Dispatchers.IO) {
                                VideoSourceDiscover.fetchVideoSources(url)
                            }
                            for (source in sources) {
                                withContext(Dispatchers.IO) {
                                    appDb.videoSourceDao.insert(source)
                                }
                            }
                            Toast.makeText(requireContext(), "已导入${sources.size}个视频源", Toast.LENGTH_SHORT).show()
                            loadVideos()
                        } catch (e: Exception) {
                            Toast.makeText(requireContext(), "导入失败: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            cancelButton()
        }
    }

    private fun playVideo(url: String, title: String) {
        startActivity(Intent(requireContext(), VideoPlayerActivity::class.java).apply {
            putExtra("playUrl", url)
            putExtra("title", title)
        })
    }

    private fun updateEmptyView() {
        if (videos.isEmpty()) {
            recyclerView.gone()
            emptyContainer.visible()
        } else {
            recyclerView.visible()
            emptyContainer.gone()
        }
    }

    inner class VideoAdapter(private val context: android.content.Context) :
        RecyclerView.Adapter<VideoAdapter.VH>() {

        private val items = mutableListOf<Video>()

        fun setItems(list: List<Video>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(4.dpToPx(), 4.dpToPx(), 4.dpToPx(), 4.dpToPx())
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            return VH(root)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            val container = holder.itemView as LinearLayout
            container.removeAllViews()

            val coverView = View(context).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    160.dpToPx()
                ).apply { bottomMargin = 4.dpToPx() }
                setBackgroundColor(0xFF333333.toInt())
            }
            container.addView(coverView)

            val nameView = TextView(context).apply {
                text = item.name
                textSize = 13f
                maxLines = 2
                setTextColor(context.primaryTextColor)
                gravity = Gravity.CENTER
            }
            container.addView(nameView)

            if (item.score != null && item.score!!.isNotEmpty()) {
                val scoreView = TextView(context).apply {
                    text = "★ ${item.score}"
                    textSize = 11f
                    setTextColor(0xFFFFC107.toInt())
                    gravity = Gravity.CENTER
                }
                container.addView(scoreView)
            }

            container.onClick {
                if (item.infoUrl.isNotEmpty()) {
                    playVideo(item.infoUrl, item.name)
                }
            }
            container.onLongClick {
                lifecycleScope.launch {
                    val sources = appDb.videoSourceDao.getAll()
                    if (sources.isNotEmpty()) {
                        val episodes = VideoRemote.getEpisodes(sources.first(), item.infoUrl)
                        if (episodes.isNotEmpty()) {
                            playVideo(episodes.first().url, episodes.first().name)
                        }
                    }
                }
            }
        }

        override fun getItemCount(): Int = items.size

        inner class VH(view: View) : RecyclerView.ViewHolder(view)
    }
}
