package com.konkan.sagarsuraksha.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.konkan.sagarsuraksha.R;
import com.konkan.sagarsuraksha.model.Beach;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AlertCarouselAdapter extends RecyclerView.Adapter<AlertCarouselAdapter.AlertViewHolder> {

    public interface OnAlertClickListener {
        void onAlertClick(Beach beach);
    }

    private List<Beach> alertList = new ArrayList<>();
    private final OnAlertClickListener listener;

    public AlertCarouselAdapter(OnAlertClickListener listener) {
        this.listener = listener;
    }

    public void setAlerts(List<Beach> beaches) {
        this.alertList = (beaches != null) ? beaches : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AlertViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_alert_carousel, parent, false);
        return new AlertViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AlertViewHolder holder, int position) {
        Beach beach = alertList.get(position);
        holder.bind(beach, listener);
    }

    @Override
    public int getItemCount() {
        return alertList.size();
    }

    static class AlertViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivAlertImage;
        private final TextView tvBeachName;
        private final TextView tvDistrict;
        private final TextView tvVelocity;
        private final TextView tvAdvice;
        private final ImageView ivShield;

        public AlertViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAlertImage = itemView.findViewById(R.id.ivAlertImage);
            tvBeachName = itemView.findViewById(R.id.tvAlertBeachName);
            tvDistrict = itemView.findViewById(R.id.tvAlertDistrict);
            tvVelocity = itemView.findViewById(R.id.tvAlertVelocity);
            tvAdvice = itemView.findViewById(R.id.tvAlertAdvice);
            ivShield = itemView.findViewById(R.id.ivAlertShield);
        }

        public void bind(Beach beach, OnAlertClickListener listener) {
            if (ivAlertImage != null) {
                ivAlertImage.setImageResource(beach.getImageResId());
            }
            tvBeachName.setText(beach.getName());
            tvDistrict.setText(String.format("%s Coast • %s", beach.getDistrict(), beach.getSector()));
            tvVelocity.setText(String.format(Locale.US, "%.1f m/s", beach.getRipVelocity()));
            tvAdvice.setText(beach.getSafetyTip());

            // Pulse shield icon
            Animation pulse = AnimationUtils.loadAnimation(itemView.getContext(), R.anim.pulse_animation);
            ivShield.startAnimation(pulse);

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAlertClick(beach);
                }
            });
        }
    }
}
