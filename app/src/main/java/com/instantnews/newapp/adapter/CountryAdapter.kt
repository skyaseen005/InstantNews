package com.instantnews.newapp.adapter



import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestOptions
import com.instantnews.newapp.R


import com.instantnews.newapp.data.model.Country


class CountryAdapter(
    private var countries: List<Country>,
    private val onCountrySelected: (Country) -> Unit
) : RecyclerView.Adapter<CountryAdapter.CountryViewHolder>() {

    private var selectedPosition: Int = -1

    inner class CountryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val flagIcon: ImageView = itemView.findViewById(R.id.flagIcon)
        val countryName: TextView = itemView.findViewById(R.id.countryName)
        val container: View = itemView.findViewById(R.id.itemContainer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CountryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_country, parent, false)
        return CountryViewHolder(view)
    }

    override fun onBindViewHolder(holder: CountryViewHolder, position: Int) {
        val country = countries[position]
        val isSelected = position == selectedPosition

        // Country name from real model
        holder.countryName.text = country.name.common

        Glide.with(holder.flagIcon.context)
            .load(country.flags.png)
            .apply(RequestOptions().transform(RoundedCorners(12)))
            .placeholder(android.R.color.darker_gray)
            .error(android.R.color.darker_gray)
            .into(holder.flagIcon)

        // Background: gold border when selected, dark card when not
        holder.container.setBackgroundResource(
            if (isSelected) R.drawable.country_item_bg_selected
            else R.drawable.country_item_bg
        )

        // Text color
        holder.countryName.setTextColor(
            holder.itemView.context.getColor(
                if (isSelected) R.color.gold else R.color.text_primary
            )
        )


        holder.itemView.alpha = 0f
        holder.itemView.translationY = 24f
        holder.itemView.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(280)
            .setStartDelay((position * 35L).coerceAtMost(350L))
            .start()

        holder.itemView.setOnClickListener {
            val previous = selectedPosition
            selectedPosition = holder.adapterPosition
            if (previous >= 0) notifyItemChanged(previous)
            notifyItemChanged(selectedPosition)
            animatePulse(holder.itemView)
            onCountrySelected(country)
        }
    }

    private fun animatePulse(view: View) {
        AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(view, "scaleX", 1f, 0.96f, 1f),
                ObjectAnimator.ofFloat(view, "scaleY", 1f, 0.96f, 1f)
            )
            duration = 180
            start()
        }
    }

    override fun getItemCount(): Int = countries.size

    fun updateList(newList: List<Country>) {
        countries = newList
        selectedPosition = -1
        notifyDataSetChanged()
    }

    fun getSelectedCountry(): Country? =
        if (selectedPosition in countries.indices) countries[selectedPosition] else null
}