package apap.ti._5.flight_2306165755_be;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
    "EXTERNAL_ACCOMMODATION_API_KEY=mock-api-key-test",
    "EXTERNAL_ACCOMODATION_BE_URL=http://mock-acc-be.com", 
    "EXTERNAL_BILLING_BE_URL=http://mock-billing-be.com"
})
class Flight2306165755BeApplicationTests {

	@Test
	void contextLoads() {
	}

}
