package travel.tripforge.cars.catalog;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.BulkOperationException;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/** Loads the test catalog on first start, when the car offers collection is empty. */
@Component
public class CatalogSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogSeeder.class);
    private static final int BATCH = 1000;

    private final MongoTemplate mongo;
    private final SeedProperties properties;

    public CatalogSeeder(MongoTemplate mongo, SeedProperties properties) {
        this.mongo = mongo;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.enabled()) {
            return;
        }
        long existing = mongo.estimatedCount(CarOffer.class);
        if (existing > 0) {
            log.info("Car catalog has {} offers; not seeding", existing);
            return;
        }
        List<CarOffer> offers = CarCatalogGenerator.generate(properties);
        log.info("Seeding car catalog: {} offers in {} cities", offers.size(), properties.cities());
        for (int i = 0; i < offers.size(); i += BATCH) {
            List<CarOffer> batch = offers.subList(i, Math.min(offers.size(), i + BATCH));
            try {
                mongo.bulkOps(BulkOperations.BulkMode.UNORDERED, CarOffer.class).insert(batch).execute();
            } catch (BulkOperationException | DuplicateKeyException e) {
                // Another replica is seeding at the same time; ids are deterministic, so duplicates are harmless.
                log.info("Some offers already existed while seeding ({})", e.getClass().getSimpleName());
            }
        }
    }
}
