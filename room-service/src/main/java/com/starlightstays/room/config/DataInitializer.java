package com.starlightstays.room.config;

import com.starlightstays.room.entity.*;
import com.starlightstays.room.repository.PropertyRepository;
import com.starlightstays.room.repository.RoomRepository;
import com.starlightstays.room.repository.SeasonalPricingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final PropertyRepository propertyRepository;
    private final RoomRepository roomRepository;
    private final SeasonalPricingRepository seasonalPricingRepository;

    public DataInitializer(PropertyRepository propertyRepository,
                           RoomRepository roomRepository,
                           SeasonalPricingRepository seasonalPricingRepository) {
        this.propertyRepository = propertyRepository;
        this.roomRepository = roomRepository;
        this.seasonalPricingRepository = seasonalPricingRepository;
    }

    @Override
    public void run(String... args) {
        if (propertyRepository.count() > 0) {
            return;
        }

        // 1. Mumbai Property
        Property mumbai = new Property(null, "Starlight Oceanfront Resort", "Mumbai", "Marine Drive, Nariman Point, Mumbai 400021", "Luxury beachfront resort with scenic sea views and infinity pools", true);
        mumbai = propertyRepository.save(mumbai);

        roomRepository.save(new Room(null, mumbai.getId(), "101", RoomType.STANDARD, 2, new BigDecimal("2500.00"), "AC, Wi-Fi, Ocean View", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, mumbai.getId(), "102", RoomType.STANDARD, 2, new BigDecimal("2500.00"), "AC, Wi-Fi", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, mumbai.getId(), "201", RoomType.DELUXE, 3, new BigDecimal("4500.00"), "AC, Wi-Fi, Balcony, Mini-bar", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, mumbai.getId(), "202", RoomType.DELUXE, 3, new BigDecimal("4500.00"), "AC, Wi-Fi, Balcony", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, mumbai.getId(), "301", RoomType.SUITE, 4, new BigDecimal("8000.00"), "King Bed, Jacuzzi, Sea View, Lounge", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, mumbai.getId(), "302", RoomType.SUITE, 4, new BigDecimal("8500.00"), "King Bed, Jacuzzi, Sea View", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, mumbai.getId(), "401", RoomType.VILLA, 6, new BigDecimal("15000.00"), "Private Pool, Butler, Garden, 3 Bedrooms", RoomStatus.ACTIVE));

        // Peak vacation season rule for Mumbai
        seasonalPricingRepository.save(new SeasonalPricing(
                null,
                mumbai.getId(),
                "Peak Vacation Season",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2027, 1, 15),
                new BigDecimal("1.50")
        ));

        // 2. Manali Property
        Property manali = new Property(null, "Starlight Highland Palace", "Manali", "Mall Road, Manali, Himachal Pradesh 175131", "Serene hillside retreat nestled in Himalayan pine valleys", true);
        manali = propertyRepository.save(manali);

        roomRepository.save(new Room(null, manali.getId(), "101", RoomType.STANDARD, 2, new BigDecimal("2000.00"), "Heater, Wi-Fi, Mountain View", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, manali.getId(), "102", RoomType.STANDARD, 2, new BigDecimal("2000.00"), "Heater, Wi-Fi", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, manali.getId(), "201", RoomType.DELUXE, 3, new BigDecimal("3800.00"), "Heater, Wi-Fi, Fireplace, Valley View", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, manali.getId(), "202", RoomType.DELUXE, 3, new BigDecimal("3800.00"), "Heater, Wi-Fi, Fireplace", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, manali.getId(), "301", RoomType.SUITE, 4, new BigDecimal("7200.00"), "Panoramic Balcony, Heated Floor, Cedar Wood Interiors", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, manali.getId(), "401", RoomType.VILLA, 5, new BigDecimal("12000.00"), "Chalet Villa, Private Garden, Firepit", RoomStatus.ACTIVE));

        // 3. Jaipur Property
        Property jaipur = new Property(null, "Starlight Royal Oasis", "Jaipur", "Amber Fort Road, Jaipur, Rajasthan 302001", "Heritage royal palace with authentic Rajputana architecture", true);
        jaipur = propertyRepository.save(jaipur);

        roomRepository.save(new Room(null, jaipur.getId(), "101", RoomType.STANDARD, 2, new BigDecimal("2200.00"), "AC, Wi-Fi, Courtyard View", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, jaipur.getId(), "102", RoomType.STANDARD, 2, new BigDecimal("2200.00"), "AC, Wi-Fi", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, jaipur.getId(), "103", RoomType.STANDARD, 2, new BigDecimal("2200.00"), "AC, Wi-Fi", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, jaipur.getId(), "201", RoomType.DELUXE, 3, new BigDecimal("4000.00"), "AC, Wi-Fi, Royal Balcony", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, jaipur.getId(), "202", RoomType.DELUXE, 3, new BigDecimal("4000.00"), "AC, Wi-Fi, Royal Balcony", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, jaipur.getId(), "203", RoomType.DELUXE, 3, new BigDecimal("4000.00"), "AC, Wi-Fi", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, jaipur.getId(), "301", RoomType.SUITE, 4, new BigDecimal("7500.00"), "Maharaja Suite, Traditional Decor, Chandelier", RoomStatus.ACTIVE));
        roomRepository.save(new Room(null, jaipur.getId(), "401", RoomType.VILLA, 6, new BigDecimal("14000.00"), "Royal Haveli Villa, Private Plunge Pool", RoomStatus.ACTIVE));

        log.info("Successfully seeded 3 properties, 21 rooms, and 1 peak vacation seasonal pricing rule!");
    }
}
