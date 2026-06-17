package com.group3.lostnfoundapplication.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.activities.LoginActivity;
import com.group3.lostnfoundapplication.activities.ProfileClaimsFragment;
import com.group3.lostnfoundapplication.activities.ProfilePostsFragment;
import com.group3.lostnfoundapplication.utils.SessionManager;

/**
 * Fragment for the Manage tab in bottom navigation.
 * Shows a ViewPager2 with My Posts and My Claims tabs.
 * When not logged in, shows a login prompt instead.
 */
public class ManageFragment extends Fragment {

    private static final String TAG = "ManageFragment";

    private LinearLayout layoutManageHeader;
    private LinearLayout layoutLoginPrompt;
    private LinearLayout layoutManageContent;
    
    private ViewPager2 viewPager;
    private TabLayout tabLayout;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_manage, container, false);

        bindViews(view);
        wireListeners(view);

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh login state each time tab is shown
        updateLoginState();
    }

    private void bindViews(View view) {
        layoutManageHeader  = view.findViewById(R.id.layoutManageHeader);
        layoutLoginPrompt   = view.findViewById(R.id.layoutLoginPrompt);
        layoutManageContent = view.findViewById(R.id.layoutManageContent);
        
        viewPager           = view.findViewById(R.id.viewPager);
        tabLayout           = view.findViewById(R.id.tabLayout);
    }

    private void wireListeners(View view) {
        // Login prompt button
        View btnLoginPrompt = view.findViewById(R.id.btnLoginPrompt);
        if (btnLoginPrompt != null) {
            btnLoginPrompt.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), LoginActivity.class);
                intent.putExtra("is_from_protected_action", true);
                startActivity(intent);
            });
        }
    }

    private void updateLoginState() {
        if (SessionManager.isLoggedIn(requireContext())) {
            // Show manage content
            layoutLoginPrompt.setVisibility(View.GONE);
            layoutManageHeader.setVisibility(View.VISIBLE);
            layoutManageContent.setVisibility(View.VISIBLE);

            setupViewPager();
        } else {
            // Show login prompt, hide manage content
            layoutLoginPrompt.setVisibility(View.VISIBLE);
            layoutManageHeader.setVisibility(View.GONE);
            layoutManageContent.setVisibility(View.GONE);
        }
    }

    private void setupViewPager() {
        if (viewPager.getAdapter() != null) return; // Already setup

        viewPager.setAdapter(new ManagePagerAdapter(this));
        viewPager.setOffscreenPageLimit(2);

        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            switch (position) {
                case 0: tab.setText(getString(R.string.profile_tab_posts));  break;
                case 1: tab.setText(getString(R.string.profile_tab_claims)); break;
            }
        }).attach();
    }

    // ── ViewPager2 adapter ───────────────────────────────────────────────────

    private static class ManagePagerAdapter extends FragmentStateAdapter {

        ManagePagerAdapter(@NonNull Fragment fragment) {
            super(fragment);
        }

        @Override
        public int getItemCount() { return 2; }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0:  return new ProfilePostsFragment();
                case 1:  return new ProfileClaimsFragment();
                default: return new Fragment();
            }
        }
    }
}
