package io.legado.app.ui.book.read.config

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import io.legado.app.R
import io.legado.app.base.BaseDialogFragment
import io.legado.app.data.appDb
import io.legado.app.data.entities.BookRating
import io.legado.app.lib.theme.bottomBackground
import io.legado.app.lib.theme.primaryTextColor
import io.legado.app.model.ReadBook
import io.legado.app.ui.widget.StarRatingView
import io.legado.app.utils.dpToPx
import io.legado.app.utils.invisible
import io.legado.app.utils.visible

class RatingDialog : BaseDialogFragment(0) {

    private var currentRating: Float = 0f

    override fun onStart() {
        super.onStart()
        dialog?.window?.run {
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setBackgroundDrawableResource(R.color.background)
            decorView.setPadding(0, 0, 0, 0)
            val attr = attributes
            attr.dimAmount = 0.3f
            attr.gravity = Gravity.CENTER
            attributes = attr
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
        val book = ReadBook.book

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(context.bottomBackground)
            setPadding(24.dpToPx(), 24.dpToPx(), 24.dpToPx(), 24.dpToPx())
        }

        val titleView = TextView(context).apply {
            text = context.getString(R.string.rate_book)
            textSize = 20f
            setTextColor(textColor)
            gravity = Gravity.CENTER
        }
        root.addView(titleView)

        val bookNameView = TextView(context).apply {
            text = book?.name ?: ""
            textSize = 14f
            setTextColor(textColor)
            alpha = 0.7f
            gravity = Gravity.CENTER
            setPadding(0, 8.dpToPx(), 0, 0)
            if (book?.name.isNullOrEmpty()) invisible()
        }
        root.addView(bookNameView)

        val starRating = StarRatingView(context).apply {
            rating = book?.rating ?: 0f
            starSize = 40f.dpToPx().toFloat()
            starPadding = 8f.dpToPx().toFloat()
            currentRating = rating
            onRatingChanged = { r ->
                currentRating = r
            }
        }
        val starParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.CENTER
            topMargin = 16.dpToPx()
        }
        root.addView(starRating, starParams)

        val btnLayout = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val btnParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = 20.dpToPx()
            setMargins(8.dpToPx(), 20.dpToPx(), 8.dpToPx(), 0)
        }

        val cancelBtn = TextView(context).apply {
            text = context.getString(R.string.cancel)
            textSize = 16f
            setTextColor(textColor)
            setPadding(32.dpToPx(), 12.dpToPx(), 32.dpToPx(), 12.dpToPx())
            setOnClickListener { dismiss() }
        }
        btnLayout.addView(cancelBtn, btnParams)

        val confirmBtn = TextView(context).apply {
            text = context.getString(R.string.ok)
            textSize = 16f
            setTextColor(textColor)
            setPadding(32.dpToPx(), 12.dpToPx(), 32.dpToPx(), 12.dpToPx())
            setOnClickListener {
                saveRating()
                dismiss()
            }
        }
        btnLayout.addView(confirmBtn, btnParams)

        root.addView(btnLayout)
        return root
    }

    private fun saveRating() {
        val book = ReadBook.book ?: return
        book.rating = currentRating
        appDb.bookDao.upRating(book.bookUrl, currentRating)

        val existing = appDb.bookRatingDao.getByBookUrl(book.bookUrl)
        if (existing != null) {
            existing.rating = currentRating
            existing.time = System.currentTimeMillis()
            appDb.bookRatingDao.update(existing)
        } else {
            appDb.bookRatingDao.insert(
                BookRating(
                    bookUrl = book.bookUrl,
                    rating = currentRating,
                    time = System.currentTimeMillis()
                )
            )
        }
    }
}
