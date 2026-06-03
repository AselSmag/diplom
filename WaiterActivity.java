package com.example.bite;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class WaiterActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_waiter);

        BottomNavigationView bottomNav = findViewById(R.id.waiter_bottom_navigation);

        if (savedInstanceState == null)
            loadFragment(new HallFragment());

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment fragment = null;
            int id = item.getItemId();

            if (id == R.id.nav_hall)
                fragment = new HallFragment();
            else if (id == R.id.nav_calls)
                fragment = new CallsFragment();
            else if (id == R.id.nav_waiter_profile)
                fragment = new WaiterProfileFragment();

            if (fragment != null) {
                loadFragment(fragment);
                return true;
            }
            return false;
        });
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.waiter_fragment_container, fragment)
                .commit();
    }

    public void switchTab(int menuItemId) {
        BottomNavigationView bottomNav = findViewById(R.id.waiter_bottom_navigation);
        bottomNav.setSelectedItemId(menuItemId);
    }
}