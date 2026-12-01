package travel.tripforge.cars.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Generates a deterministic test catalog: car offers spread round-robin over the first N cities. */
public final class CarCatalogGenerator {

    private static final String[] COMPANIES = {"Roadrunner Rentals", "BlueLine Cars", "Metro Drive", "Coastal Auto"};

    private record Category(String name, String model, int passengers, double dailyUsd) {
    }

    private static final Category[] CATEGORIES = {
            new Category("ECONOMY", "Fiat 500 or similar", 4, 32),
            new Category("COMPACT", "VW Golf or similar", 5, 41),
            new Category("MIDSIZE", "Toyota Corolla or similar", 5, 52),
            new Category("SUV", "Toyota RAV4 or similar", 5, 74),
            new Category("VAN", "Ford Transit or similar", 9, 98),
            new Category("PREMIUM", "BMW 5 Series or similar", 5, 125)};

    private CarCatalogGenerator() {
    }

    public static List<CarOffer> generate(SeedProperties p) {
        Random random = new Random(p.randomSeed());
        int cityCount = Math.max(1, Math.min(p.cities(), Cities.ALL.size()));
        List<CarOffer> offers = new ArrayList<>(p.offers());
        for (int i = 0; i < p.offers(); i++) {
            Cities.City city = Cities.ALL.get(i % cityCount);
            Category category = CATEGORIES[random.nextInt(CATEGORIES.length)];
            double rateUsd = category.dailyUsd() * (0.8 + random.nextDouble() * 0.5);
            offers.add(new CarOffer(
                    "CR%05d".formatted(i + 1),
                    COMPANIES[random.nextInt(COMPANIES.length)],
                    city.code(),
                    category.name(),
                    category.model(),
                    category.passengers(),
                    5 + random.nextInt(26),
                    Cities.localAmount(rateUsd, city.currency()),
                    city.currency()));
        }
        return offers;
    }
}
