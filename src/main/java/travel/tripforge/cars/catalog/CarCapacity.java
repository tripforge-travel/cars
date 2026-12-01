package travel.tripforge.cars.catalog;

import org.springframework.stereotype.Component;
import travel.tripforge.cars.holds.CapacityProvider;

import java.util.OptionalInt;

@Component
public class CarCapacity implements CapacityProvider {

    private final CarOfferRepository offers;

    public CarCapacity(CarOfferRepository offers) {
        this.offers = offers;
    }

    @Override
    public OptionalInt capacityOf(String itemId) {
        return offers.findById(itemId).map(o -> OptionalInt.of(o.units())).orElse(OptionalInt.empty());
    }
}
