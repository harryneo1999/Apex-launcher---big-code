package com.apex.primehome.dock

import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton

/**
 * Inflated dock/overlay search bar view wiring text queries, clear, voice, and visual-search actions.
 */
class SearchBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    interface Listener {
        fun onQueryChanged(query: String)
        fun onQuerySubmitted(query: String)
        fun onVoiceSearchClicked()
        fun onLensSearchClicked()
    }

    private val input: EditText
    private val btnClear: ImageButton
    private val btnVoice: ImageButton
    private val btnLens: ImageButton

    var listener: Listener? = null

    init {
        val root = LayoutInflater.from(context).inflate(R.layout.view_search_bar, this, true)
        input = root.findViewById(R.id.search_input)
        btnClear = root.findViewById(R.id.btn_clear)
        btnVoice = root.findViewById(R.id.btn_voice)
        btnLens = root.findViewById(R.id.btn_lens)

        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString().orEmpty()
                btnClear.visibility = if (q.isNotEmpty()) View.VISIBLE else View.GONE
                listener?.onQueryChanged(q)
            }
        })

        input.setOnEditorActionListener { _, _, _ ->
            listener?.onQuerySubmitted(input.text?.toString().orEmpty())
            true
        }

        btnClear.setOnClickListener {
            input.setText("")
            listener?.onQueryChanged("")
        }
        btnVoice.setOnClickListener { listener?.onVoiceSearchClicked() }
        btnLens.setOnClickListener { listener?.onLensSearchClicked() }
    }

    fun applyConfig(config: DockConfig) {
        visibility = if (config.searchBarPlacement == SearchBarPlacement.HIDDEN) View.GONE else View.VISIBLE
        btnVoice.visibility = if (config.showVoiceButton) View.VISIBLE else View.GONE
        btnLens.visibility = if (config.showLensButton) View.VISIBLE else View.GONE
    }

    fun currentQuery(): String = input.text?.toString().orEmpty()
}
