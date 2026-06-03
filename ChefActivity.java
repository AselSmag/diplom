package com.example.bite;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class ChefActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chef);

        BottomNavigationView bottomNav = findViewById(R.id.chef_bottom_navigation);

        if (savedInstanceState == null)
            loadFragment(new OrdersFragment());

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment fragment = null;
            int id = item.getItemId();

            if (id == R.id.nav_orders)
                fragment = new OrdersFragment();
            else if (id == R.id.nav_stoplist)
                fragment = new StopListFragment();
            else if (id == R.id.nav_chef_profile)
                fragment = new ChefProfileFragment();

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
                .replace(R.id.chef_fragment_container, fragment)
                .commit();
    }
}