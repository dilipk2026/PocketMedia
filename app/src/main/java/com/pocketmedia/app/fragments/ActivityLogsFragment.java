package com.pocketmedia.app.fragments;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.pocketmedia.app.R;
import com.pocketmedia.app.database.ActivityLogEntity;
import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.databinding.FragmentActivityLogsBinding;
import com.pocketmedia.app.databinding.ItemActivityLogBinding;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ActivityLogsFragment extends Fragment {

    private FragmentActivityLogsBinding binding;
    private AppDatabase db;
    private ActivityLogAdapter adapter;
    private List<ActivityLogEntity> allLogs = new ArrayList<>();
    private String currentCategory = "ALL";
    private String currentQuery = "";

    private final ActivityResultLauncher<Intent> exportCsvLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) {
                        AppDatabase.databaseWriteExecutor.execute(() -> exportLogsToCsv(uri));
                    }
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentActivityLogsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = AppDatabase.getInstance(requireContext());

        binding.btnBack.setOnClickListener(v -> androidx.navigation.Navigation.findNavController(v).navigateUp());

        adapter = new ActivityLogAdapter();
        binding.rvActivityLogs.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvActivityLogs.setAdapter(adapter);

        binding.chipGroupLogFilters.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(binding.chipLogSharing.getId())) {
                currentCategory = "SHARING";
            } else if (checkedIds.contains(binding.chipLogLogin.getId())) {
                currentCategory = "AUTHENTICATION";
            } else if (checkedIds.contains(binding.chipLogDownloads.getId())) {
                currentCategory = "DOWNLOAD";
            } else if (checkedIds.contains(binding.chipLogSecurity.getId())) {
                currentCategory = "SECURITY";
            } else {
                currentCategory = "ALL";
            }
            filterLogs();
        });

        binding.etSearchLogs.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s != null ? s.toString().toLowerCase().trim() : "";
                filterLogs();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.btnClearLogs.setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Clear Activity Logs")
                    .setMessage("Are you sure you want to clear all activity and sharing history?")
                    .setPositiveButton("Clear", (dialog, which) -> {
                        AppDatabase.databaseWriteExecutor.execute(() -> {
                            db.activityLogDao().clearAllLogs();
                            if (getActivity() != null && getContext() != null) {
                                getActivity().runOnUiThread(() -> {
                                    if (getContext() != null) {
                                        Toast.makeText(getContext(), "Activity logs cleared", Toast.LENGTH_SHORT).show();
                                    }
                                });
                            }
                        });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        binding.btnExportLogs.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("text/csv");
            intent.putExtra(Intent.EXTRA_TITLE, "pocketmedia_activity_logs_" + System.currentTimeMillis() + ".csv");
            exportCsvLauncher.launch(intent);
        });

        db.activityLogDao().getRecentLogsLiveData(200).observe(getViewLifecycleOwner(), logs -> {
            this.allLogs = logs != null ? logs : new ArrayList<>();
            filterLogs();
        });
    }

    private void filterLogs() {
        if (allLogs == null || binding == null) return;
        List<ActivityLogEntity> filtered = new ArrayList<>();

        for (ActivityLogEntity log : allLogs) {
            boolean matchesCategory = "ALL".equalsIgnoreCase(currentCategory) || currentCategory.equalsIgnoreCase(log.resourceCategory);
            boolean matchesQuery = currentQuery.isEmpty() ||
                    (log.eventType != null && log.eventType.toLowerCase().contains(currentQuery)) ||
                    (log.description != null && log.description.toLowerCase().contains(currentQuery)) ||
                    (log.clientIp != null && log.clientIp.contains(currentQuery));

            if (matchesCategory && matchesQuery) {
                filtered.add(log);
            }
        }

        adapter.setLogList(filtered);
        binding.tvEmptyLogs.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void exportLogsToCsv(Uri uri) {
        if (getContext() == null) return;
        try (OutputStream os = getContext().getContentResolver().openOutputStream(uri)) {
            if (os != null) {
                StringBuilder sb = new StringBuilder();
                sb.append("ID,EventType,Timestamp,Result,IP,Device,Category,Description\n");
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

                List<ActivityLogEntity> logs = db.activityLogDao().getRecentLogsSync(500);
                for (ActivityLogEntity l : logs) {
                    sb.append(l.id).append(",")
                            .append(cleanCsv(l.eventType)).append(",")
                            .append(cleanCsv(sdf.format(new Date(l.timestamp)))).append(",")
                            .append(cleanCsv(l.result)).append(",")
                            .append(cleanCsv(l.clientIp)).append(",")
                            .append(cleanCsv(l.deviceLabel)).append(",")
                            .append(cleanCsv(l.resourceCategory)).append(",")
                            .append(cleanCsv(l.description)).append("\n");
                }
                os.write(sb.toString().getBytes(StandardCharsets.UTF_8));
                os.flush();

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "Activity logs exported to CSV", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        } catch (Exception e) {
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (getContext() != null) {
                        Toast.makeText(getContext(), "CSV Export Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }
    }

    private String cleanCsv(String val) {
        if (val == null) return "\"\"";
        return "\"" + val.replace("\"", "\"\"") + "\"";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private class ActivityLogAdapter extends RecyclerView.Adapter<ActivityLogAdapter.ViewHolder> {
        private List<ActivityLogEntity> logList = new ArrayList<>();
        private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

        public void setLogList(List<ActivityLogEntity> logList) {
            this.logList = logList != null ? logList : new ArrayList<>();
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemActivityLogBinding itemBinding = ItemActivityLogBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ActivityLogEntity item = logList.get(position);
            holder.binding.tvEventType.setText(item.eventType);
            holder.binding.tvEventResult.setText(item.result);
            holder.binding.tvEventDescription.setText(item.description);
            holder.binding.tvEventIp.setText("IP: " + (item.clientIp != null ? item.clientIp : "127.0.0.1") + " • " + (item.deviceLabel != null ? item.deviceLabel : "Local"));
            holder.binding.tvEventTime.setText(dateFormat.format(new Date(item.timestamp)));

            if ("FAILED".equalsIgnoreCase(item.result) || "DENIED".equalsIgnoreCase(item.result)) {
                holder.binding.tvEventResult.setBackgroundResource(R.drawable.bg_status_stopped);
            } else {
                holder.binding.tvEventResult.setBackgroundResource(R.drawable.bg_status_active);
            }
        }

        @Override
        public int getItemCount() {
            return logList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            ItemActivityLogBinding binding;
            public ViewHolder(ItemActivityLogBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
