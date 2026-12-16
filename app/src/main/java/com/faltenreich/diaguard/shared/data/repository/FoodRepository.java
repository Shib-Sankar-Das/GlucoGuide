package com.faltenreich.diaguard.shared.data.repository;

import android.content.Context;

import com.faltenreich.diaguard.feature.food.networking.OpenFoodFactsService;
import com.faltenreich.diaguard.feature.food.search.FoodSearchListItem;
import com.faltenreich.diaguard.feature.preference.data.PreferenceStore;
import com.faltenreich.diaguard.shared.data.async.DataCallback;
import com.faltenreich.diaguard.shared.data.async.DataLoader;
import com.faltenreich.diaguard.shared.data.async.DataLoaderListener;
import com.faltenreich.diaguard.shared.data.database.dao.BaseDao;
import com.faltenreich.diaguard.shared.data.database.dao.FoodDao;
import com.faltenreich.diaguard.shared.data.database.dao.FoodEatenDao;
import com.faltenreich.diaguard.shared.data.database.entity.Food;
import com.faltenreich.diaguard.shared.data.database.entity.FoodEaten;
import com.faltenreich.diaguard.shared.data.primitive.StringUtils;
import com.faltenreich.diaguard.shared.networking.NetworkingUtils;

import java.util.ArrayList;
import java.util.List;

public class FoodRepository {

    private static final long LATEST_FOOD_EATEN_COUNT = BaseDao.PAGE_SIZE;

    public interface SearchCallback {
        /** @param isComplete False if the online database should have been searched as well, but did not respond */
        void onResult(List<FoodSearchListItem> items, boolean isComplete);
    }

    private static FoodRepository instance;

    public static FoodRepository getInstance() {
        if (instance == null) {
            instance = new FoodRepository();
        }
        return instance;
    }

    private FoodRepository() {}

    public void search(Context context, String query, int page, SearchCallback callback) {
        if (page == 0
            && !StringUtils.isBlank(query)
            && PreferenceStore.getInstance().showBrandedFood()
            && NetworkingUtils.isOnline(context)
        ) {
            searchOnline(context, query, page, food ->
                searchOffline(context, query, page, items -> callback.onResult(items, food != null)));
        } else {
            searchOffline(context, query, page, items -> callback.onResult(items, true));
        }
    }

    /** The result is null if the service did not respond. */
    private void searchOnline(Context context, String query, int page, DataCallback<List<Food>> callback) {
        OpenFoodFactsService.getInstance().search(query, page, (dto) -> {
            if (dto == null) {
                callback.onResult(null);
                return;
            }
            if (dto.products == null || dto.products.isEmpty()) {
                callback.onResult(new ArrayList<>());
                return;
            }
            DataLoader.getInstance().load(context, new DataLoaderListener<List<Food>>() {
                @Override
                public List<Food> onShouldLoad(Context context) {
                    return FoodDao.getInstance().createOrUpdate(dto);
                }
                @Override
                public void onDidLoad(List<Food> data) {
                    callback.onResult(data);
                }
            });
        });
    }

    private void searchOffline(Context context, String query, int page, DataCallback<List<FoodSearchListItem>> callback) {
        DataLoader.getInstance().load(context, new DataLoaderListener<List<FoodSearchListItem>>() {
            @Override
            public List<FoodSearchListItem> onShouldLoad(Context context) {
                List<FoodSearchListItem> items = new ArrayList<>();

                boolean showCustomFood = PreferenceStore.getInstance().showCustomFood();
                boolean showCommonFood = PreferenceStore.getInstance().showCommonFood();
                boolean showBrandedFood = PreferenceStore.getInstance().showBrandedFood();

                boolean hasQuery = query != null && query.length() > 0;
                if (page == 0 && !hasQuery) {
                    List<FoodEaten> foodEatenList = FoodEatenDao.getInstance().getLatest(LATEST_FOOD_EATEN_COUNT);
                    for (FoodEaten foodEaten : foodEatenList) {
                        // Changing the language used to delete food that was still part of a meal
                        if (foodEaten.getFood() != null) {
                            items.add(new FoodSearchListItem(foodEaten));
                        }
                    }
                }

                List<Food> foodList = FoodDao.getInstance().search(query, page, showCustomFood, showCommonFood, showBrandedFood);
                for (Food food : foodList) {
                    items.add(new FoodSearchListItem(food));
                }
                return items;
            }
            @Override
            public void onDidLoad(List<FoodSearchListItem> data) {
                callback.onResult(data);
            }
        });
    }
}
