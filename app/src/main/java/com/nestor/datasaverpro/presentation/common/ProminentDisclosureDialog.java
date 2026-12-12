package com.nestor.datasaverpro.presentation.common;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Window;

import androidx.annotation.NonNull;

import com.nestor.datasaverpro.data.preferences.PreferenceManager;
import com.nestor.datasaverpro.databinding.DialogProminentDisclosureBinding;

public class ProminentDisclosureDialog extends Dialog {

    public interface OnDisclosureResponseListener {
        void onAccepted();
        void onDeclined();
    }

    private final OnDisclosureResponseListener listener;

    public ProminentDisclosureDialog(@NonNull Context context, @NonNull OnDisclosureResponseListener listener) {
        super(context);
        this.listener = listener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        DialogProminentDisclosureBinding binding = DialogProminentDisclosureBinding.inflate(LayoutInflater.from(getContext()));
        setContentView(binding.getRoot());
        setCancelable(false);

        binding.btnAcceptDisclosure.setOnClickListener(v -> {
            new PreferenceManager(getContext()).setDisclosureAccepted(true);
            dismiss();
            listener.onAccepted();
        });

        binding.btnDeclineDisclosure.setOnClickListener(v -> {
            new PreferenceManager(getContext()).setDisclosureAccepted(false);
            dismiss();
            listener.onDeclined();
        });
    }
}
