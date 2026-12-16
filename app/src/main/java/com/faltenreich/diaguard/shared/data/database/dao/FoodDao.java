package com.faltenreich.diaguard.shared.data.database.dao;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.faltenreich.diaguard.feature.datetime.DateTimeUtils;
import com.faltenreich.diaguard.feature.food.FoodUtils;
import com.faltenreich.diaguard.feature.food.networking.dto.ProductDto;
import com.faltenreich.diaguard.feature.food.networking.dto.SearchResponseDto;
import com.faltenreich.diaguard.shared.Helper;
import com.faltenreich.diaguard.shared.data.database.entity.BaseEntity;
import com.faltenreich.diaguard.shared.data.database.entity.BaseServerEntity;
import com.faltenreich.diaguard.shared.data.database.entity.Food;
import com.faltenreich.diaguard.shared.data.database.entity.FoodEaten;
import com.faltenreich.diaguard.shared.data.primitive.StringUtils;
import com.j256.ormlite.field.SqlType;
import com.j256.ormlite.stmt.DeleteBuilder;
import com.j256.ormlite.stmt.QueryBuilder;
import com.j256.ormlite.stmt.SelectArg;
import com.j256.ormlite.stmt.Where;

import org.joda.time.DateTime;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class FoodDao extends BaseServerDao<Food> {

    private static final String TAG = FoodDao.class.getSimpleName();

    private static FoodDao instance;

    public static FoodDao getInstance() {
        if (instance == null) {
            instance = new FoodDao();
        }
        return instance;
    }

    private FoodDao() {
        super(Food.class);
    }

    @Override
    public List<Food> getAll() {
        try {
            return getQueryBuilder()
                .orderBy(Food.Column.NAME, true)
                .orderBy(Food.Column.UPDATED_AT, false)
                .where().eq(Food.Column.LANGUAGE_CODE, Helper.getLanguageCode())
                .query();
        } catch (SQLException exception) {
            Log.e(TAG, exception.toString());
            return new ArrayList<>();
        }
    }

    /** Food that has been added by the user, in every language */
    public List<Food> getAllFromUser() {
        try {
            return getQueryBuilder()
                .orderBy(Food.Column.NAME, true)
                .where().isNull(Food.Column.LABELS)
                .and().isNull(BaseServerEntity.Column.SERVER_ID)
                .and().isNull(Food.Column.DELETED_AT)
                .query();
        } catch (SQLException exception) {
            Log.e(TAG, exception.toString());
            return new ArrayList<>();
        }
    }

    public List<Food> getAllCommon() {
        try {
            return getQueryBuilder()
                .orderBy(Food.Column.UPDATED_AT, true)
                .where().isNotNull(Food.Column.LABELS)
                .and().isNull(BaseServerEntity.Column.SERVER_ID)
                .query();
        } catch (SQLException exception) {
            Log.e(TAG, exception.toString());
            return new ArrayList<>();
        }
    }

    /** Makes room for the common food of another language, but keeps custom food and everything that is part of a meal. */
    public void deleteUnusedCommon() {
        try {
            QueryBuilder<FoodEaten, Long> usedFood = FoodEatenDao.getInstance().getQueryBuilder();
            usedFood.selectColumns(FoodEaten.Column.FOOD).where().isNotNull(FoodEaten.Column.FOOD);
            DeleteBuilder<Food, Long> deleteBuilder = getDeleteBuilder();
            deleteBuilder.where().isNotNull(Food.Column.LABELS)
                .and().isNull(BaseServerEntity.Column.SERVER_ID)
                .and().notIn(BaseEntity.Column.ID, usedFood);
            deleteBuilder.delete();
        } catch (SQLException exception) {
            Log.e(TAG, exception.toString());
        }
    }

    private void cascadeFoodEaten(Food food) {
        List<FoodEaten> foodEatenList = FoodEatenDao.getInstance().getAll(food);
        for (FoodEaten foodEaten : foodEatenList) {
            FoodEatenDao.getInstance().delete(foodEaten);
        }
    }

    @Override
    public int delete(Food object) {
        cascadeFoodEaten(object);
        return super.delete(object);
    }

    @Override
    public int delete(List<Food> objects) {
        for (Food food : objects) {
            cascadeFoodEaten(food);
        }
        return super.delete(objects);
    }

    public Food get(String name) {
        try {
            return getQueryBuilder()
                .where().eq(Food.Column.NAME, new SelectArg(name))
                .queryForFirst();
        } catch (SQLException exception) {
            Log.e(TAG, exception.toString());
            return null;
        }
    }

    public List<Food> search(
        String query,
        long page,
        boolean showCustomFood,
        boolean showCommonFood,
        boolean showBrandedFood
    ) {
        if (!showCustomFood && !showCommonFood && !showBrandedFood) {
            return new ArrayList<>();
        }

        try {
            QueryBuilder<Food, Long> queryBuilder = getQueryBuilder();
            boolean hasQuery = !StringUtils.isBlank(query);
            if (hasQuery) {
                // The best matches come first, for example "Banana" and "Banana, raw" before "Banana bread",
                // and basic food before products of a brand
                String name = query.trim();
                queryBuilder
                    .orderByRaw(
                        String.format("CASE WHEN %1$s LIKE ? OR %1$s LIKE ? THEN 0 WHEN %1$s LIKE ? THEN 1 ELSE 2 END", Food.Column.NAME),
                        new SelectArg(SqlType.STRING, name),
                        new SelectArg(SqlType.STRING, name + ",%"),
                        new SelectArg(SqlType.STRING, name + "%"))
                    .orderByRaw(Food.Column.SERVER_ID + " IS NULL DESC");
            }
            queryBuilder
                .orderByRaw(String.format("%s COLLATE NOCASE", Food.Column.NAME))
                .orderBy(Food.Column.UPDATED_AT, false)
                .offset(page * BaseDao.PAGE_SIZE)
                .limit(BaseDao.PAGE_SIZE);

            Where<Food, Long> where = queryBuilder.where();
            where.isNull(Food.Column.DELETED_AT);

            if (hasQuery) {
                // Every word has to be part of the name or brand, for example "brown rice" of "Brown basmati rice"
                for (String word : query.trim().split("\\s+")) {
                    where.like(Food.Column.NAME, new SelectArg("%" + word + "%"));
                    where.like(Food.Column.BRAND, new SelectArg("%" + word + "%"));
                    where.or(2);
                    where.and(2);
                }
            }

            int whereTypeCount = 0;

            if (showCustomFood) {
                where.isNull(Food.Column.LABELS);
                where.isNull(Food.Column.SERVER_ID);
                where.and(2);
                whereTypeCount++;
            }

            if (showCommonFood) {
                where.isNotNull(Food.Column.LABELS);
                where.isNull(Food.Column.SERVER_ID);
                where.and(2);
                whereTypeCount++;
            }

            if (showBrandedFood) {
                where.isNotNull(Food.Column.SERVER_ID);
                whereTypeCount++;
            }

            where.or(whereTypeCount);
            where.and(2);

            return where.query();

        } catch (SQLException exception) {
            Log.e(TAG, exception.toString());
            return new ArrayList<>();
        }
    }

    public List<Food> createOrUpdate(@NonNull SearchResponseDto dto) {
        String languageCode = Helper.getLanguageCode();
        List<Food> foodList = new ArrayList<>();
        Collections.reverse(dto.products);
        for (ProductDto productDto : dto.products) {
            // Workaround: API returns products in other languages even though defined otherwise through GET parameters
            boolean isSameLanguage = languageCode.equals(productDto.languageCode);
            if (isSameLanguage && productDto.isValid()) {
                Food food = parseFromDto(productDto);
                if (food != null) {
                    foodList.add(0, food);
                }
            }
        }
        FoodDao.getInstance().bulkCreateOrUpdate(foodList);
        return foodList;
    }

    /**
     * Returns the food for a product, for example after scanning its barcode, or null if it lacks essential data.
     * It will only be stored if it has been before, so new food has to be stored by the caller.
     */
    @Nullable
    public Food read(@NonNull ProductDto dto) {
        Food food = dto.isValid() ? parseFromDto(dto) : null;
        return food != null && food.isPersisted() ? createOrUpdate(food) : food;
    }

    @Nullable
    private Food parseFromDto(ProductDto dto) {
        String serverId = dto != null ? dto.getIdentifier() : null;
        if (serverId == null) {
            return null;
        }

        Food food = getByServerId(serverId);
        boolean isNew = food == null;
        if (isNew) {
            food = new Food();
        }

        Float energy;
        if (dto.nutrients.energyInKcal != null) {
            energy = dto.nutrients.energyInKcal;
        } else if (dto.nutrients.energyInKj != null) {
            energy = FoodUtils.parseKjToKcal(dto.nutrients.energyInKj);
        } else {
            energy = null;
        }

        if (isNew || needsUpdate(food, dto)) {
            food.setServerId(serverId);
            food.setName(dto.name);
            food.setBrand(dto.getBrand());
            food.setIngredients(dto.ingredients != null ? dto.ingredients.replaceAll("_", "") : null);
            food.setLabels(dto.getLabels());
            food.setCarbohydrates(dto.nutrients.carbohydrates);
            food.setEnergy(energy);
            food.setFat(dto.nutrients.fat);
            food.setFatSaturated(dto.nutrients.fatSaturated);
            food.setFiber(dto.nutrients.fiber);
            food.setProteins(dto.nutrients.proteins);
            food.setSalt(dto.nutrients.salt);
            food.setSodium(dto.nutrients.sodium);
            food.setSugar(dto.nutrients.sugar);
            Locale locale = dto.languageCode != null ? new Locale(dto.languageCode) : Helper.getLocale();
            food.setLanguageCode(locale.getLanguage());
        }

        return food;
    }

    private boolean needsUpdate(Food food, ProductDto dto) {
        String lastEditDateString = dto.lastEditDates != null && dto.lastEditDates.length > 0 ? dto.lastEditDates[0] : null;
        DateTime lastEditDate = DateTimeUtils.parseFromString(lastEditDateString, ProductDto.DATE_FORMAT);
        return lastEditDate != null && food.getUpdatedAt() != null && food.getUpdatedAt().isBefore(lastEditDate);
    }
}
