package com.nestor.datasaverpro.presentation.datasaver.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.nestor.datasaverpro.R;
import com.nestor.datasaverpro.databinding.ItemProfileBinding;
import com.nestor.datasaverpro.domain.models.OptimizationProfile;

import java.util.ArrayList;
import java.util.List;

public class ProfileAdapter extends RecyclerView.Adapter<ProfileAdapter.ProfileViewHolder> {

    public interface OnProfileSelectListener {
        void onProfileSelected(OptimizationProfile profile);
    }

    private final List<OptimizationProfile> profileList = new ArrayList<>();
    private final OnProfileSelectListener listener;

    public ProfileAdapter(OnProfileSelectListener listener) {
        this.listener = listener;
    }

    public void setProfiles(List<OptimizationProfile> list) {
        this.profileList.clear();
        if (list != null) {
            this.profileList.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ProfileViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemProfileBinding binding = ItemProfileBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ProfileViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ProfileViewHolder holder, int position) {
        holder.bind(profileList.get(position));
    }

    @Override
    public int getItemCount() {
        return profileList.size();
    }

    class ProfileViewHolder extends RecyclerView.ViewHolder {
        private final ItemProfileBinding binding;

        public ProfileViewHolder(ItemProfileBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(OptimizationProfile profile) {
            binding.tvProfileTitle.setText(profile.getProfileName());
            binding.tvProfileDescription.setText(profile.getDescription());
            binding.rbProfileSelected.setChecked(profile.isSelected());

            if (profile.isSelected()) {
                binding.cardProfile.setStrokeColor(ContextCompat.getColor(itemView.getContext(), R.color.primary));
                binding.cardProfile.setStrokeWidth(4);
            } else {
                binding.cardProfile.setStrokeColor(ContextCompat.getColor(itemView.getContext(), R.color.card_border_light));
                binding.cardProfile.setStrokeWidth(2);
            }

            binding.cardProfile.setOnClickListener(v -> listener.onProfileSelected(profile));
            binding.rbProfileSelected.setOnClickListener(v -> listener.onProfileSelected(profile));
        }
    }
}
