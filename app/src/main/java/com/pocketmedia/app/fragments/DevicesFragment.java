package com.pocketmedia.app.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.pocketmedia.app.database.DeviceEntity;
import com.pocketmedia.app.databinding.FragmentDevicesBinding;
import com.pocketmedia.app.databinding.ItemDeviceBinding;
import com.pocketmedia.app.viewmodel.DevicesViewModel;

import java.util.ArrayList;
import java.util.List;

public class DevicesFragment extends Fragment {

    private FragmentDevicesBinding binding;
    private DevicesViewModel viewModel;
    private DeviceAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDevicesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(DevicesViewModel.class);

        adapter = new DeviceAdapter();
        binding.rvDevices.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvDevices.setAdapter(adapter);

        viewModel.getAllDevices().observe(getViewLifecycleOwner(), devices -> adapter.setDevices(devices));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private class DeviceAdapter extends RecyclerView.Adapter<DeviceAdapter.ViewHolder> {
        private List<DeviceEntity> devices = new ArrayList<>();

        public void setDevices(List<DeviceEntity> devices) {
            this.devices = devices != null ? devices : new ArrayList<>();
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemDeviceBinding itemBinding = ItemDeviceBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            DeviceEntity device = devices.get(position);
            holder.binding.tvDeviceLabel.setText(device.deviceLabel);
            holder.binding.tvDeviceSub.setText("IP: " + (device.lastIp != null ? device.lastIp : "Unknown"));

            holder.binding.btnDeleteDevice.setOnClickListener(v -> viewModel.deleteDevice(device.id));
        }

        @Override
        public int getItemCount() {
            return devices.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            ItemDeviceBinding binding;
            public ViewHolder(ItemDeviceBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
