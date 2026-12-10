package com.fxnl.launcher.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.MenuItem;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import com.fxnl.launcher.R;
import com.fxnl.launcher.app.FXNLApplication;
import com.fxnl.launcher.settings.SettingsManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.navigation.NavigationView;

public class MainActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {
    private DrawerLayout drawerLayout;
    private MaterialToolbar toolbar;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(FXNLApplication.applyLocale(newBase,
                SettingsManager.getInstance(newBase).getLanguageCode()));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navView = findViewById(R.id.nav_view);
        navView.setNavigationItemSelectedListener(this);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar, R.string.app_name, R.string.app_name);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        if (savedInstanceState == null) {
            openFragment(new HomeFragment(), getString(R.string.nav_home));
            navView.setCheckedItem(R.id.nav_home);
        }
    }

    public void openFragment(Fragment fragment, String title) {
        if (toolbar != null) toolbar.setTitle(title);
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.nav_home) openFragment(new HomeFragment(), getString(R.string.nav_home));
        else if (id == R.id.nav_versions) openFragment(new VersionsFragment(), getString(R.string.nav_versions));
        else if (id == R.id.nav_installations) openFragment(new InstallationsFragment(), getString(R.string.nav_installations));
        else if (id == R.id.nav_accounts) openFragment(new AccountsFragment(), getString(R.string.nav_accounts));
        else if (id == R.id.nav_mods) openFragment(new ModsFragment(), getString(R.string.nav_mods));
        else if (id == R.id.nav_modpacks) openFragment(new ModpacksFragment(), getString(R.string.nav_modpacks));
        else if (id == R.id.nav_resource_packs) openFragment(new ResourcePacksFragment(), getString(R.string.nav_resource_packs));
        else if (id == R.id.nav_shader_packs) openFragment(new ShaderPacksFragment(), getString(R.string.nav_shader_packs));
        else if (id == R.id.nav_controls) openFragment(new ControlsFragment(), getString(R.string.nav_controls));
        else if (id == R.id.nav_graphics) openFragment(new GraphicsFragment(), getString(R.string.nav_graphics));
        else if (id == R.id.nav_settings) openFragment(new SettingsFragment(), getString(R.string.nav_settings));
        else if (id == R.id.nav_downloads) openFragment(new DownloadsFragment(), getString(R.string.nav_downloads));
        else if (id == R.id.nav_logs) openFragment(new LogsFragment(), getString(R.string.nav_logs));
        else if (id == R.id.nav_about) openFragment(new AboutFragment(), getString(R.string.nav_about));
        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }
}
