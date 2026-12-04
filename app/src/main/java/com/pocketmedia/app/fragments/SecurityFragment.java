package com.pocketmedia.app.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.pocketmedia.app.database.AccessLogEntity;
import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.databinding.FragmentSecurityBinding;
import com.pocketmedia.app.databinding.ItemAuditLogBinding;
import com.pocketmedia.app.security.AuthManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SecurityFragment extends Fragment {

    private FragmentSecurityBinding binding;
    private AppDatabase db;
    private AuditLogAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSecurityBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = AppDatabase.getInstance(requireContext());

        adapter = new AuditLogAdapter();
        binding.rvAuditLogs.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvAuditLogs.setAdapter(adapter);

        binding.btnClearAuditLogs.setOnClickListener(v -> {
            AppDatabase.databaseWriteExecutor.execute(() -> {
                db.accessLogDao().clearAllLogs();
            });
        });

        AppDatabase.databaseWriteExecutor.execute(() -> {
            boolean hasPassword = AuthManager.hasOwnerPassword(requireContext());
            int deviceCount = db.deviceDao().getAllDevicesSync().size();
            int sessionCount = db.sessionDao().getActiveSessionCountSync(System.currentTimeMillis());

            if (getActivity() != null && isAdded()) {
                getActivity().runOnUiThread(() -> {
                    if (binding != null) {
                        binding.tvOverallSecurity.setText(hasPassword ? getString(com.pocketmedia.app.R.string.security_status_protected) : getString(com.pocketmedia.app.R.string.security_status_warning));
                        binding.tvPassStatusDetail.setText(hasPassword ? getString(com.pocketmedia.app.R.string.security_pbkdf2_active) : getString(com.pocketmedia.app.R.string.security_password_unset));
                        binding.tvMetricDevices.setText(String.valueOf(deviceCount));
                        binding.tvMetricSessions.setText(String.valueOf(sessionCount));
                    }
                });
            }
        });

        db.accessLogDao().getRecentLogsLiveData(50).observe(getViewLifecycleOwner(), logs -> {
            if (binding != null) {
                adapter.setLogList(logs != null ? logs : new ArrayList<>());
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private class AuditLogAdapter extends RecyclerView.Adapter<AuditLogAdapter.ViewHolder> {
        private List<AccessLogEntity> logList = new ArrayList<>();
        private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

        public void setLogList(List<AccessLogEntity> logList) {
            this.logList = logList != null ? logList : new ArrayList<>();
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemAuditLogBinding itemBinding = ItemAuditLogBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            AccessLogEntity item = logList.get(position);
            holder.binding.tvLogAction.setText(item.action);
            holder.binding.tvLogResult.setText(item.result);
            holder.binding.tvLogDetails.setText((item.clientIp != null ? "[" + item.clientIp + "] " : "") + (item.details != null ? item.details : ""));
            holder.binding.tvLogTimestamp.setText(dateFormat.format(new Date(item.timestamp)));
        }

        @Override
        public int getItemCount() {
            return logList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            ItemAuditLogBinding binding;
            public ViewHolder(ItemAuditLogBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
