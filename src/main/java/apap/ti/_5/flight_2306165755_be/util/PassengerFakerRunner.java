// package apap.ti._5.flight_2306165755_be.util;

// import com.github.javafaker.Faker;
// import apap.ti._5.flight_2306165755_be.model.Passenger;
// import apap.ti._5.flight_2306165755_be.repository.PassengerRepository;
// import lombok.RequiredArgsConstructor;
// import org.springframework.boot.CommandLineRunner;
// import org.springframework.stereotype.Component;

// import java.time.LocalDate;
// import java.time.LocalDateTime;
// import java.time.ZoneId;
// import java.util.ArrayList;
// import java.util.Date;
// import java.util.List;
// import java.util.concurrent.TimeUnit;

// @Component
// @RequiredArgsConstructor
// public class PassengerFakerRunner implements CommandLineRunner {
    
//     private final PassengerRepository passengerRepository;
//     private static final Faker FAKER = new Faker();

//     @Override
//     public void run(String... args) throws Exception {
        
//         List<Passenger> dummyPassengers = new ArrayList<>();
        
//         // Buat 10 penumpang dummy
//         for (int i = 0; i < 10; i++) {
//             dummyPassengers.add(generateRandomPassenger());
//         }

//         System.out.println("✅ Generated " + dummyPassengers.size() + " dummy passengers.");
//         passengerRepository.saveAll(dummyPassengers);
//     }

//     /**
//      * Menghasilkan entitas Passenger dengan data acak.
//      */
//     private Passenger generateRandomPassenger() {
//         // Using the generic firstName() method
//     int genderCode = FAKER.options().option(0, 1);
    
//     // FIX 1: Use the generic name() methods
//     String firstName = FAKER.name().firstName();
    
//     // FIX 2: You can adjust the gender code after getting the name (if needed for realism)
//     // For simplicity, let's keep the gender code based on randomization:
//     // int genderCode = FAKER.options().option(0, 1);

        
//         // Menghasilkan tanggal lahir (18 hingga 60 tahun lalu)
//         Date birthDatePast = FAKER.date().past(60 * 365, 18 * 365, TimeUnit.DAYS);

//         Passenger passenger = new Passenger();
        
//         // ID akan digenerate secara otomatis (@GeneratedValue)
//         passenger.setFullname(firstName + " " + FAKER.name().lastName());
//         passenger.setGender(genderCode);
        
//         // Konversi Date ke LocalDate untuk birthDate
//         passenger.setBirthDate(convertToLocalDate(birthDatePast)); 
        
//         // Menghasilkan ID/Passport acak
//         passenger.setIdPassport(FAKER.regexify("[A-Z]{2}[0-9]{6}"));

//         // Set timestamps
//         LocalDateTime now = LocalDateTime.now();
//         passenger.setCreatedAt(now);
//         passenger.setUpdatedAt(now);
        
//         // Inisialisasi list relasi agar tidak null
//         passenger.setSeatList(new ArrayList<>()); 

//         return passenger;
//     }

//     /**
//      * Helper untuk konversi Date ke LocalDate
//      */
//     private LocalDate convertToLocalDate(Date dateToConvert) {
//         return dateToConvert.toInstant()
//                 .atZone(ZoneId.systemDefault())
//                 .toLocalDate();
//     }
// }