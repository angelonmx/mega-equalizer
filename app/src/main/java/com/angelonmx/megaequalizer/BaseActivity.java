package com.angelonmx.megaequalizer;

import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.GravityCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.navigation.NavigationView;

/** Shared edge-to-edge, accessible drawer and toolbar behavior. */
public abstract class BaseActivity extends AppCompatActivity {

    private boolean edgeToEdgeConfigured;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        MegaApp.applyActivityAppearance(this);
        super.onCreate(savedInstanceState);
    }

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        configureEdgeToEdge();
    }

    @Override
    public void setContentView(View view) {
        super.setContentView(view);
        configureEdgeToEdge();
    }

    protected void configureEdgeToEdge() {
        if (edgeToEdgeConfigured) {
            return;
        }
        View root = findViewById(R.id.root);
        if (root == null) {
            return;
        }
        edgeToEdgeConfigured = true;
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        boolean dark = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), root);
        controller.setAppearanceLightStatusBars(!dark);
        controller.setAppearanceLightNavigationBars(!dark);

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            view.setPadding(
                    bars.left,
                    bars.top,
                    bars.right,
                    Math.max(bars.bottom, ime.bottom)
            );
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(root);
    }

    protected MaterialToolbar setupBackToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setNavigationContentDescription(R.string.back);
            toolbar.setNavigationOnClickListener(view -> getOnBackPressedDispatcher().onBackPressed());
        }
        return toolbar;
    }

    /**
     * Barra de una pantalla de categoría de Ajustes: flecha Atrás con su etiqueta,
     * el título de la categoría y el foco inicial para que TalkBack lo lea al entrar.
     */
    protected MaterialToolbar setupCategoryToolbar(int titleRes) {
        MaterialToolbar toolbar = setupBackToolbar();
        if (toolbar != null) {
            toolbar.setTitle(titleRes);
            toolbar.setContentDescription(getString(titleRes));
            toolbar.setFocusable(true);
            toolbar.setFocusableInTouchMode(true);
            toolbar.requestFocus();
        }
        return toolbar;
    }

    protected MaterialToolbar setupDrawerToolbar(int activeNavId) {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        View root = findViewById(R.id.root);
        if (toolbar == null || !(root instanceof ViewGroup)) {
            return toolbar;
        }
        ViewGroup rootGroup = (ViewGroup) root;
        if (drawerLayout == null) {
            View existingDrawer = rootGroup.findViewById(R.id.drawerLayout);
            if (existingDrawer instanceof DrawerLayout) {
                drawerLayout = (DrawerLayout) existingDrawer;
                navigationView = drawerLayout.findViewById(R.id.navigationView);
            } else if (rootGroup.getChildCount() > 0) {
                View contentChild = rootGroup.getChildAt(0);
                rootGroup.removeView(contentChild);

                DrawerLayout createdDrawer = new DrawerLayout(this);
                createdDrawer.setId(R.id.drawerLayout);
                createdDrawer.setLayoutParams(new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                ));
                createdDrawer.addView(contentChild, new DrawerLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                ));

                NavigationView nav = new NavigationView(this);
                nav.setId(R.id.navigationView);
                DrawerLayout.LayoutParams navParams = new DrawerLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        GravityCompat.START
                );
                nav.setLayoutParams(navParams);
                nav.inflateHeaderView(R.layout.nav_header);
                nav.inflateMenu(R.menu.menu_drawer);
                createdDrawer.addView(nav);

                rootGroup.addView(createdDrawer);
                drawerLayout = createdDrawer;
                navigationView = nav;
            }
        }

        if (drawerLayout != null && navigationView != null) {
            if (activeNavId != 0) {
                navigationView.setCheckedItem(activeNavId);
            }
            toolbar.setNavigationIcon(R.drawable.ic_equalizer);
            toolbar.setNavigationContentDescription(R.string.nav_drawer_open);
            toolbar.setNavigationOnClickListener(v -> {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                    announce(getString(R.string.nav_drawer_close));
                } else {
                    drawerLayout.openDrawer(GravityCompat.START);
                    announce(getString(R.string.nav_drawer_open));
                }
            });
            navigationView.setNavigationItemSelectedListener(item -> {
                int id = item.getItemId();
                drawerLayout.closeDrawer(GravityCompat.START);
                if (id == activeNavId) {
                    return true;
                }
                Intent target = null;
                if (id == R.id.nav_home) {
                    target = new Intent(this, MainActivity.class)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                } else if (id == R.id.nav_presets) {
                    target = new Intent(this, PresetListActivity.class);
                } else if (id == R.id.nav_devices) {
                    target = new Intent(this, DevicesActivity.class);
                } else if (id == R.id.nav_apps) {
                    target = new Intent(this, AppsActivity.class);
                } else if (id == R.id.nav_settings) {
                    target = new Intent(this, SettingsActivity.class);
                } else if (id == R.id.nav_updates) {
                    target = new Intent(this, UpdatesActivity.class);
                } else if (id == R.id.nav_about) {
                    target = new Intent(this, AboutActivity.class);
                }
                if (target != null) {
                    startActivity(target);
                    if (!(this instanceof MainActivity)) {
                        finish();
                    }
                    return true;
                }
                return false;
            });
        }
        return toolbar;
    }

    /** Informational announcement; silenced when the user prefers reduced announcements. */
    protected void announce(CharSequence text) {
        if (!com.angelonmx.megaequalizer.data.PresetRepository.get(this)
                .isVerboseAnnouncements()) {
            return;
        }
        announceEssential(text);
    }

    /** Important confirmation (saved, assigned, deleted); always spoken. */
    protected void announceEssential(CharSequence text) {
        View root = findViewById(R.id.root);
        if (root != null) {
            root.announceForAccessibility(text);
        }
    }
}
