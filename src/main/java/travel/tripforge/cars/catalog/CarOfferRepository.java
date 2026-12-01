package travel.tripforge.cars.catalog;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CarOfferRepository extends MongoRepository<CarOffer, String> {

    List<CarOffer> findByCity(String city, Pageable page);
}
