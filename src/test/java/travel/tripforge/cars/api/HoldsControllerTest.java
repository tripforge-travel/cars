package travel.tripforge.cars.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import travel.tripforge.cars.holds.Hold;
import travel.tripforge.cars.holds.HoldExceptions;
import travel.tripforge.cars.holds.HoldService;
import travel.tripforge.cars.holds.HoldStatus;

import java.time.Instant;
import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HoldsController.class)
class HoldsControllerTest {

    private static final LocalDate PICKUP = LocalDate.of(2027, 3, 12);
    private static final LocalDate DROPOFF = LocalDate.of(2027, 3, 19);
    private static final Instant NOW = Instant.parse("2027-03-01T10:00:00Z");
    private static final String BODY =
            "{\"bookingId\":\"b-1\",\"itemId\":\"CR00012\",\"pickupDate\":\"2027-03-12\",\"dropoffDate\":\"2027-03-19\"}";

    @Autowired
    MockMvc mvc;
    @MockBean
    HoldService holds;

    private Hold hold() {
        return new Hold("b-1", "CR00012", PICKUP, DROPOFF, 1, NOW, NOW.plusSeconds(900));
    }

    @Test
    void placesAHoldForOneCarByDefault() throws Exception {
        when(holds.place("b-1", "CR00012", PICKUP, DROPOFF, 1)).thenReturn(hold());

        mvc.perform(post("/holds").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("HELD"))
                .andExpect(jsonPath("$.cars").value(1))
                .andExpect(jsonPath("$.dropoffDate").value("2027-03-19"));
    }

    @Test
    void noCarLeftIsAConflict() throws Exception {
        when(holds.place(anyString(), anyString(), any(), any(), anyInt()))
                .thenThrow(new HoldExceptions.NotAvailable("CR00012", PICKUP, 0, 1));

        mvc.perform(post("/holds").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void missingBookingIdIsABadRequest() throws Exception {
        mvc.perform(post("/holds").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":\"CR00012\",\"pickupDate\":\"2027-03-12\",\"dropoffDate\":\"2027-03-19\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void confirmsAndReleases() throws Exception {
        Hold confirmed = hold();
        confirmed.moveTo(HoldStatus.CONFIRMED, NOW);
        when(holds.confirm(confirmed.getId())).thenReturn(confirmed);
        Hold released = hold();
        released.moveTo(HoldStatus.RELEASED, NOW);
        when(holds.release(released.getId())).thenReturn(released);

        mvc.perform(post("/holds/{id}/confirm", confirmed.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        mvc.perform(delete("/holds/{id}", released.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RELEASED"));
    }
}
