package apap.ti._5.flight_2306165755_be.util;

import com.github.javafaker.Faker;
import apap.ti._5.flight_2306165755_be.model.*;
import apap.ti._5.flight_2306165755_be.repository.*; // Import semua repositori
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class FlightDataFakerRunner implements CommandLineRunner {
    
    private final AirlineRepository airlineRepository;
    private final AirplaneRepository airplaneRepository;
    private final FlightRepository flightRepository;
    private final PassengerRepository passengerRepository;
    private final BookingRepository bookingRepository;
    private final ClassFlightRepository classFlightRepository; // Asumsi ada

    private static final Faker FAKER = new Faker();
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    @Override
    public void run(String... args) throws Exception {
        if (airlineRepository.count() > 0) {
            System.out.println("⚠️ Database sudah terisi. Melewatkan pembuatan data dummy.");
            return;
        }

        List<Airline> dummyAirlines = generateAirlines(5);
        airlineRepository.saveAll(dummyAirlines);
        System.out.println("✅ Generated and saved " + dummyAirlines.size() + " dummy airlines.");

        List<Airplane> dummyAirplanes = generateAirplanes(dummyAirlines);
        airplaneRepository.saveAll(dummyAirplanes);
        System.out.println("✅ Generated and saved " + dummyAirplanes.size() + " dummy airplanes.");

        List<Passenger> allPassengers = generatePassengers(10);
        passengerRepository.saveAll(allPassengers);
        System.out.println("✅ Generated and saved " + allPassengers.size() + " dummy passengers.");

        List<ClassFlight> dummyClasses = generateClassFlights();
        classFlightRepository.saveAll(dummyClasses);
        System.out.println("✅ Generated and saved " + dummyClasses.size() + " dummy flight classes.");

        List<Flight> dummyFlights = new ArrayList<>();
        if (dummyAirplanes.size() >= 2) {
            dummyFlights.add(generateRandomFlight(dummyAirplanes.get(0), "FLT-001", dummyClasses));
            dummyFlights.add(generateRandomFlight(dummyAirplanes.get(1), "FLT-002", dummyClasses));
            flightRepository.saveAll(dummyFlights);
            System.out.println("✅ Generated and saved " + dummyFlights.size() + " dummy flights.");
        }

        if (!dummyFlights.isEmpty() && allPassengers.size() >= 2 && !dummyClasses.isEmpty()) {
            Flight flight1 = dummyFlights.get(0);
            Flight flight2 = dummyFlights.get(1);
            ClassFlight defaultClass = dummyClasses.get(0); // Ambil kelas pertama

            Booking booking1 = generateRandomBooking(
                flight1, 
                allPassengers.subList(0, 1), // Penumpang 1
                defaultClass
            );

            Booking booking2 = generateRandomBooking(
                flight2, 
                allPassengers.subList(1, 3), // Penumpang 2 & 3
                defaultClass
            );
            
            bookingRepository.saveAll(List.of(booking1, booking2));
            System.out.println("✅ Generated and saved 2 dummy bookings.");
        }
    }

    private List<Airline> generateAirlines(int count) {
        List<Airline> airlines = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Airline airline = new Airline();
            airline.setId(FAKER.regexify("[A-Z]{2,3}"));
            airline.setName(FAKER.company().name() + " Airlines");
            airline.setCountry(FAKER.address().country());
            
            Date createdAtDate = FAKER.date().past(365, TimeUnit.DAYS);
            airline.setCreatedAt(convertToLocalDateTime(createdAtDate));
            airline.setUpdatedAt(convertToLocalDateTime(FAKER.date().between(createdAtDate, new Date())));
            airlines.add(airline);
        }
        return airlines;
    }

    private List<Airplane> generateAirplanes(List<Airline> airlines) {
        List<Airplane> airplanes = new ArrayList<>();
        for (Airline airline : airlines) {
            for (int i = 0; i < 2; i++) { // 2 Airplane per Airline
                Airplane airplane = Airplane.builder()
                    .id(airline.getId() + "-" + generateRandomLetters(3)) 
                    .airline(airline)
                    .model(FAKER.options().option("Boeing 737", "Airbus A320", "ATR 72"))
                    .seatCapacity(FAKER.number().numberBetween(100, 300))
                    .manufactureYear(FAKER.number().numberBetween(2010, 2023))
                    .isDeleted(false)
                    .build();
                airplanes.add(airplane);
            }
        }
        return airplanes;
    }

    private List<Passenger> generatePassengers(int count) {
        List<Passenger> passengers = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Passenger passenger = new Passenger();
            int genderCode = FAKER.options().option(0, 1);
            
            String firstName = FAKER.name().firstName();
            
            Date birthDatePast = FAKER.date().past(60 * 365, 18 * 365, TimeUnit.DAYS);

            passenger.setFullname(firstName + " " + FAKER.name().lastName());
            passenger.setGender(genderCode);
            passenger.setBirthDate(convertToLocalDate(birthDatePast)); 
            passenger.setIdPassport(FAKER.regexify("[A-Z]{2}[0-9]{6}"));
            passenger.setSeatList(new ArrayList<>()); 
            passengers.add(passenger);
        }
        return passengers;
    }

private List<ClassFlight> generateClassFlights() {
    
    // --- 1. Persiapan Data Economy ---
    // Pastikan menggunakan setScale dan RoundingMode untuk presisi BigDecimal
    double priceEconomyDouble = FAKER.number().randomDouble(2, 100, 200);
    // Konversi hasil double yang sudah dibulatkan ke float
    float priceEconomy = (float) BigDecimal.valueOf(priceEconomyDouble).setScale(2, RoundingMode.HALF_UP).doubleValue(); 
    int capacityEconomy = FAKER.number().numberBetween(100, 150);

    // --- 2. Persiapan Data Business ---
    double priceBusinessDouble = FAKER.number().randomDouble(2, 300, 500);
    // Konversi hasil double yang sudah dibulatkan ke float
    float priceBusiness = (float) BigDecimal.valueOf(priceBusinessDouble).setScale(2, RoundingMode.HALF_UP).doubleValue();
    int capacityBusiness = FAKER.number().numberBetween(40, 60);

    List<ClassFlight> classes = new ArrayList<>();
    
    // --- 3. Pembuatan ClassFlight menggunakan BUILDER ---
    
    // Kelas 1: Economy
    classes.add(ClassFlight.builder()
        .classType("Economy")
        .price(priceEconomy) 
        .seatCapacity(capacityEconomy) 
        .availableSeats(capacityEconomy) 
        .build());
    
    // Kelas 2: Business
    classes.add(ClassFlight.builder()
        .classType("Business")
        .price(priceBusiness) // BigDecimal
        .seatCapacity(capacityBusiness) // int
        .availableSeats(capacityBusiness) 
        .build());
    
    return classes;
}

    private Flight generateRandomFlight(Airplane airplane, String flightId, List<ClassFlight> classes) {
        Flight flight = new Flight();
        flight.setId(flightId); 
        flight.setAirline(airplane.getAirline());
        flight.setAirplane(airplane);
        
        flight.setOriginAirportCode(FAKER.options().option("CGK", "DPS", "SUB"));
        flight.setDestinationAirportCode(FAKER.options().option("KNO", "BTJ", "JED"));
        while (flight.getOriginAirportCode().equals(flight.getDestinationAirportCode())) {
            flight.setDestinationAirportCode(FAKER.options().option("KNO", "BTJ", "JED"));
        }

        LocalDateTime departureTime = LocalDateTime.now().plusDays(FAKER.number().numberBetween(1, 10));
        flight.setDepartureTime(departureTime);
        LocalDateTime arrivalTime = departureTime.plusHours(FAKER.number().numberBetween(1, 5));
        flight.setArrivalTime(arrivalTime);

        flight.setTerminal(FAKER.options().option("A", "B"));
        flight.setGate(FAKER.regexify("[0-9]{2}"));
        flight.setBaggageAllowance(FAKER.number().numberBetween(15, 30));
        flight.setFacilities(FAKER.options().option("Wi-Fi", "Food"));
        flight.setStatus(1); 
        flight.setIsDeleted(false);
        flight.setClasses(classes); // Set relasi ClassFlight
        
        return flight;
    }

    private Booking generateRandomBooking(Flight flight, List<Passenger> passengers, ClassFlight classFlight) {
        Booking booking = new Booking();

        booking.setId(UUID.randomUUID());
        booking.setFlight(flight);
        booking.setClassFlight(classFlight);
        booking.setContactEmail(FAKER.internet().emailAddress());
        booking.setContactPhone(FAKER.phoneNumber().cellPhone());
        booking.setPassengerCount(passengers.size());
        booking.setStatus(FAKER.options().option(0, 1)); 
        
        booking.setTotalPrice(classFlight.getPrice() * booking.getPassengerCount()); 
        booking.setTicketNumber(generateRandomTicketNumber(flight)); 
        booking.setUserId(UUID.randomUUID());
        booking.setPassengers(passengers);
        booking.setIsDeleted(false);
        
        return booking;
    }

    // --- Helper Konversi & Generator ---

    private String generateRandomTicketNumber(Flight flight) {
        return String.format("TIK-%s-%s-%04d", 
            flight.getOriginAirportCode(), 
            flight.getDestinationAirportCode(), 
            FAKER.number().numberBetween(1000, 9999));
    }
    
    private String generateRandomLetters(int length) {
        // Menggunakan helper dari FlightService
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            int index = ThreadLocalRandom.current().nextInt(ALPHABET.length());
            sb.append(ALPHABET.charAt(index));
        }
        return sb.toString();
    }
    
    private LocalDate convertToLocalDate(Date dateToConvert) {
        return dateToConvert.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }

    private LocalDateTime convertToLocalDateTime(Date dateToConvert) {
        return dateToConvert.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
    }
}
