package com.fyp.artryon

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.fyp.artryon.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding

    private val adapter = ClothAdapter { cloth ->
        startActivity(
            Intent(this, TryOnActivity::class.java)
                .putExtra(TryOnActivity.EXTRA_CLOTH_ID, cloth.id)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.list.layoutManager = GridLayoutManager(this, 2)
        b.list.adapter = adapter
        b.chipGroup.setOnCheckedStateChangeListener { _, _ -> load() }

        load()
    }

    private fun currentCategory(): String? = when (b.chipGroup.checkedChipId) {
        R.id.chipTop -> "top"
        R.id.chipBottom -> "bottom"
        R.id.chipDress -> "dress"
        else -> null
    }

    private fun load() {
        lifecycleScope.launch {
            b.progress.visibility = View.VISIBLE
            b.message.visibility = View.GONE
            try {
                val items = Api.fetchClothes(currentCategory())
                adapter.submitList(items)
                if (items.isEmpty()) {
                    b.message.text = "No clothes yet.\nAdd some in the admin panel."
                    b.message.visibility = View.VISIBLE
                }
            } catch (e: Exception) {
                adapter.submitList(emptyList())
                b.message.text = "Cannot reach the server.\n${e.message}\n\n" +
                    "Check API_BASE in app/build.gradle.kts and that XAMPP is running."
                b.message.visibility = View.VISIBLE
            } finally {
                b.progress.visibility = View.GONE
            }
        }
    }
}
