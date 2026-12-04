package com.pocketmedia.app.fragments;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.databinding.FragmentBackupBinding;
import com.pocketmedia.app.media.BackupManager;
import com.pocketmedia.app.media.RecoveryManager;

import java.io.InputStream;
import java.io.OutputStream;

public class BackupFragment extends Fragment {

    private FragmentBackupBinding binding;

    private final ActivityResultLauncher<Intent> createBackupLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) {
                        AppDatabase.databaseWriteExecutor.execute(() -> {
                            if (getContext() == null) return;
                            try (OutputStream os = getContext().getContentResolver().openOutputStream(uri)) {
                                if (os != null && getContext() != null) {
                                    BackupManager.exportBackupToStream(getContext(), os);
                                    if (getActivity() != null && isAdded()) {
                                        getActivity().runOnUiThread(() -> {
                                            if (getContext() != null) {
                                                Toast.makeText(getContext(), "System backup exported successfully", Toast.LENGTH_SHORT).show();
                                            }
                                        });
                                    }
                                }
                            } catch (Exception e) {
                                if (getActivity() != null && isAdded()) {
                                    getActivity().runOnUiThread(() -> {
                                        if (getContext() != null) {
                                            Toast.makeText(getContext(), "Backup export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                        }
                                    });
                                }
                            }
                        });
                    }
                }
            }
    );

    private final ActivityResultLauncher<Intent> restoreBackupLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) {
                        AppDatabase.databaseWriteExecutor.execute(() -> {
                            if (getContext() == null) return;
                            try (InputStream is = getContext().getContentResolver().openInputStream(uri)) {
                                if (is != null && getContext() != null) {
                                    BackupManager.RestoreReport report = BackupManager.restoreBackupFromStream(getContext(), is);
                                    if (getActivity() != null && isAdded()) {
                                        getActivity().runOnUiThread(() -> {
                                            if (getContext() != null) {
                                                if (report.success) {
                                                    Toast.makeText(getContext(), "Restore Complete: " + report.restoredFolders + " folders, " + report.restoredMedia + " media items & " + report.restoredWebsites + " websites restored", Toast.LENGTH_LONG).show();
                                                } else {
                                                    Toast.makeText(getContext(), "Restore Failed: " + report.message, Toast.LENGTH_LONG).show();
                                                }
                                            }
                                        });
                                    }
                                }
                            } catch (Exception e) {
                                if (getActivity() != null && isAdded()) {
                                    getActivity().runOnUiThread(() -> {
                                        if (getContext() != null) {
                                            Toast.makeText(getContext(), "Restore failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                        }
                                    });
                                }
                            }
                        });
                    }
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentBackupBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.btnBack.setOnClickListener(v -> androidx.navigation.Navigation.findNavController(v).navigateUp());

        binding.btnCreateBackup.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "pocketmedia_backup_" + System.currentTimeMillis() + ".json");
            createBackupLauncher.launch(intent);
        });

        binding.btnRestoreBackup.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            restoreBackupLauncher.launch(intent);
        });

        binding.btnRepairIndex.setOnClickListener(v -> {
            Toast.makeText(requireContext(), "Repairing media index...", Toast.LENGTH_SHORT).show();
            RecoveryManager.repairMediaIndex(requireContext(), (repairedCount, prunedCount) -> {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(requireContext(), "Index Repair Complete: " + repairedCount + " items indexed", Toast.LENGTH_SHORT).show();
                    });
                }
            });
        });

        binding.btnEmergencyCleanup.setOnClickListener(v -> {
            RecoveryManager.emergencyCleanup(requireContext());
            Toast.makeText(requireContext(), "Temporary cache & log files cleaned", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
