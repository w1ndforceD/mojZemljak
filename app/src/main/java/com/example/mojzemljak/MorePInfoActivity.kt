package com.example.mojzemljak

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton

class MorePInfoActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_more_pinfo)
        applySystemBarInsets(R.id.mainMorePInfo)

        findViewById<MaterialButton>(R.id.btnBackFromMoreInfo).setOnClickListener {
            finish()
        }

        val name = intent.getStringExtra("EXTRA_NAME") ?: "Proizvod"
        val goodList = intent.getStringArrayListExtra("EXTRA_GOOD") ?: arrayListOf()
        val badList = intent.getStringArrayListExtra("EXTRA_BAD") ?: arrayListOf()

        findViewById<TextView>(R.id.tvMoreInfoProductName).text = name

        populateList(
            container = findViewById(R.id.llGoodSubstancesList),
            items = goodList,
            emptyText = "• Nema unetih podataka o dobrim supstancama.",
            textColorRes = R.color.mz_green_text
        )

        populateList(
            container = findViewById(R.id.llBadSubstancesList),
            items = badList,
            emptyText = "• Nema prijavljenih štetnih supstanci ili aditiva.",
            textColorRes = R.color.mz_red_text
        )
    }

    private fun populateList(
        container: LinearLayout,
        items: List<String>,
        emptyText: String,
        textColorRes: Int
    ) {
        container.removeAllViews()
        val listToShow = if (items.isEmpty()) listOf(emptyText) else items.map { "•  $it" }
        val verticalPadding = (6 * resources.displayMetrics.density).toInt()

        for (line in listToShow) {
            val tv = TextView(this).apply {
                text = line
                setTextColor(ContextCompat.getColor(this@MorePInfoActivity, textColorRes))
                textSize = 15f
                setLineSpacing(4 * resources.displayMetrics.density, 1f)
                setPadding(0, verticalPadding, 0, verticalPadding)
            }
            container.addView(tv)
        }
    }
}