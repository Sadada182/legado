package io.legado.app.ui.association

import android.annotation.SuppressLint
import android.content.Context
import androidx.lifecycle.lifecycleScope
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.legado.app.R
import io.legado.app.base.BaseDialogFragment
import io.legado.app.databinding.DialogRecyclerViewBinding
import io.legado.app.lib.theme.accentColor
import io.legado.app.lib.theme.bottomBackground
import io.legado.app.lib.theme.primaryColor
import io.legado.app.model.remote.SourceDiscover
import io.legado.app.model.remote.SourcePack
import io.legado.app.utils.dpToPx
import io.legado.app.utils.gone
import io.legado.app.utils.invisible
import io.legado.app.utils.setLayout
import io.legado.app.utils.showDialogFragment
import io.legado.app.utils.visible
import io.legado.app.utils.viewbindingdelegate.viewBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import splitties.views.onClick

class SourceDiscoverDialog : BaseDialogFragment(R.layout.dialog_recycler_view) {

    private val binding by viewBinding(DialogRecyclerViewBinding::bind)
    private val adapter by lazy { PackAdapter(requireContext()) }

    override fun onStart() {
        super.onStart()
        setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    @SuppressLint("NotifyDataSetChanged")
    override fun onFragmentCreated(view: View, savedInstanceState: Bundle?) {
        binding.toolBar.setBackgroundColor(primaryColor)
        binding.toolBar.setTitle(R.string.discover_book_source)
        binding.toolBar.inflateMenu(R.menu.empty)
        binding.rotateLoading.visible()
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter
        binding.tvMsg.gone()
        binding.tvCancel.visible()
        binding.tvCancel.setOnClickListener { dismissAllowingStateLoss() }
        binding.tvOk.invisible()
        binding.tvFooterLeft.invisible()

        lifecycleScope.launch {
            val packs = SourceDiscover.fetchSourcePacks()
            if (packs.isNotEmpty()) {
                binding.rotateLoading.gone()
                adapter.setItems(packs)
                if (packs.isEmpty()) {
                    binding.tvMsg.apply {
                        text = getString(R.string.no_source_found)
                        visible()
                    }
                }
            } else {
                binding.rotateLoading.gone()
                binding.tvMsg.apply {
                    text = getString(R.string.no_source_found)
                    visible()
                }
            }
        }
    }

    inner class PackAdapter(private val context: Context) :
        RecyclerView.Adapter<PackAdapter.VH>() {

        private val items = mutableListOf<SourcePack>()

        fun setItems(list: List<SourcePack>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val tv = TextView(context).apply {
                setPadding(16.dpToPx(), 14.dpToPx(), 16.dpToPx(), 14.dpToPx())
                textSize = 16f
                setTextColor(context.getColor(R.color.primaryText))
                setBackgroundColor(context.bottomBackground)
                maxLines = 2
            }
            return VH(tv)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            val tv = holder.itemView as TextView
            val countStr = if (item.count > 0) " (${item.count}个书源)" else ""
            val descStr = if (item.description.isNotEmpty()) "\n${item.description}" else ""
            tv.text = "${item.name}$countStr$descStr"
            tv.onClick {
                showDialogFragment(
                    ImportBookSourceDialog(item.url, finishOnDismiss = false)
                )
            }
        }

        override fun getItemCount(): Int = items.size

        inner class VH(view: View) : RecyclerView.ViewHolder(view)
    }
}
