package travel.tripforge.cars.catalog;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class CarCatalogGeneratorTest {

    @Test
    void spreadsTheConfiguredOffersEvenlyOverTheCities() {
        List<CarOffer> offers = CarCatalogGenerator.generate(new SeedProperties(true, 50, 1500, 42));

        assertThat(offers).hasSize(1500);
        assertThat(offers).extracting(CarOffer::id).doesNotHaveDuplicates();
        Map<String, Long> perCity = offers.stream().collect(Collectors.groupingBy(CarOffer::city, Collectors.counting()));
        assertThat(perCity).hasSize(50).containsEntry("NYC", 30L);
        assertThat(offers).allSatisfy(o -> {
            assertThat(o.units()).isBetween(5, 30);
            assertThat(o.fare()).isPositive();
        });
    }

    @Test
    void ratesAreInTheCityCurrency() {
        List<CarOffer> offers = CarCatalogGenerator.generate(new SeedProperties(true, 4, 40, 42));

        assertThat(offers).filteredOn(o -> o.city().equals("TYO")).allMatch(o -> o.currency().equals("JPY"));
    }

    @Test
    void isDeterministic() {
        SeedProperties p = new SeedProperties(true, 10, 100, 7);

        assertThat(CarCatalogGenerator.generate(p)).isEqualTo(CarCatalogGenerator.generate(p));
    }
}
