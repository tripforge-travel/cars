package travel.tripforge.cars.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import travel.tripforge.cars.catalog.CarOffer;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * A car offer as the API returns it. {@code fare} is the base rate per car per day in {@code currency};
 * {@code pickupDate}, {@code dropoffDate}, {@code days} and {@code carsAvailable} are set when dates are given.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CarItem(
        String id,
        String company,
        String city,
        String category,
        String model,
        int passengers,
        BigDecimal fare,
        String currency,
        LocalDate pickupDate,
        LocalDate dropoffDate,
        Integer days,
        Integer carsAvailable) {

    static CarItem of(CarOffer o, LocalDate pickup, LocalDate dropoff, Integer carsAvailable) {
        Integer days = pickup == null ? null : (int) ChronoUnit.DAYS.between(pickup, dropoff);
        return new CarItem(o.id(), o.company(), o.city(), o.category(), o.model(), o.passengers(),
                BigDecimal.valueOf(o.fare()).setScale(2, RoundingMode.HALF_UP), o.currency(),
                pickup, dropoff, days, carsAvailable);
    }
}
