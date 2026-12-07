package com.konkan.sagarsuraksha.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.konkan.sagarsuraksha.R;
import com.konkan.sagarsuraksha.model.Beach;
import com.konkan.sagarsuraksha.model.PredictionForecast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BeachAdapter extends RecyclerView.Adapter<BeachAdapter.BeachViewHolder> {

    public interface OnBeachClickListener {
        void onBeachClick(Beach beach);
    }

    private List<Beach> beachList = new ArrayList<>();
    private final OnBeachClickListener listener;

    public BeachAdapter(OnBeachClickListener listener) {
        this.listener = listener;
    }

    public void setBeaches(List<Beach> beaches) {
        this.beachList = (beaches != null) ? beaches : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BeachViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_beach_card, parent, false);
        return new BeachViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BeachViewHolder holder, int position) {
        Beach beach = beachList.get(position);
        holder.bind(beach, listener);
    }

    @Override
    public int getItemCount() {
        return beachList.size();
    }

    static class BeachViewHolder extends RecyclerView.ViewHolder {
        private final android.widget.ImageView ivBeachPhoto;
        private final TextView tvLifeguardBadge;
        private final TextView tvBeachName;
        private final TextView tvDistrictSector;
        private final TextView tvRiskBadge;
        private final TextView tvRipVelocity;
        private final TextView tvWaveHeight;
        private final TextView tvTideStatus;
        private final TextView tvChip1h;
        private final TextView tvChip2h;
        private final TextView tvChip3h;

        public BeachViewHolder(@NonNull View itemView) {
            super(itemView);
            ivBeachPhoto = itemView.findViewById(R.id.ivBeachPhoto);
            tvLifeguardBadge = itemView.findViewById(R.id.tvLifeguardBadge);
            tvBeachName = itemView.findViewById(R.id.tvBeachName);
            tvDistrictSector = itemView.findViewById(R.id.tvDistrictSector);
            tvRiskBadge = itemView.findViewById(R.id.tvRiskBadge);
            tvRipVelocity = itemView.findViewById(R.id.tvRipVelocity);
            tvWaveHeight = itemView.findViewById(R.id.tvWaveHeight);
            tvTideStatus = itemView.findViewById(R.id.tvTideStatus);
            tvChip1h = itemView.findViewById(R.id.tvChip1h);
            tvChip2h = itemView.findViewById(R.id.tvChip2h);
            tvChip3h = itemView.findViewById(R.id.tvChip3h);
        }

        public void bind(Beach beach, OnBeachClickListener listener) {
            Context ctx = itemView.getContext();
            if (ivBeachPhoto != null) {
                ivBeachPhoto.setImageResource(beach.getImageResId());
            }
            if (tvLifeguardBadge != null) {
                tvLifeguardBadge.setVisibility(beach.isLifeguardOnDuty() ? View.VISIBLE : View.GONE);
            }
            tvBeachName.setText(beach.getName());
            if (beach.getDistanceKm() >= 0) {
                tvDistrictSector.setText(String.format(Locale.US, "%s Coast • 📍 %s • %s",
                        beach.getDistrict(), beach.getFormattedDistance(), beach.getSector()));
            } else {
                tvDistrictSector.setText(String.format("%s Coast • %s", beach.getDistrict(), beach.getSector()));
            }
            tvRipVelocity.setText(String.format(Locale.US, "%.1f m/s", beach.getRipVelocity()));
            tvWaveHeight.setText(String.format(Locale.US, "%.1f m", beach.getWaveHeight()));
            tvTideStatus.setText(beach.getTideStatus());

            // Format Risk Badge
            String risk = beach.getRiskLevel();
            String liveSuffix = beach.isRealtimeUpdated() ? " • LIVE" : "";
            if ("HIGH".equalsIgnoreCase(risk)) {
                tvRiskBadge.setText("HIGH RISK" + liveSuffix);
                tvRiskBadge.setTextColor(ContextCompat.getColor(ctx, R.color.risk_high));
                tvRiskBadge.setBackgroundResource(R.drawable.bg_risk_pill_high);
            } else if ("MODERATE".equalsIgnoreCase(risk)) {
                tvRiskBadge.setText("MODERATE" + liveSuffix);
                tvRiskBadge.setTextColor(ContextCompat.getColor(ctx, R.color.risk_moderate));
                tvRiskBadge.setBackgroundResource(R.drawable.bg_risk_pill_moderate);
            } else {
                tvRiskBadge.setText("LOW RISK" + liveSuffix);
                tvRiskBadge.setTextColor(ContextCompat.getColor(ctx, R.color.risk_low));
                tvRiskBadge.setBackgroundResource(R.drawable.bg_risk_pill_low);
            }

            // Bind 1h, 2h, 3h Micro-forecast chips
            bindForecastChip(tvChip1h, 1, beach.getForecast1h());
            bindForecastChip(tvChip2h, 2, beach.getForecast2h());
            bindForecastChip(tvChip3h, 3, beach.getForecast3h());

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onBeachClick(beach);
                }
            });
        }

        private void bindForecastChip(TextView chip, int hour, PredictionForecast forecast) {
            if (forecast == null) return;
            String text = "+" + hour + "h: " + forecast.getRiskLevel();
            chip.setText(text);
            if ("HIGH".equalsIgnoreCase(forecast.getRiskLevel())) {
                chip.setTextColor(Color.parseColor("#FF1744"));
            } else if ("MODERATE".equalsIgnoreCase(forecast.getRiskLevel())) {
                chip.setTextColor(Color.parseColor("#FFB703"));
            } else {
                chip.setTextColor(Color.parseColor("#00E676"));
            }
        }
    }
}
