package com.angelonmx.megaequalizer.ui;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.angelonmx.megaequalizer.R;
import com.angelonmx.megaequalizer.data.Preset;
import com.angelonmx.megaequalizer.data.PresetRepository;
import com.angelonmx.megaequalizer.util.TalkBackActions;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Accessible list of presets with edit, overflow and multi-selection actions. */
public class PresetAdapter extends RecyclerView.Adapter<PresetAdapter.Holder> {

    public interface Listener {
        void onEdit(Preset preset);

        void onActivate(Preset preset);

        void onDelete(Preset preset);

        void onMore(Preset preset, View anchor);

        void onSelectionChanged(int selectedCount);
    }

    private final Context context;
    private final PresetRepository repository;
    private final Listener listener;
    private final List<Preset> presets = new ArrayList<>();
    private final Set<String> selectedIds = new LinkedHashSet<>();
    private boolean selectionMode;

    public PresetAdapter(Context context, Listener listener) {
        this.context = context;
        this.repository = PresetRepository.get(context);
        this.listener = listener;
    }

    public void setPresets(List<Preset> values) {
        presets.clear();
        if (values != null) {
            presets.addAll(values);
        }
        Set<String> available = new LinkedHashSet<>();
        for (Preset preset : presets) {
            available.add(preset.id);
        }
        selectedIds.retainAll(available);
        notifyDataSetChanged();
        notifySelectionChanged();
    }

    public void setSelectionMode(boolean enabled) {
        if (selectionMode == enabled) {
            return;
        }
        selectionMode = enabled;
        if (!enabled) {
            selectedIds.clear();
        }
        notifyDataSetChanged();
        notifySelectionChanged();
    }

    public boolean isSelectionMode() {
        return selectionMode;
    }

    public int getSelectedCount() {
        return selectedIds.size();
    }

    public List<Preset> getSelectedPresets() {
        List<Preset> result = new ArrayList<>();
        for (Preset preset : presets) {
            if (selectedIds.contains(preset.id)) {
                result.add(preset);
            }
        }
        return result;
    }

    public void selectAll() {
        for (Preset preset : presets) {
            selectedIds.add(preset.id);
        }
        notifyDataSetChanged();
        notifySelectionChanged();
    }

    public void clearSelection() {
        selectedIds.clear();
        notifyDataSetChanged();
        notifySelectionChanged();
    }

    public void toggleSelection(Preset preset) {
        if (preset == null) {
            return;
        }
        if (!selectedIds.remove(preset.id)) {
            selectedIds.add(preset.id);
        }
        notifyDataSetChanged();
        notifySelectionChanged();
    }

    private void notifySelectionChanged() {
        if (listener != null) {
            listener.onSelectionChanged(selectedIds.size());
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_preset, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Preset preset = presets.get(position);
        holder.name.setText(preset.name);
        String preamp = gainText(context, preset.preamp);
        String summary = context.getString(
                R.string.preset_summary_format,
                preamp,
                preset.gains.length
        );
        if (preset.vibrationEnabled) {
            summary = summary + " · " + context.getString(R.string.vibration_state_on_short);
        }
        holder.summary.setText(summary);
        List<String> labels = new ArrayList<>();
        for (String target : repository.getTargetsForPreset(preset.id)) {
            labels.add(repository.getTargetLabel(target));
        }
        if (labels.isEmpty()) {
            holder.devices.setText(R.string.preset_unassigned);
        } else {
            holder.devices.setText(context.getString(
                    R.string.preset_devices_format,
                    TextUtils.join(", ", labels)
            ));
        }
        holder.more.setContentDescription(context.getString(
                R.string.more_options,
                preset.name
        ));

        boolean selected = selectedIds.contains(preset.id);
        holder.checkPreset.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
        holder.checkPreset.setChecked(selected);
        holder.checkPreset.setContentDescription(context.getString(
                R.string.select_preset_description_format,
                preset.name
        ));
        holder.more.setVisibility(selectionMode ? View.GONE : View.VISIBLE);

        String description = preset.name + ". "
                + holder.summary.getText() + ". " + holder.devices.getText();
        if (selectionMode) {
            description += ". " + context.getString(
                    selected ? R.string.preset_selected_state : R.string.preset_not_selected_state
            );
        }
        holder.card.setContentDescription(description);
        holder.card.setOnClickListener(view -> {
            if (selectionMode) {
                toggleSelection(preset);
            } else {
                listener.onEdit(preset);
            }
        });
        holder.checkPreset.setOnClickListener(view -> toggleSelection(preset));
        holder.more.setOnClickListener(view -> listener.onMore(preset, view));

        if (selectionMode) {
            TalkBackActions.apply(holder.card, new CharSequence[0], new Runnable[0]);
        } else {
            TalkBackActions.apply(
                    holder.card,
                    new CharSequence[]{
                            context.getString(R.string.action_activate),
                            context.getString(R.string.edit),
                            context.getString(R.string.delete)
                    },
                    new Runnable[]{
                            () -> listener.onActivate(preset),
                            () -> listener.onEdit(preset),
                            () -> listener.onDelete(preset)
                    }
            );
        }
    }

    @Override
    public int getItemCount() {
        return presets.size();
    }

    public static String gainText(Context context, float gain) {
        return GainText.signed(context, gain);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final MaterialCheckBox checkPreset;
        final TextView name;
        final TextView summary;
        final TextView devices;
        final MaterialButton more;

        Holder(@NonNull View itemView) {
            super(itemView);
            card = (MaterialCardView) itemView;
            checkPreset = itemView.findViewById(R.id.checkPreset);
            name = itemView.findViewById(R.id.textPresetName);
            summary = itemView.findViewById(R.id.textPresetSummary);
            devices = itemView.findViewById(R.id.textPresetDevices);
            more = itemView.findViewById(R.id.buttonMore);
        }
    }
}
