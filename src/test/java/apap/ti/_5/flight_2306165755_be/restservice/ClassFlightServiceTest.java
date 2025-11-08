package apap.ti._5.flight_2306165755_be.restservice;

import apap.ti._5.flight_2306165755_be.model.Airplane;
import apap.ti._5.flight_2306165755_be.model.ClassFlight;
import apap.ti._5.flight_2306165755_be.model.Flight;
import apap.ti._5.flight_2306165755_be.model.Seat;
import apap.ti._5.flight_2306165755_be.repository.ClassFlightRepository;
import apap.ti._5.flight_2306165755_be.repository.FlightRepository;
import apap.ti._5.flight_2306165755_be.repository.SeatRepository;
import apap.ti._5.flight_2306165755_be.restdto.request.ClassFlightRequest;
import apap.ti._5.flight_2306165755_be.restdto.response.ClassFlightResponse;
import apap.ti._5.flight_2306165755_be.restdto.response.SeatResponse;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class ClassFlightServiceTest {

    @Mock
    private FlightRepository flightRepository;
    @Mock
    private ClassFlightRepository classFlightRepository;
    @Mock
    private SeatRepository seatRepository;
    @Mock
    private SeatService seatService;

    @InjectMocks
    private ClassFlightService classFlightService;

    private Flight testFlight;
    private Airplane testAirplane;
    private ClassFlight testClassFlight;
    private ClassFlightRequest requestEconomy;

    @BeforeEach
    void setUp() {
        testAirplane = Airplane.builder().id("GA-ABC").seatCapacity(200).build();
        testFlight = Flight.builder()
                .id("GA-101-001")
                .airplane(testAirplane)
                .classes(new ArrayList<>())
                .build();

        testClassFlight = ClassFlight.builder()
                .id(1)
                .flight(testFlight)
                .classType("Economy")
                .price(500.0f)
                .seatCapacity(150)
                .availableSeats(150)
                .classSeats(new ArrayList<>())
                .build();
        
        // Memastikan testClassFlight berada di list flight.classes agar validasi konflik berjalan
        testFlight.getClasses().add(testClassFlight);

        requestEconomy = ClassFlightRequest.builder()
                .classType("Economy")
                .seatCapacity(150)
                .price(500.0f)
                .build();
    }

    // --- Test createClassFlights ---

    @Test
    void testCreateClassFlights_Success_GenerateSeats() {
        // Arrange
        ClassFlightRequest requestBusiness = ClassFlightRequest.builder()
                .classType("Business")
                .seatCapacity(50) // 50 seats to generate
                .price(1500.0f)
                .build();
        List<ClassFlightRequest> requests = Arrays.asList(requestBusiness);
        
        when(classFlightRepository.save(any(ClassFlight.class))).thenAnswer(i -> {
            ClassFlight cf = i.getArgument(0);
            if (cf.getId() == null) cf.setId(2);
            return cf;
        });
        when(seatRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));

        // Act
        List<ClassFlight> createdClasses = classFlightService.createClassFlights(testFlight, requests);

        // Assert
        assertEquals(1, createdClasses.size());
        assertEquals("Business", createdClasses.get(0).getClassType());
        assertEquals(50, createdClasses.get(0).getSeatCapacity());
        
        verify(seatRepository, times(1)).saveAll(argThat(list -> ((List<Seat>) list).size() == 50));
        // 1 save (initial) + 1 save (update capacity)
        verify(classFlightRepository, times(2)).save(any(ClassFlight.class));
    }

    @Test
    void testCreateClassFlights_Failure_CapacityExceeded() {
        // Arrange
        testFlight.getClasses().clear(); 
        
        ClassFlightRequest req1 = requestEconomy.toBuilder().seatCapacity(100).classType("Economy").build();
        ClassFlightRequest req2 = req1.toBuilder().classType("First").seatCapacity(101).build(); // 100 + 101 = 201 > 200
        
        List<ClassFlightRequest> requests = Arrays.asList(req1, req2);

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            classFlightService.createClassFlights(testFlight, requests);
        }, "Total kapasitas kursi (201) MELEBIHI kapasitas pesawat (200)");
        
        verify(classFlightRepository, never()).save(any());
    }
    
    @Test
    void testCreateClassFlights_Failure_ClassTypeAlreadyExistsInFlight() {
        // Arrange
        // Class 'Economy' sudah ada di testFlight (dibuat di setUp)
        List<ClassFlightRequest> requests = Arrays.asList(requestEconomy.toBuilder().classType("Economy").build()); 

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            classFlightService.createClassFlights(testFlight, requests);
        }, "Satu atau lebih Class Type yang diminta sudah terdaftar.");
    }

    @Test
    void testCreateClassFlights_Failure_ClassTypeDuplicatedInRequest() {
        // Arrange
        testFlight.getClasses().clear(); 
        ClassFlightRequest req1 = requestEconomy.toBuilder().classType("Economy").build();
        ClassFlightRequest req2 = req1.toBuilder().classType("Economy").build(); // Duplikat
        
        List<ClassFlightRequest> requests = Arrays.asList(req1, req2);

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            classFlightService.createClassFlights(testFlight, requests);
        }, "Class type 'Economy' sudah terdaftar dalam permintaan ini. Nama kelas harus unik.");
        
        verify(classFlightRepository, never()).save(any());
    }
    
    @Test
    void testCreateClassFlights_Failure_InvalidPrice() {
        // Arrange
        ClassFlightRequest invalidPriceRequest = requestEconomy.toBuilder().classType("Business").price(0.5f).build(); // Harga < 1
        List<ClassFlightRequest> requests = Arrays.asList(invalidPriceRequest);

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> {
            classFlightService.createClassFlights(testFlight, requests);
        }, "Harga tidak boleh kurang dari 1");
    }

    @Test
    void testCreateClassFlights_Failure_InvalidSeatCapacity() {
        // Arrange
        ClassFlightRequest invalidCapacityRequest = requestEconomy.toBuilder().classType("Business").seatCapacity(0).build(); // Capacity < 1
        List<ClassFlightRequest> requests = Arrays.asList(invalidCapacityRequest);

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> {
            classFlightService.createClassFlights(testFlight, requests);
        }, "Seats capacity tidak boleh kurang dari 1");
    }

    // --- Test updateFlightClasses ---

    @Test
    void testUpdateFlightClasses_Success_AddNewAndShrinkCapacity() {
        // Arrange
        String flightId = testFlight.getId();
        
        when(flightRepository.findById(flightId)).thenReturn(Optional.of(testFlight));
        
        // Class Lama (Economy): Kapasitas 150, Booked 50
        when(seatRepository.countByClassFlightAndIsBookedTrue(testClassFlight)).thenReturn(50);
        when(classFlightRepository.findById(testClassFlight.getId())).thenReturn(Optional.of(testClassFlight));
        
        // 1. Update Existing (Shrink): Economy 150 -> 100
        ClassFlightRequest updateExisting = ClassFlightRequest.builder()
                .id(testClassFlight.getId())
                .classType("Economy")
                .seatCapacity(100) 
                .price(550.0f)
                .build();
        
        // 2. Add New Class: FirstClass 100 seats
        ClassFlightRequest addNew = ClassFlightRequest.builder()
                .classType("FirstClass")
                .seatCapacity(100)
                .price(3000.0f)
                .build();
                
        // Mock save untuk kelas baru dan update kelas lama
        when(classFlightRepository.save(any(ClassFlight.class))).thenAnswer(i -> {
            ClassFlight cf = i.getArgument(0);
            if (cf.getId() == null) cf.setId(99); 
            return cf;
        });
        
        // Mocking saveAll dan deleteAll
        when(seatRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));
        
        // Mock: Ketika kapasitas di-shrink, tidak ada unbooked seat yang perlu dihapus (karena kapasitas awal 150, booked 50, sisa unbooked 100)
        List<Seat> unbookedSeats = new ArrayList<>(); // Di sini, kita tidak perlu memikirkan penghapusan karena kita hanya menguji pengurangan capacity
        when(seatRepository.findByClassFlightAndIsBookedFalseOrderBySeatCodeDesc(testClassFlight)).thenReturn(unbookedSeats);


        // Act
        classFlightService.updateFlightClasses(flightId, Arrays.asList(updateExisting, addNew));

        // Assert
        // Total save: 1x (Economy update) + 2x (FirstClass create) = 3x save
        ArgumentCaptor<ClassFlight> captor = ArgumentCaptor.forClass(ClassFlight.class);
        verify(classFlightRepository, times(3)).save(captor.capture()); 
        
        // Verifikasi Seat dibuat 100 kali (untuk FirstClass baru)
        verify(seatRepository, times(1)).saveAll(argThat(list -> ((List<Seat>) list).size() == 100));
    }

    @Test
    void testUpdateFlightClasses_Success_MaintainCapacity() {
        // Arrange
        String flightId = testFlight.getId();
        when(flightRepository.findById(flightId)).thenReturn(Optional.of(testFlight));
        
        when(seatRepository.countByClassFlightAndIsBookedTrue(testClassFlight)).thenReturn(50);
        when(classFlightRepository.findById(testClassFlight.getId())).thenReturn(Optional.of(testClassFlight));
        
        // Permintaan update: Kapasitas tetap 150
        ClassFlightRequest updateRequest = ClassFlightRequest.builder()
                .id(testClassFlight.getId())
                .classType("Economy")
                .seatCapacity(150) 
                .price(550.0f) // Update price
                .build();
        
        // Act
        classFlightService.updateFlightClasses(flightId, Arrays.asList(updateRequest));
        
        // Assert
        ArgumentCaptor<ClassFlight> captor = ArgumentCaptor.forClass(ClassFlight.class);
        verify(classFlightRepository, times(1)).save(captor.capture());
        assertEquals(550.0f, captor.getValue().getPrice());
        assertEquals(150, captor.getValue().getSeatCapacity());
        
        // Verify manageSeats tidak memanggil operasi DB untuk Seat jika capacity tidak berubah
        verify(seatRepository, never()).saveAll(anyList());
        verify(seatRepository, never()).deleteAll(any());
    }

    @Test
    void testUpdateFlightClasses_Failure_FlightNotFound() {
        // Arrange
        String flightId = "NOT-EXIST";
        when(flightRepository.findById(flightId)).thenReturn(Optional.empty());
        
        // Act & Assert
        assertThrows(NoSuchElementException.class, () -> {
            classFlightService.updateFlightClasses(flightId, Arrays.asList(requestEconomy));
        }, "Flight not found with ID: NOT-EXIST");
    }

    @Test
    void testUpdateFlightClasses_Failure_ClassFlightNotFound() {
        // Arrange
        String flightId = testFlight.getId();
        when(flightRepository.findById(flightId)).thenReturn(Optional.of(testFlight));
        
        ClassFlightRequest updateRequest = ClassFlightRequest.builder()
                .id(999) // ID yang tidak ada
                .classType("Economy")
                .seatCapacity(150) 
                .price(500.0f)
                .build();
        
        when(classFlightRepository.findById(999)).thenReturn(Optional.empty());
        
        // Act & Assert
        assertThrows(NoSuchElementException.class, () -> {
            classFlightService.updateFlightClasses(flightId, Arrays.asList(updateRequest));
        }, "ClassFlight not found with ID: 999");
    }

    @Test
    void testUpdateFlightClasses_Failure_ReduceBelowBookedSeats() {
        // Arrange
        String flightId = testFlight.getId();
        when(flightRepository.findById(flightId)).thenReturn(Optional.of(testFlight));
        
        // Mock: 60 kursi terbooking
        when(seatRepository.countByClassFlightAndIsBookedTrue(testClassFlight)).thenReturn(60);
        when(classFlightRepository.findById(testClassFlight.getId())).thenReturn(Optional.of(testClassFlight));
        
        // Permintaan update: Kapasitas baru 50, tapi ada 60 yang terbooking
        ClassFlightRequest updateRequest = ClassFlightRequest.builder()
                .id(testClassFlight.getId())
                .classType("Economy")
                .seatCapacity(50) 
                .price(500.0f)
                .build();
        
        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            classFlightService.updateFlightClasses(flightId, Arrays.asList(updateRequest));
        }, "Minimal kapasitas adalah 60 karena sudah ada kursi terbooking.");
        
        verify(classFlightRepository, never()).save(any());
    }
    
    @Test
    void testUpdateFlightClasses_Success_DeleteClass() {
        // Arrange
        String flightId = testFlight.getId();
        when(flightRepository.findById(flightId)).thenReturn(Optional.of(testFlight));
        
        // Mock: 0 kursi terbooking (agar bisa dihapus)
        when(seatRepository.countByClassFlightAndIsBookedTrue(testClassFlight)).thenReturn(0);
        when(classFlightRepository.findById(testClassFlight.getId())).thenReturn(Optional.of(testClassFlight));
        
        // Permintaan update: Kapasitas 0
        ClassFlightRequest deleteRequest = ClassFlightRequest.builder()
                .id(testClassFlight.getId())
                .classType("Economy")
                .seatCapacity(0) 
                .price(500.0f)
                .build();
        
        // Act
        classFlightService.updateFlightClasses(flightId, Arrays.asList(deleteRequest));

        // Assert
        verify(classFlightRepository, times(1)).delete(testClassFlight);
        verify(classFlightRepository, never()).save(any());
    }
    
    @Test
    void testUpdateFlightClasses_Failure_DeleteBookedClass() {
        // Arrange
        String flightId = testFlight.getId();
        when(flightRepository.findById(flightId)).thenReturn(Optional.of(testFlight));
        
        // Mock: 1 kursi terbooking
        when(seatRepository.countByClassFlightAndIsBookedTrue(testClassFlight)).thenReturn(1);
        when(classFlightRepository.findById(testClassFlight.getId())).thenReturn(Optional.of(testClassFlight));
        
        // Permintaan update: Kapasitas 0
        ClassFlightRequest deleteRequest = ClassFlightRequest.builder()
                .id(testClassFlight.getId())
                .classType("Economy")
                .seatCapacity(0) 
                .price(500.0f)
                .build();
        
        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            classFlightService.updateFlightClasses(flightId, Arrays.asList(deleteRequest));
        }, "Tidak bisa menghapus kelas 'Economy' karena masih ada kursi terbooking.");
        
        verify(classFlightRepository, never()).delete(any());
    }

    @Test
    void testUpdateFlightClasses_Failure_CapacityExceeded() {
        // Arrange
        String flightId = testFlight.getId();
        when(flightRepository.findById(flightId)).thenReturn(Optional.of(testFlight));
        
        // Permintaan update: Total kapasitas 201 (> 200)
        ClassFlightRequest updateExisting = requestEconomy.toBuilder().id(1).seatCapacity(150).build();
        ClassFlightRequest addNew = requestEconomy.toBuilder().id(null).classType("First").seatCapacity(51).build();
        
        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            classFlightService.updateFlightClasses(flightId, Arrays.asList(updateExisting, addNew));
        }, "Total kapasitas kursi baru (201) MELEBIHI kapasitas pesawat (200)");
        
        verify(classFlightRepository, never()).save(any());
    }


    // --- Test unbookAllSeats ---

    @Test
    void testUnbookAllSeats_Success_UpdateAvailableSeats() {
        // Arrange
        String flightId = testFlight.getId();
        Seat bookedSeat1 = Seat.builder().id(1).classFlight(testClassFlight).isBooked(true).build();
        Seat bookedSeat2 = Seat.builder().id(2).classFlight(testClassFlight).isBooked(true).build();
        
        // Available Seats awal: 148
        testClassFlight.setAvailableSeats(148); 
        
        when(classFlightRepository.findByFlightId(flightId)).thenReturn(Arrays.asList(testClassFlight));
        when(seatRepository.findByClassFlightAndIsBookedTrue(testClassFlight)).thenReturn(Arrays.asList(bookedSeat1, bookedSeat2));
        
        // Act
        classFlightService.unbookAllSeats(flightId);

        // Assert
        // Verifikasi 2 seat di-unbook
        verify(seatRepository, times(2)).save(any(Seat.class));
        assertFalse(bookedSeat1.getIsBooked()); 
        
        // Verifikasi availableSeats diperbarui (148 + 2 = 150)
        ArgumentCaptor<ClassFlight> captor = ArgumentCaptor.forClass(ClassFlight.class);
        verify(classFlightRepository, times(1)).save(captor.capture());
        
        assertEquals(150, captor.getValue().getAvailableSeats());
    }
    
    @Test
    void testUnbookAllSeats_Success_NoClassesFound() {
        // Arrange
        String flightId = "GA-NO-CLASS";
        when(classFlightRepository.findByFlightId(flightId)).thenReturn(Collections.emptyList());

        // Act
        classFlightService.unbookAllSeats(flightId);

        // Assert
        // Memastikan tidak ada interaksi dengan repository lain jika kelas kosong
        verify(seatRepository, never()).findByClassFlightAndIsBookedTrue(any());
        verify(classFlightRepository, never()).save(any());
    }

    // --- Test deleteClassFlight ---

    @Test
    void testDeleteClassFlight_Success_NoBookedSeats() {
        // Arrange
        Integer classId = testClassFlight.getId();
        testClassFlight.getClassSeats().add(Seat.builder().id(1).build());
        when(classFlightRepository.findById(classId)).thenReturn(Optional.of(testClassFlight));
        when(seatRepository.countByClassFlightAndIsBookedTrue(testClassFlight)).thenReturn(0);
        
        when(seatRepository.countByClassFlightAndIsBookedFalse(testClassFlight)).thenReturn(150);
        when(seatService.convertToResponse(any(Seat.class))).thenReturn(new SeatResponse());

        // Act
        ClassFlightResponse response = classFlightService.deleteClassFlight(classId);

        // Assert
        assertNotNull(response);
        verify(classFlightRepository, times(1)).delete(testClassFlight);
    }

    @Test
    void testDeleteClassFlight_Failure_ClassFlightNotFound() {
        // Arrange
        Integer classId = 999;
        when(classFlightRepository.findById(classId)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(EntityNotFoundException.class, () -> {
            classFlightService.deleteClassFlight(classId);
        }, "ClassFlight not found with ID: 999");
    }

    @Test
    void testDeleteClassFlight_Failure_BookedSeatsExist() {
        // Arrange
        Integer classId = testClassFlight.getId();
        when(classFlightRepository.findById(classId)).thenReturn(Optional.of(testClassFlight));
        when(seatRepository.countByClassFlightAndIsBookedTrue(testClassFlight)).thenReturn(5);

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            classFlightService.deleteClassFlight(classId);
        }, "because it has 5 booked seats. Please cancel the associated bookings first.");
        
        verify(classFlightRepository, never()).delete(any());
    }
    
    // --- Test convertToResponse ---
    
    @Test
    void testConvertToResponse_Success() {
        // Arrange
        testClassFlight.getClassSeats().add(Seat.builder().id(1).build());
        
        // Mocking repo call inside convertToResponse
        when(seatRepository.countByClassFlightAndIsBookedFalse(testClassFlight)).thenReturn(100);
        when(seatService.convertToResponse(any(Seat.class))).thenReturn(new SeatResponse());
        
        // Act
        ClassFlightResponse response = classFlightService.convertToResponse(testClassFlight);
        
        // Assert
        assertEquals(testClassFlight.getId(), response.getId());
        assertEquals(testClassFlight.getClassType(), response.getClassType());
        assertEquals(testAirplane.getId(), response.getAirplaneId());
        assertEquals(100, response.getAvailableSeats()); 
        verify(seatService, times(1)).convertToResponse(any(Seat.class));
    }
}