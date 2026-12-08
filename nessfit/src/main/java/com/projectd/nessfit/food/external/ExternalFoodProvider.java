package com.projectd.nessfit.food.external;

import java.util.List;

import com.projectd.nessfit.food.domain.FoodSourceProvider;

public interface ExternalFoodProvider {
    FoodSourceProvider provider();

    List<ExternalFoodItem> search(String query, String barcode, int page, int size);

    ExternalFoodItem get(String externalId);
}
