package apap.ti._5.flight_2306165755_be.restdto.request;

import org.junit.jupiter.api.Test;
import java.time.Year;

import static org.junit.jupiter.api.Assertions.*;

public class AirplaneRequestTest {

    // --- Test Lombok Functionality ---
    
    @Test
    void testLombokAnnotations() {
        // Test NoArgsConstructor
        AirplaneRequest request = new AirplaneRequest();
        assertNotNull(request);

        // Test AllArgsConstructor and Builder
        AirplaneRequest builtRequest = AirplaneRequest.builder()
                .airlineId("GA")
                .model("A320")
                .seatCapacity(150)
                .manufactureYear(2020)
                .build();
        
        // Test Getters
        assertEquals("GA", builtRequest.getAirlineId());
        assertEquals(150, builtRequest.getSeatCapacity());
        
        // Test Setters (@Data)
        builtRequest.setSeatCapacity(160);
        assertEquals(160, builtRequest.getSeatCapacity());
        
        // Test toBuilder
        AirplaneRequest copiedRequest = builtRequest.toBuilder().model("B737").build();
        assertEquals("B737", copiedRequest.getModel());
        assertEquals(160, copiedRequest.getSeatCapacity()); // Copied value
    }

    // ======================================================================
    // Test Custom Validation: isManufactureYearValid()
    // Logic: manufactureYear must be (1) <= Current Year AND (2) > 1990
    // ======================================================================
    
    private final int CURRENT_YEAR = Year.now().getValue();
    private final int EARLIEST_VALID_YEAR = 1991;

    // --- 1. Skenario Sukses (Return True) ---

    @Test
    void testIsManufactureYearValid_Success_CurrentYear() {
        // Arrange: Menggunakan tahun sekarang (Valid)
        AirplaneRequest request = AirplaneRequest.builder()
                .manufactureYear(CURRENT_YEAR)
                .build();

        // Assert
        assertTrue(request.isManufactureYearValid(), "Tahun sekarang harus valid.");
    }
    
    @Test
    void testIsManufactureYearValid_Success_MinValidYear() {
        // Arrange: Menggunakan tahun 1991 (Min Valid: > 1990)
        AirplaneRequest request = AirplaneRequest.builder()
                .manufactureYear(EARLIEST_VALID_YEAR)
                .build();

        // Assert
        assertTrue(request.isManufactureYearValid(), "Tahun 1991 harus valid.");
    }

    // --- 2. Skenario Gagal (Return False) ---

    @Test
    void testIsManufactureYearValid_Failure_FutureYear() {
        // Arrange: Tahun depan (Invalid: > Current Year)
        AirplaneRequest request = AirplaneRequest.builder()
                .manufactureYear(CURRENT_YEAR + 1)
                .build();

        // Assert
        assertFalse(request.isManufactureYearValid(), "Tahun di masa depan harus invalid.");
    }

    @Test
    void testIsManufactureYearValid_Failure_TooOld() {
        // Arrange: Tahun 1990 (Invalid: <= 1990)
        AirplaneRequest request = AirplaneRequest.builder()
                .manufactureYear(1990)
                .build();

        // Assert
        assertFalse(request.isManufactureYearValid(), "Tahun 1990 (too old) harus invalid.");
    }

    // --- 3. Skenario Edge Case ---
    
    @Test
    void testIsManufactureYearValid_EdgeCase_NullYear() {
        // Arrange: manufactureYear null (Validation seharusnya ditangani oleh @NotNull, tapi method ini harus return true agar tidak double fail)
        AirplaneRequest request = AirplaneRequest.builder().manufactureYear(null).build();

        // Assert: Sesuai logika di kode Anda: if (manufactureYear == null) { return true; }
        assertTrue(request.isManufactureYearValid(), "Harus true jika manufactureYear null.");
    }
}