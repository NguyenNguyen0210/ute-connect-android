package com.ute.connect;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.ute.connect.core.session.SessionManager;
import com.ute.connect.core.utils.Constants;
import com.ute.connect.databinding.ActivityMainBinding;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * [BASE] Single-Activity host managing the 20-screen Navigation Graph,
 * BottomNavigationView (4 tabs), and quick-create FAB (+).
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private NavController navController;

    private static final Set<Integer> AUTH_DESTINATIONS = new HashSet<>(Arrays.asList(
            R.id.loginFragment,
            R.id.registerFragment,
            R.id.verifyEmailFragment,
            R.id.forgotPasswordFragment,
            R.id.resetPasswordFragment,
            R.id.onboardingFragment
    ));

    private static final Set<Integer> FAB_DESTINATIONS = new HashSet<>(Arrays.asList(
            R.id.homeFeedFragment,
            R.id.communitiesFragment,
            R.id.communityDetailFragment
    ));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment == null) {
            return;
        }
        navController = navHostFragment.getNavController();

        // Redirect to Login when not authenticated (and DEV_BYPASS_AUTH is false)
        if (savedInstanceState == null && !SessionManager.isLoggedIn()) {
            NavOptions navOptions = new NavOptions.Builder()
                    .setPopUpTo(R.id.homeFeedFragment, true)
                    .build();
            navController.navigate(R.id.loginFragment, null, navOptions);
        }

        NavigationUI.setupWithNavController(binding.bottomNavigation, navController);

        binding.fabCreatePost.setOnClickListener(v -> {
            if (navController.getCurrentDestination() != null
                    && navController.getCurrentDestination().getId() != R.id.createPostFragment) {
                Bundle args = null;
                if (navController.getCurrentDestination().getId() == R.id.communityDetailFragment
                        && navController.getCurrentBackStackEntry() != null
                        && navController.getCurrentBackStackEntry().getArguments() != null) {
                    String slug = navController.getCurrentBackStackEntry().getArguments()
                            .getString(Constants.ARG_COMMUNITY_SLUG);
                    if (slug != null && !slug.trim().isEmpty()) {
                        args = new Bundle();
                        args.putString(Constants.ARG_COMMUNITY_SLUG, slug);
                    }
                }
                navController.navigate(R.id.createPostFragment, args);
            }
        });

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            int destId = destination.getId();
            boolean hideBottomNav = AUTH_DESTINATIONS.contains(destId);
            binding.bottomNavigation.setVisibility(hideBottomNav ? View.GONE : View.VISIBLE);
            binding.bottomNavDivider.setVisibility(hideBottomNav ? View.GONE : View.VISIBLE);

            boolean showFab = FAB_DESTINATIONS.contains(destId);
            binding.fabCreatePost.setVisibility(showFab ? View.VISIBLE : View.GONE);
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        return (navController != null && navController.navigateUp()) || super.onSupportNavigateUp();
    }
}
