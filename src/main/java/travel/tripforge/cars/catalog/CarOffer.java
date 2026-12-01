package travel.tripforge.cars.catalog;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * A rental car offer: a car category from one company at one city, with {@code units} cars available per day.
 *
 * @param fare base rate per car per day, in {@code currency} (the city's currency)
 */
@Document("car_offers")
@CompoundIndex(name = "city_fare", def = "{'city': 1, 'fare': 1}")
public record CarOffer(
        @Id String id,
        String company,
        String city,
        String category,
        String model,
        int passengers,
        int units,
        double fare,
        String currency) {
}
