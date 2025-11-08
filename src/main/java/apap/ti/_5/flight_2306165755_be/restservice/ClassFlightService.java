package apap.ti._5.flight_2306165755_be.restservice;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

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
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ClassFlightService {
    private final FlightRepository flightRepository; // Masih butuh Flight untuk cek capacity
    private final ClassFlightRepository classFlightRepository;
    private final SeatRepository seatRepository;
    private final SeatService seatService;
    /**
     * Helper method untuk mengelola entitas Seat saat seatCapacity ClassFlight berubah.
     */
    private void manageSeats(ClassFlight classFlight, int newCapacity, String flightId) {
        int bookedSeatCount = seatRepository.countByClassFlightAndIsBookedTrue(classFlight);
        int currentCapacity = classFlight.getSeatCapacity();

        if (newCapacity < bookedSeatCount) {
            throw new IllegalStateException("Kapasitas kursi baru (" + newCapacity + 
                                            ") tidak boleh kurang dari kursi yang sudah terbooking (" + bookedSeatCount + 
                                            ") untuk kelas " + classFlight.getClassType() + ".");
        }

        if (newCapacity > currentCapacity) {
            int seatsToGenerate = newCapacity - currentCapacity;
            String classPrefix = classFlight.getClassType().substring(0, Math.min(2, classFlight.getClassType().length())).toUpperCase();
            String seatPrefix = flightId + "-" + classPrefix;
            int startNumber = currentCapacity + 1;
            
            List<Seat> newSeats = new ArrayList<>();
            for (int i = 0; i < seatsToGenerate; i++) {
                Seat newSeat = Seat.builder()
                    .classFlight(classFlight)
                    .seatCode(String.format("%s%03d", seatPrefix, startNumber + i))
                    .isBooked(false)
                    .build();
                newSeats.add(newSeat);
            }
            seatRepository.saveAll(newSeats);
            if (classFlight.getClassSeats() == null) {
                classFlight.setClassSeats(new ArrayList<>());
            }
            classFlight.getClassSeats().addAll(newSeats);

        } else if (newCapacity < currentCapacity) {
            int seatsToDelete = currentCapacity - newCapacity;
            List<Seat> unbookedSeats = seatRepository.findByClassFlightAndIsBookedFalseOrderBySeatCodeDesc(classFlight);
            List<Seat> seatsToRemove = unbookedSeats.stream()
                                                    .limit(seatsToDelete)
                                                    .collect(Collectors.toList());
            seatRepository.deleteAll(seatsToRemove);
            // if (classFlight.getClassSeats() != null) {
            //     classFlight.getClassSeats().removeAll(seatsToRemove);
            // }
        }
        classFlight.setSeatCapacity(newCapacity);
        classFlight.setAvailableSeats(newCapacity - bookedSeatCount); 
    }

    public List<ClassFlight> createClassFlights(Flight flight, List<ClassFlightRequest> classRequests) {
        Set<String> classTypes = new HashSet<>();
        for (ClassFlightRequest classReq : classRequests) {
            if (!classTypes.add(classReq.getClassType().toUpperCase())) { // Tambahkan dan cek
                throw new IllegalStateException("Class type '" + classReq.getClassType() + "' sudah terdaftar dalam permintaan ini. Nama kelas harus unik.");
            }
        }

        boolean hasConflict = classRequests.stream()
            .anyMatch(request -> 
                flight.getClasses().stream()
                    .anyMatch(existingCf -> existingCf.getClassType().equalsIgnoreCase(request.getClassType()))
            );

        if (hasConflict) {
            throw new IllegalStateException("Satu atau lebih Class Type yang diminta sudah terdaftar.");
        }
            
        int airplaneCapacity = flight.getAirplane().getSeatCapacity();
        int newTotalCapacity = 0;
        
        for (ClassFlightRequest classReq : classRequests) {
            newTotalCapacity += classReq.getSeatCapacity();
        }
        if (newTotalCapacity > airplaneCapacity) {
            throw new IllegalStateException("Total kapasitas kursi (" + newTotalCapacity + 
                                            ") MELEBIHI kapasitas pesawat (" + airplaneCapacity + ")");
        }
        
        List<ClassFlight> createdClasses = new ArrayList<>();
        for (ClassFlightRequest classReq : classRequests) {
            if (classReq.getPrice() < 1) {
                throw new IllegalArgumentException("Harga tidak boleh kurang dari 1");
            }
            if (classReq.getSeatCapacity() < 1) {
                throw new IllegalArgumentException("Seats capacity tidak boleh kurang dari 1");
            }

            ClassFlight newCf = ClassFlight.builder()
                .flight(flight) 
                .classType(classReq.getClassType())
                .price(classReq.getPrice())
                .seatCapacity(0) 
                .availableSeats(0)
                .build();
                
            ClassFlight savedCf = classFlightRepository.save(newCf); 
            // flight.getClasses().add(newCf);
            manageSeats(savedCf, classReq.getSeatCapacity(), flight.getId()); 
            createdClasses.add(classFlightRepository.save(savedCf)); 
        }
        
        return createdClasses;
    }

   public List<ClassFlight> updateFlightClasses(String flightId, List<ClassFlightRequest> classRequests) {
        Flight existingFlight = flightRepository.findById(flightId)
        .orElseThrow(() -> new NoSuchElementException("Flight not found with ID: " + flightId));
        Set<String> requestClassTypes = new HashSet<>();
        for (ClassFlightRequest classReq : classRequests) {
            if (!requestClassTypes.add(classReq.getClassType().toUpperCase())) {
                throw new IllegalStateException("Class type '" + classReq.getClassType() + "' duplicated in the request.");
            }
        }

        
        int airplaneCapacity = existingFlight.getAirplane().getSeatCapacity();
        int newTotalCapacity = classRequests.stream()
            .mapToInt(ClassFlightRequest::getSeatCapacity)
            .sum();

        if (newTotalCapacity > airplaneCapacity) {
            throw new IllegalStateException("Total kapasitas kursi baru (" + newTotalCapacity + 
                                            ") MELEBIHI kapasitas pesawat (" + airplaneCapacity + ")");
        }
        
        List<ClassFlight> updatedClasses = new ArrayList<>();
        Set<Integer> updatedIds = classRequests.stream()
            .filter(r -> r.getId() != null)
            .map(ClassFlightRequest::getId)
            .collect(Collectors.toSet());

        for (ClassFlightRequest classReq : classRequests) {
            if (classReq.getId() != null) {
                ClassFlight cf = classFlightRepository.findById(classReq.getId())
                    .orElseThrow(() -> new NoSuchElementException("ClassFlight not found with ID: " + classReq.getId()));

                int currentCapacity = cf.getSeatCapacity();
                int requestedCapacity = classReq.getSeatCapacity();

                if (requestedCapacity < currentCapacity) {
                    long bookedSeats = seatRepository.countByClassFlightAndIsBookedTrue(cf);
                    if (requestedCapacity < bookedSeats) {
                        throw new IllegalStateException(
                            "Gagal mengurangi kapasitas kelas '" + cf.getClassType() + "'. " +
                            "Minimal kapasitas adalah " + bookedSeats + " karena sudah ada kursi terbooking."
                        );
                    }
                }
                
                if (requestedCapacity == 0) {
                    if (seatRepository.countByClassFlightAndIsBookedTrue(cf) > 0) {
                        throw new IllegalStateException("Tidak bisa menghapus kelas '" + cf.getClassType() + "' karena masih ada kursi terbooking.");
                    }
                    classFlightRepository.delete(cf);
                    continue; 
                } else {
                    cf.setClassType(classReq.getClassType()); 
                    cf.setPrice(classReq.getPrice());
                    manageSeats(cf, requestedCapacity, flightId); 
                    updatedClasses.add(classFlightRepository.save(cf));
                }
            } else {
                    ClassFlight newCf = ClassFlight.builder()
                        .flight(existingFlight)
                        .classType(classReq.getClassType())
                        .price(classReq.getPrice())
                        .seatCapacity(0) 
                        .availableSeats(0)
                        .build();
                        
                    ClassFlight savedCf = classFlightRepository.save(newCf); 
                    
                    manageSeats(savedCf, classReq.getSeatCapacity(), flightId);
                    updatedClasses.add(classFlightRepository.save(savedCf)); 
                }
            }
            return updatedClasses;
        }

    public void unbookAllSeats(String flightId) {
    
        List<ClassFlight> classes = classFlightRepository.findByFlightId(flightId);
        
        if (classes.isEmpty()) {
            return;
        }

        for (ClassFlight classFlight : classes) {
            List<Seat> bookedSeats = seatRepository.findByClassFlightAndIsBookedTrue(classFlight);
            for (Seat seat : bookedSeats) {
                seat.setIsBooked(false);
                seatRepository.save(seat);
            }
            int seatsUnbookedCount = bookedSeats.size();
            classFlight.setAvailableSeats(classFlight.getAvailableSeats() + seatsUnbookedCount);
            
            classFlightRepository.save(classFlight);
        }
    }

    public ClassFlightResponse deleteClassFlight(Integer classFlightId) {
        
        ClassFlight classFlight = classFlightRepository.findById(classFlightId)
            .orElseThrow(() -> new EntityNotFoundException("ClassFlight not found with ID: " + classFlightId));
        
        int bookedSeats = seatRepository.countByClassFlightAndIsBookedTrue(classFlight);
        
        if (bookedSeats > 0) {
            throw new IllegalStateException("Cannot delete class '" + classFlight.getClassType() + 
                                            "' because it has " + bookedSeats + " booked seats. Please cancel the associated bookings first.");
        }

        classFlightRepository.delete(classFlight);
        return convertToResponse(classFlight);
    }

    public ClassFlightResponse convertToResponse(ClassFlight classFlight){
        List<SeatResponse> seatResponses = classFlight.getClassSeats().stream()
            .map(seatService::convertToResponse) 
            .collect(Collectors.toList());
        int availableSeats = seatRepository.countByClassFlightAndIsBookedFalse(classFlight);
        ClassFlightResponse response = ClassFlightResponse.builder()
        .id(classFlight.getId())
        .airplaneId(classFlight.getFlight().getAirplane().getId())
        .flightId(classFlight.getFlight().getId())
        .classType(classFlight.getClassType())
        .seatCapacity(classFlight.getSeatCapacity())
        .availableSeats(availableSeats)
        .price(classFlight.getPrice())
        .seats(seatResponses)
        .build();
        return response;
    }
}
