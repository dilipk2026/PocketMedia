package com.pocketmedia.app.fragments;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.pocketmedia.app.R;
import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.TermuxCommandDao;
import com.pocketmedia.app.database.TermuxCommandEntity;
import com.pocketmedia.app.databinding.DialogAddTermuxCommandBinding;
import com.pocketmedia.app.databinding.FragmentTermuxCommandsBinding;
import com.pocketmedia.app.databinding.ItemTermuxCommandBinding;

import java.util.ArrayList;
import java.util.List;

public class TermuxCommandsFragment extends Fragment {

    private static final String[] CATEGORIES = new String[]{
            "All",
            "⭐ Favorites",
            "🕒 Recently Copied",
            "Essential Termux Commands",
            "Package Management",
            "Installation Commands",
            "Python Hosting",
            "PHP Hosting",
            "Node.js Hosting",
            "Cloudflare Tunnel",
            "File and Folder Management",
            "MariaDB Database",
            "Git and GitHub",
            "Networking Tools",
            "System Monitoring",
            "Termux Utilities"
    };

    private static final String[] SAFETY_LEVELS = new String[]{"SAFE", "REQUIRES_ATTENTION", "DESTRUCTIVE"};

    private FragmentTermuxCommandsBinding binding;
    private AppDatabase db;
    private TermuxCommandDao commandDao;
    private TermuxCommandAdapter adapter;

    private String currentCategoryFilter = "All";
    private String currentSearchQuery = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentTermuxCommandsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = AppDatabase.getInstance(requireContext());
        commandDao = db.termuxCommandDao();

        setupRecyclerView();
        setupCategoryChips();
        setupSearchInput();

        binding.btnAddCommand.setOnClickListener(v -> showAddCommandDialog());

        loadCommands();
    }

    private void setupRecyclerView() {
        adapter = new TermuxCommandAdapter();
        binding.rvCommands.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCommands.setAdapter(adapter);
    }

    private void setupCategoryChips() {
        binding.cgCategories.removeAllViews();
        for (int i = 0; i < CATEGORIES.length; i++) {
            String category = CATEGORIES[i];
            Chip chip = new Chip(requireContext());
            chip.setText(category);
            chip.setCheckable(true);
            chip.setClickable(true);
            if (i == 0) {
                chip.setChecked(true);
            }
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    currentCategoryFilter = category;
                    loadCommands();
                }
            });
            binding.cgCategories.addView(chip);
        }
    }

    private void setupSearchInput() {
        binding.etSearchCommands.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s != null ? s.toString().trim() : "";
                loadCommands();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void loadCommands() {
        if (getViewLifecycleOwnerLiveData().getValue() == null) return;

        if (currentSearchQuery.length() > 0) {
            commandDao.searchCommandsLiveData(currentSearchQuery).observe(getViewLifecycleOwner(), this::updateListUI);
        } else if ("⭐ Favorites".equalsIgnoreCase(currentCategoryFilter)) {
            commandDao.getFavoritesLiveData().observe(getViewLifecycleOwner(), this::updateListUI);
        } else if ("🕒 Recently Copied".equalsIgnoreCase(currentCategoryFilter)) {
            commandDao.getRecentlyCopiedLiveData().observe(getViewLifecycleOwner(), this::updateListUI);
        } else if ("All".equalsIgnoreCase(currentCategoryFilter)) {
            commandDao.getAllCommandsLiveData().observe(getViewLifecycleOwner(), this::updateListUI);
        } else {
            commandDao.getByCategoryLiveData(currentCategoryFilter).observe(getViewLifecycleOwner(), this::updateListUI);
        }
    }

    private void updateListUI(List<TermuxCommandEntity> list) {
        if (binding == null) return;
        List<TermuxCommandEntity> safeList = list != null ? list : new ArrayList<>();
        adapter.setItems(safeList);
        binding.llEmptyState.setVisibility(safeList.isEmpty() ? View.VISIBLE : View.GONE);
        binding.rvCommands.setVisibility(safeList.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void copyCommandToClipboard(TermuxCommandEntity item) {
        if ("DESTRUCTIVE".equalsIgnoreCase(item.safetyLevel)) {
            new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.warn_destructive_title)
                    .setMessage(R.string.warn_destructive_message)
                    .setIcon(android.R.drawable.ic_dialog_alert)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.copy_anyway, (dialog, which) -> executeCopy(item))
                    .show();
        } else {
            executeCopy(item);
        }
    }

    private void executeCopy(TermuxCommandEntity item) {
        try {
            ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                ClipData clip = ClipData.newPlainText(item.name, item.commandText);
                clipboard.setPrimaryClip(clip);

                // Persist lastCopiedAt timestamp
                long now = System.currentTimeMillis();
                AppDatabase.databaseWriteExecutor.execute(() -> commandDao.updateLastCopied(item.id, now));

                if (getView() != null) {
                    Snackbar.make(getView(), R.string.command_copied, Snackbar.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(), R.string.command_copied, Toast.LENGTH_SHORT).show();
                }
            }
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Failed to copy command", Toast.LENGTH_SHORT).show();
        }
    }

    private void showAddCommandDialog() {
        DialogAddTermuxCommandBinding dialogBinding = DialogAddTermuxCommandBinding.inflate(getLayoutInflater());

        List<String> pureCategories = new ArrayList<>();
        for (String cat : CATEGORIES) {
            if (!cat.equals("All") && !cat.contains("Favorites") && !cat.contains("Recently")) {
                pureCategories.add(cat);
            }
        }

        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, pureCategories);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        dialogBinding.spDialogCategory.setAdapter(catAdapter);

        ArrayAdapter<String> safetyAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, SAFETY_LEVELS);
        safetyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        dialogBinding.spDialogSafety.setAdapter(safetyAdapter);

        new AlertDialog.Builder(requireContext())
                .setView(dialogBinding.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.add_custom_command, (dialog, which) -> {
                    String name = dialogBinding.etDialogName.getText() != null ? dialogBinding.etDialogName.getText().toString().trim() : "";
                    String command = dialogBinding.etDialogCommand.getText() != null ? dialogBinding.etDialogCommand.getText().toString().trim() : "";
                    String desc = dialogBinding.etDialogDesc.getText() != null ? dialogBinding.etDialogDesc.getText().toString().trim() : "";
                    String category = (String) dialogBinding.spDialogCategory.getSelectedItem();
                    String safety = (String) dialogBinding.spDialogSafety.getSelectedItem();

                    if (name.isEmpty() || command.isEmpty()) {
                        Toast.makeText(requireContext(), "Name and command text cannot be empty", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    TermuxCommandEntity newCmd = new TermuxCommandEntity(
                            name,
                            desc,
                            command,
                            category != null ? category : "Essential Termux Commands",
                            safety != null ? safety : "SAFE",
                            "Custom user added command.",
                            false,
                            true,
                            0,
                            System.currentTimeMillis()
                    );

                    AppDatabase.databaseWriteExecutor.execute(() -> commandDao.insert(newCmd));
                    Toast.makeText(requireContext(), "Custom command added!", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private class TermuxCommandAdapter extends RecyclerView.Adapter<TermuxCommandAdapter.ViewHolder> {

        private List<TermuxCommandEntity> items = new ArrayList<>();

        public void setItems(List<TermuxCommandEntity> items) {
            this.items = items != null ? items : new ArrayList<>();
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemTermuxCommandBinding itemBinding = ItemTermuxCommandBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            TermuxCommandEntity item = items.get(position);
            holder.binding.tvCommandName.setText(item.name);
            holder.binding.tvCommandDescription.setText(item.description);
            holder.binding.tvCommandCode.setText(item.commandText);
            holder.binding.tvCategoryChip.setText(item.category);

            // Safety level badge styling
            if ("DESTRUCTIVE".equalsIgnoreCase(item.safetyLevel)) {
                holder.binding.tvSafetyBadge.setText(R.string.safety_destructive);
                holder.binding.tvSafetyBadge.setBackgroundResource(R.drawable.bg_status_stopped);
            } else if ("REQUIRES_ATTENTION".equalsIgnoreCase(item.safetyLevel)) {
                holder.binding.tvSafetyBadge.setText(R.string.safety_attention);
                holder.binding.tvSafetyBadge.setBackgroundResource(R.drawable.bg_status_stopped);
            } else {
                holder.binding.tvSafetyBadge.setText(R.string.safety_safe);
                holder.binding.tvSafetyBadge.setBackgroundResource(R.drawable.bg_status_active);
            }

            // Favorite Star Icon
            holder.binding.btnFavorite.setImageResource(item.isFavorite ? android.R.drawable.btn_star_big_on : android.R.drawable.btn_star_big_off);
            holder.binding.btnFavorite.setOnClickListener(v -> {
                boolean newFav = !item.isFavorite;
                item.isFavorite = newFav;
                AppDatabase.databaseWriteExecutor.execute(() -> commandDao.updateFavoriteStatus(item.id, newFav));
            });

            // Expandable usage instructions
            if (item.instructions != null && !item.instructions.isEmpty()) {
                holder.binding.btnToggleInstructions.setVisibility(View.VISIBLE);
                holder.binding.tvInstructions.setText("💡 " + item.instructions);
                holder.binding.btnToggleInstructions.setOnClickListener(v -> {
                    boolean visible = holder.binding.tvInstructions.getVisibility() == View.VISIBLE;
                    holder.binding.tvInstructions.setVisibility(visible ? View.GONE : View.VISIBLE);
                });
            } else {
                holder.binding.btnToggleInstructions.setVisibility(View.GONE);
                holder.binding.tvInstructions.setVisibility(View.GONE);
            }

            // Copy command button
            holder.binding.btnCopyCommand.setOnClickListener(v -> copyCommandToClipboard(item));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            ItemTermuxCommandBinding binding;

            public ViewHolder(ItemTermuxCommandBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
