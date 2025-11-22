// package apap.ti._5.flight_2306165755_be.util;

// import com.github.javafaker.Faker;
// import apap.ti._5.flight_2306165755_be.model.Airline;
// import apap.ti._5.flight_2306165755_be.repository.AirlineRepository;
// import lombok.RequiredArgsConstructor;

// import org.springframework.boot.CommandLineRunner;
// import org.springframework.stereotype.Component;

// import java.util.ArrayList;
// import java.util.Date;
// import java.util.List;
// import java.util.concurrent.TimeUnit;
// import java.time.LocalDateTime;
// import java.time.ZoneId;

// @Component
// @RequiredArgsConstructor
// public class AirlineFakerRunner implements CommandLineRunner {
//     private final AirlineRepository airlineRepository;
//     private static final Faker FAKER = new Faker();

//     @Override
//     public void run(String... args) throws Exception {
//         List<Airline> dummyAirlines = new ArrayList<>();

//         for (int i = 0; i < 5; i++) {
//             dummyAirlines.add(generateRandomAirline());
//         }

//         // Contoh: langsung print ke console
//         dummyAirlines.forEach(System.out::println);

//         // Opsional: bisa juga langsung simpan ke database kalau punya repository
//         airlineRepository.saveAll(dummyAirlines);
//     }

//     private Airline generateRandomAirline() {
//         Airline airline = new Airline();

//         airline.setId(FAKER.regexify("[A-Z]{2,3}"));
//         airline.setName(FAKER.company().name() + " Airlines");
//         airline.setCountry(FAKER.address().country());

//         Date createdAtDate = FAKER.date().past(365, TimeUnit.DAYS);
//         airline.setCreatedAt(convertToLocalDateTime(createdAtDate));

//         Date updatedAtDate = FAKER.date().between(createdAtDate, new Date());
//         airline.setUpdatedAt(convertToLocalDateTime(updatedAtDate));

//         airline.setAirplanes(new ArrayList<>());
//         airline.setFlights(new ArrayList<>());

//         return airline;
//     }

//     private LocalDateTime convertToLocalDateTime(Date dateToConvert) {
//         return dateToConvert.toInstant()
//                 .atZone(ZoneId.systemDefault())
//                 .toLocalDateTime();
//     }
// }