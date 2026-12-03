package com.pocketmedia.app;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.pocketmedia.app.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment != null) {
            NavController navController = navHostFragment.getNavController();
            NavigationUI.setupWithNavController(binding.bottomNavigation, navController);
        }

        com.pocketmedia.app.server.ServerManager.getInstance(this).startServer();

        com.pocketmedia.app.audit.ActivityLogManager.logEvent(this, "APP_OPENED", 0, "Host Phone", "127.0.0.1", "APP_LIFECYCLE", "SUCCESS", "Main activity opened");
    }

    @Override
    protected void onDestroy() {
        com.pocketmedia.app.audit.ActivityLogManager.logEvent(this, "APP_CLOSED", 0, "Host Phone", "127.0.0.1", "APP_LIFECYCLE", "SUCCESS", "Main activity closed / exited");
        super.onDestroy();
    }
}
