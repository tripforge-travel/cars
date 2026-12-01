package travel.tripforge.cars.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import travel.tripforge.cars.catalog.CarOffer;
import travel.tripforge.cars.catalog.CarOfferRepository;
import travel.tripforge.cars.holds.HoldExceptions;
import travel.tripforge.cars.holds.HoldService;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/items")
public class ItemsController {

    static final int MAX_DAYS = 30;

    private final CarOfferRepository offers;
    private final HoldService holds;

    public ItemsController(CarOfferRepository offers, HoldService holds) {
        this.offers = offers;
        this.holds = holds;
    }

    /**
     * Car offers in a city with a car free on every day of the rental, cheapest first. A rental covers the
     * days {@code [pickupDate, dropoffDate)}.
     */
    @GetMapping
    public List<CarItem> search(
            @RequestParam @Pattern(regexp = "[A-Za-z]{3}") String city,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate pickupDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dropoffDate,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "50") @Min(1) @Max(200) int limit) {
        checkRental(pickupDate, dropoffDate);
        List<CarOffer> found = offers.findByCity(city.toUpperCase(Locale.ROOT), PageRequest.of(0, limit, Sort.by("fare")));
        if (category != null) {
            found = found.stream().filter(o -> o.category().equalsIgnoreCase(category)).toList();
        }
        Map<String, Integer> free = holds.available(
                found.stream().collect(Collectors.toMap(CarOffer::id, CarOffer::units)), pickupDate, dropoffDate);
        return found.stream()
                .filter(o -> free.get(o.id()) >= 1)
                .map(o -> CarItem.of(o, pickupDate, dropoffDate, free.get(o.id())))
                .toList();
    }

    /** One offer; with {@code pickupDate} and {@code dropoffDate}, also its cars free for that rental. */
    @GetMapping("/{id}")
    public CarItem get(@PathVariable String id,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate pickupDate,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dropoffDate) {
        CarOffer offer = offers.findById(id).orElseThrow(() -> new HoldExceptions.ItemNotFound(id));
        if (pickupDate == null || dropoffDate == null) {
            return CarItem.of(offer, null, null, null);
        }
        checkRental(pickupDate, dropoffDate);
        Integer free = holds.available(Map.of(offer.id(), offer.units()), pickupDate, dropoffDate).get(offer.id());
        return CarItem.of(offer, pickupDate, dropoffDate, free);
    }

    static void checkRental(LocalDate pickup, LocalDate dropoff) {
        long days = ChronoUnit.DAYS.between(pickup, dropoff);
        if (days < 1 || days > MAX_DAYS) {
            throw new IllegalArgumentException("dropoffDate must be 1 to " + MAX_DAYS + " days after pickupDate");
        }
    }
}
