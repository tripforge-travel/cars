package travel.tripforge.cars.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.web.servlet.MockMvc;
import travel.tripforge.cars.catalog.CarOffer;
import travel.tripforge.cars.catalog.CarOfferRepository;
import travel.tripforge.cars.holds.HoldService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemsController.class)
class ItemsControllerTest {

    private static final LocalDate PICKUP = LocalDate.of(2027, 3, 12);
    private static final LocalDate DROPOFF = LocalDate.of(2027, 3, 19);
    private static final CarOffer ECONOMY = new CarOffer("CR00002", "Metro Drive", "NYC", "ECONOMY", "Fiat 500 or similar", 4, 10, 31.0, "USD");
    private static final CarOffer SUV = new CarOffer("CR00012", "Coastal Auto", "NYC", "SUV", "Toyota RAV4 or similar", 5, 8, 79.0, "USD");

    @Autowired
    MockMvc mvc;
    @MockBean
    CarOfferRepository offers;
    @MockBean
    HoldService holds;

    @Test
    void returnsOffersWithACarFreeForTheWholeRental() throws Exception {
        when(offers.findByCity("NYC", PageRequest.of(0, 50, Sort.by("fare")))).thenReturn(List.of(ECONOMY, SUV));
        when(holds.available(anyMap(), eq(PICKUP), eq(DROPOFF))).thenReturn(Map.of("CR00002", 0, "CR00012", 3));

        mvc.perform(get("/items").param("city", "NYC").param("pickupDate", "2027-03-12").param("dropoffDate", "2027-03-19"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value("CR00012"))
                .andExpect(jsonPath("$[0].days").value(7))
                .andExpect(jsonPath("$[0].carsAvailable").value(3));
    }

    @Test
    void filtersByCategory() throws Exception {
        when(offers.findByCity("NYC", PageRequest.of(0, 50, Sort.by("fare")))).thenReturn(List.of(ECONOMY, SUV));
        when(holds.available(Map.of("CR00012", 8), PICKUP, DROPOFF)).thenReturn(Map.of("CR00012", 8));

        mvc.perform(get("/items").param("city", "NYC").param("pickupDate", "2027-03-12")
                        .param("dropoffDate", "2027-03-19").param("category", "suv"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].category").value("SUV"));
    }

    @Test
    void rejectsDropoffNotAfterPickup() throws Exception {
        mvc.perform(get("/items").param("city", "NYC").param("pickupDate", "2027-03-12").param("dropoffDate", "2027-03-10"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsOneOffer() throws Exception {
        when(offers.findById("CR00012")).thenReturn(Optional.of(SUV));

        mvc.perform(get("/items/CR00012"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.company").value("Coastal Auto"))
                .andExpect(jsonPath("$.carsAvailable").doesNotExist());
    }

    @Test
    void unknownOfferIsNotFound() throws Exception {
        when(offers.findById("NOPE")).thenReturn(Optional.empty());

        mvc.perform(get("/items/NOPE")).andExpect(status().isNotFound());
    }
}
