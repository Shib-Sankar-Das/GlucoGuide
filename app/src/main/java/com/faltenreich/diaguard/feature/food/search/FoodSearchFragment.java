package com.faltenreich.diaguard.feature.food.search;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.databinding.FragmentFoodSearchBinding;
import com.faltenreich.diaguard.databinding.ViewStateBinding;
import com.faltenreich.diaguard.feature.food.detail.FoodDetailFragment;
import com.faltenreich.diaguard.feature.food.edit.FoodEditFragment;
import com.faltenreich.diaguard.feature.navigation.FabDescribing;
import com.faltenreich.diaguard.feature.navigation.FabDescription;
import com.faltenreich.diaguard.feature.navigation.FabProperties;
import com.faltenreich.diaguard.feature.navigation.SearchOwner;
import com.faltenreich.diaguard.feature.navigation.SearchProperties;
import com.faltenreich.diaguard.feature.navigation.Searching;
import com.faltenreich.diaguard.feature.navigation.ToolbarDescribing;
import com.faltenreich.diaguard.feature.navigation.ToolbarProperties;
import com.faltenreich.diaguard.feature.preference.data.PreferenceStore;
import com.faltenreich.diaguard.feature.preference.food.FoodPreferenceFragment;
import com.faltenreich.diaguard.shared.data.database.dao.FoodDao;
import com.faltenreich.diaguard.shared.data.database.entity.Food;
import com.faltenreich.diaguard.shared.data.primitive.StringUtils;
import com.faltenreich.diaguard.shared.data.repository.FoodRepository;
import com.faltenreich.diaguard.shared.event.Events;
import com.faltenreich.diaguard.shared.event.data.FoodDeletedEvent;
import com.faltenreich.diaguard.shared.event.data.FoodSavedEvent;
import com.faltenreich.diaguard.shared.event.ui.FoodSearchedEvent;
import com.faltenreich.diaguard.shared.event.ui.FoodSelectedEvent;
import com.faltenreich.diaguard.shared.networking.NetworkingUtils;
import com.faltenreich.diaguard.shared.view.ViewUtils;
import com.faltenreich.diaguard.shared.view.fragment.BaseFragment;
import com.faltenreich.diaguard.shared.view.recyclerview.decoration.VerticalDividerItemDecoration;
import com.faltenreich.diaguard.shared.view.recyclerview.pagination.EndlessRecyclerViewScrollListener;
import com.faltenreich.diaguard.shared.view.search.SearchViewAction;
import com.faltenreich.diaguard.shared.view.search.SearchViewListener;

import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.List;

public class FoodSearchFragment
    extends BaseFragment<FragmentFoodSearchBinding>
    implements ToolbarDescribing, FabDescribing, Searching, SearchViewListener {

    public static final String FINISH_ON_SELECTION = "finishOnSelection";

    private TextView unitLabel;
    private SwipeRefreshLayout swipeRefreshLayout;

    private RecyclerView listView;
    private FoodSearchListAdapter listAdapter;
    private LinearLayoutManager listLayoutManager;

    private ViewStateBinding emptyView;

    private int currentPage;
    private int searchCount;
    private boolean isComplete = true;
    private boolean finishOnSelection;

    /** Food can be changed on other pages while this one is in the background */
    private final FoodListener foodListener = new FoodListener();
    private boolean isOutdated;
    @Nullable private Food deletedFood;
    @Nullable private Food addedFood;

    public static FoodSearchFragment newInstance(boolean finishOnSelection) {
        FoodSearchFragment fragment = new FoodSearchFragment();
        Bundle arguments = new Bundle();
        arguments.putBoolean(FINISH_ON_SELECTION, finishOnSelection);
        fragment.setArguments(arguments);
        return fragment;
    }

    public static FoodSearchFragment newInstance() {
        return newInstance(false);
    }

    @Override
    protected FragmentFoodSearchBinding createBinding(LayoutInflater layoutInflater) {
        return FragmentFoodSearchBinding.inflate(layoutInflater);
    }

    @Override
    public ToolbarProperties getToolbarProperties() {
        return new ToolbarProperties.Builder().build();
    }

    @Override
    public SearchProperties getSearchProperties() {
        return new SearchProperties.Builder(this)
            .setHint(getString(R.string.food_search))
            .setAction(new SearchViewAction(R.drawable.ic_more_vertical, R.string.menu_open, (view) -> openSettings()))
            .setSuggestions(PreferenceStore.getInstance().getInputQueries())
            .build();
    }

    @Override
    public FabDescription getFabDescription() {
        return new FabDescription(FabProperties.addButton(R.string.food_new, (view) -> createFood()), true);
    }

    @Override
    @Nullable
    public SearchOwner getSearchOwner() {
        return (SearchOwner) getActivity();
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestArguments();
        init();
        Events.register(foodListener);
    }

    @Override
    public void onDestroy() {
        Events.unregister(foodListener);
        super.onDestroy();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        boolean isRecreated = listView != null;

        bindViews();
        initLayout();

        if (!isRecreated && getSearchOwner() != null) {
            getSearchOwner().setSearchQuery(null, false);
            newSearch();
        } else if (isOutdated) {
            newSearch();
        } else {
            invalidateEmptyView();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        Events.register(this);
        if (deletedFood != null) {
            showDeletion(deletedFood);
        } else if (addedFood != null) {
            showAddition(addedFood);
        }
    }

    @Override
    public void onPause() {
        Events.unregister(this);
        super.onPause();
    }

    private void requestArguments() {
        finishOnSelection = getArguments() != null && getArguments().getBoolean(FINISH_ON_SELECTION);
    }

    private void init() {
        listAdapter = new FoodSearchListAdapter(getContext());
    }

    private void bindViews() {
        unitLabel = getBinding().unitLabel;
        swipeRefreshLayout = getBinding().swipeRefreshLayout;
        listView = getBinding().listView;
        emptyView = getBinding().emptyView;
        emptyView.stateProgress.setVisibility(View.GONE);
    }

    private void initLayout() {
        unitLabel.setText(PreferenceStore.getInstance().getLabelForMealPer100g(requireContext()));

        swipeRefreshLayout.setColorSchemeResources(R.color.primary);
        swipeRefreshLayout.setOnRefreshListener(this::newSearch);

        listLayoutManager = new LinearLayoutManager(getContext());
        EndlessRecyclerViewScrollListener listScrollListener = new EndlessRecyclerViewScrollListener(listLayoutManager) {
            @Override
            public void onLoadMore(int page, int totalItemsCount, RecyclerView view) {
                continueSearch();
            }
        };

        listView.setLayoutManager(listLayoutManager);
        listView.addItemDecoration(new VerticalDividerItemDecoration(getContext()));
        listView.setAdapter(listAdapter);
        listView.addOnScrollListener(listScrollListener);
    }

    private void invalidateEmptyView() {
        if (listAdapter.getItemCount() == 0) {
            showEmptyList();
        } else {
            hideEmptyList();
        }
    }

    private void newSearch() {
        swipeRefreshLayout.setRefreshing(true);
        hideEmptyList();

        currentPage = 0;
        searchCount++;
        isOutdated = false;
        isComplete = true;

        clear();
        continueSearch();
    }

    private void continueSearch() {
        if (!isAdded() || getSearchOwner() == null) {
            return;
        }
        String query = getSearchOwner().getSearchQuery();
        int currentSearch = searchCount;
        FoodRepository.getInstance().search(getContext(), query, currentPage, (items, isPageComplete) -> {
            // Answers to a previous query may arrive late
            if (currentSearch == searchCount) {
                isComplete &= isPageComplete;
                addItems(items);
            }
        });
    }

    private void addItems(List<FoodSearchListItem> items) {
        if (!isAdded()) {
            return;
        }
        boolean hasItems = items.size() > 0;
        if (hasItems) {
            int oldSize = listAdapter.getItemCount();
            int newCount = 0;
            for (FoodSearchListItem item : items) {
                if (!listAdapter.getItems().contains(item)) {
                    listAdapter.addItem(item);
                    newCount++;
                }
            }
            listAdapter.notifyItemRangeInserted(oldSize, newCount);

            currentPage++;
            continueSearch();
        } else {
            swipeRefreshLayout.setRefreshing(false);
            invalidateEmptyView();
            if (!isComplete && listAdapter.getItemCount() > 0) {
                ViewUtils.showSnackbar(getView(), getString(R.string.food_service_incomplete), R.string.try_again, view -> newSearch());
            }
        }
    }

    private void removeItem(Food food) {
        for (int position = 0; position < listAdapter.getItemCount(); position++) {
            FoodSearchListItem listItem = listAdapter.getItem(position);
            if (listItem.getFood().equals(food)) {
                listAdapter.removeItem(position);
                listAdapter.notifyItemRemoved(position);
                break;
            }
        }
    }

    private void clear() {
        int oldCount = listAdapter.getItemCount();
        listAdapter.clear();
        listAdapter.notifyItemRangeRemoved(0, oldCount);
    }

    private void showEmptyList() {
        if (getContext() == null || getSearchOwner() == null) {
            return;
        }
        if (StringUtils.isBlank(getSearchOwner().getSearchQuery())) {
            showError(R.drawable.care_ic_settings, R.string.error_no_data, R.string.error_no_data_settings_desc, R.string.settings_open, this::openSettings);
        } else if (!NetworkingUtils.isOnline(getContext())) {
            showError(R.drawable.care_ic_cloud_off, R.string.error_no_connection, R.string.error_no_connection_desc, R.string.try_again, this::newSearch);
        } else if (!isComplete) {
            showError(R.drawable.care_ic_cloud_off, R.string.food_service_error, R.string.food_service_error_text, R.string.try_again, this::newSearch);
        } else {
            showError(R.drawable.care_ic_no_food, R.string.error_no_data, R.string.error_no_data_desc, R.string.food_add_desc, this::createFood);
        }
    }

    private void hideEmptyList() {
        emptyView.getRoot().setVisibility(View.GONE);
    }

    private void showError(@DrawableRes int icon, @StringRes int title, @StringRes int text, @StringRes int action, Runnable onAction) {
        emptyView.getRoot().setVisibility(View.VISIBLE);
        emptyView.stateIcon.setImageResource(icon);
        emptyView.stateTitle.setText(title);
        emptyView.stateText.setText(text);
        emptyView.stateAction.setText(action);
        emptyView.stateAction.setOnClickListener(view -> onAction.run());
    }

    private void openSettings() {
        openFragment(new FoodPreferenceFragment(), true);
    }

    private void openFood(Food food) {
        openFragment(FoodDetailFragment.newInstance(food.getId()), true);
    }

    private void createFood() {
        openFragment(new FoodEditFragment(), true);
    }

    private void showDeletion(Food food) {
        deletedFood = null;
        ViewUtils.showSnackbar(requireView(), getString(R.string.food_deleted), v -> {
            food.setDeletedAt(null);
            FoodDao.getInstance().createOrUpdate(food);
            Events.post(new FoodSavedEvent(food, false));
        });
    }

    /** New food may be far down the list */
    private void showAddition(Food food) {
        addedFood = null;
        ViewUtils.showSnackbar(
            requireView(),
            getString(R.string.food_saved, food.getName()),
            finishOnSelection ? R.string.food_use : R.string.food_open,
            v -> Events.post(new FoodSelectedEvent(food)));
    }

    /** Must be public for the event bus */
    public class FoodListener {

        @Subscribe(threadMode = ThreadMode.MAIN)
        public void onEvent(FoodSavedEvent event) {
            if (isResumed()) {
                newSearch();
            } else {
                isOutdated = true;
                addedFood = event.isNew ? event.context : null;
            }
        }

        @Subscribe(threadMode = ThreadMode.MAIN)
        public void onEvent(FoodDeletedEvent event) {
            removeItem(event.context);
            if (isResumed()) {
                showDeletion(event.context);
            } else {
                deletedFood = event.context;
            }
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEvent(FoodSelectedEvent event) {
        if (finishOnSelection) {
            finish();
            Events.post(new FoodSearchedEvent(event.context));
        } else {
            openFood(event.context);
        }
    }

    @Override
    public void onQueryChanged(String query) {
        PreferenceStore.getInstance().addInputQuery(query);
        newSearch();
    }

    @Override
    public void onQueryClosed() {
        finish();
    }
}
