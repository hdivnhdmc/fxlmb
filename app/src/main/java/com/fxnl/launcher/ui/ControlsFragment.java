package com.fxnl.launcher.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.fxnl.launcher.R;
import com.fxnl.launcher.controls.TouchControlManager;
import com.fxnl.launcher.controls.TouchControlOverlayView;

public class ControlsFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_controls, container, false);
        TouchControlOverlayView preview = v.findViewById(R.id.controls_editor_preview);
        preview.setEditMode(true);

        v.findViewById(R.id.btn_controls_reset).setOnClickListener(b -> {
            TouchControlManager.getInstance(requireContext()).resetToDefault();
            preview.reloadLayout();
            Toast.makeText(getContext(), "Control layout reset", Toast.LENGTH_SHORT).show();
        });

        v.findViewById(R.id.btn_controls_save).setOnClickListener(b -> {
            TouchControlManager.getInstance(requireContext()).save();
            Toast.makeText(getContext(), "Control profile saved", Toast.LENGTH_SHORT).show();
        });
        return v;
    }
}
