package travel.tripforge.cars.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import travel.tripforge.cars.holds.Hold;
import travel.tripforge.cars.holds.HoldService;
import travel.tripforge.cars.holds.HoldStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/holds")
public class HoldsController {

    private final HoldService holds;

    public HoldsController(HoldService holds) {
        this.holds = holds;
    }

    /** {@code cars} defaults to 1. */
    public record HoldRequest(
            @NotBlank String bookingId,
            @NotBlank String itemId,
            @NotNull LocalDate pickupDate,
            @NotNull LocalDate dropoffDate,
            @Min(1) @Max(5) Integer cars) {

        int carsOrDefault() {
            return cars == null ? 1 : cars;
        }
    }

    public record CarHold(UUID id, String bookingId, String itemId, LocalDate pickupDate, LocalDate dropoffDate,
                          int cars, HoldStatus status, Instant expiresAt) {
        static CarHold of(Hold h) {
            return new CarHold(h.getId(), h.getBookingId(), h.getItemId(), h.getStartDate(), h.getEndDate(),
                    h.getQuantity(), h.getStatus(), h.getExpiresAt());
        }
    }

    /** Holds a car for every day of the rental until confirmed, released or expired. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CarHold place(@Valid @RequestBody HoldRequest request) {
        ItemsController.checkRental(request.pickupDate(), request.dropoffDate());
        return CarHold.of(holds.place(request.bookingId(), request.itemId(), request.pickupDate(),
                request.dropoffDate(), request.carsOrDefault()));
    }

    @PostMapping("/{id}/confirm")
    public CarHold confirm(@PathVariable UUID id) {
        return CarHold.of(holds.confirm(id));
    }

    @DeleteMapping("/{id}")
    public CarHold release(@PathVariable UUID id) {
        return CarHold.of(holds.release(id));
    }
}
