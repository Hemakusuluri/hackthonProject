package com.starlightstays.booking;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import com.starlightstays.booking.client.RoomServiceClient;

@SpringBootTest
@ActiveProfiles("test")
class BookingServiceApplicationTests {

    @MockBean
    private RoomServiceClient roomServiceClient;

    @Test
    void contextLoads() {
    }
}
