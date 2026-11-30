package com.ayurvedacare.service;

import com.ayurvedacare.model.*;
import com.ayurvedacare.repository.BusinessRepository;
import com.ayurvedacare.repository.ProductRepository;
import com.ayurvedacare.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
public class DatabaseSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;

    public DatabaseSeeder(UserRepository userRepository,
                          BusinessRepository businessRepository,
                          ProductRepository productRepository,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.productRepository = productRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        // Update any existing products with reliable local SVG paths
        for (Product p : productRepository.findAll()) {
            String nameLower = p.getName().toLowerCase();
            if (nameLower.contains("triphala")) p.setImagesJson("/images/triphala.svg");
            else if (nameLower.contains("ashwagandha")) p.setImagesJson("/images/ashwagandha.svg");
            else if (nameLower.contains("kshirabala")) p.setImagesJson("/images/taila.svg");
            else if (nameLower.contains("drakshasava")) p.setImagesJson("/images/asava.svg");
            else if (nameLower.contains("shilajit")) p.setImagesJson("/images/shilajit.svg");
            else if (nameLower.contains("kumkumadi")) p.setImagesJson("/images/kumkumadi.svg");
            productRepository.save(p);
        }

        if (userRepository.count() > 0) {
            return; // Database already seeded
        }

        // 1. Platform Admin
        User admin = new User(
                "Platform Administrator",
                "admin@ayurvedacare.com",
                passwordEncoder.encode("Admin@12345"),
                Role.PLATFORM_ADMIN,
                null
        );
        userRepository.save(admin);

        // 2. Merchant 1 - Kerala Ayurveda & Herbals
        User merchant1 = new User(
                "Dr. K. Ramanathan",
                "merchant@keralaherbals.com",
                passwordEncoder.encode("Merchant@12345"),
                Role.BUSINESS_OWNER,
                null
        );
        merchant1 = userRepository.save(merchant1);

        Business b1 = new Business(
                merchant1.getId(),
                "Kerala Ayurveda & Herbals",
                "kerala-ayurveda",
                "Authentic traditional wellness products crafted in accordance with classical Ashtanga Hridayam formulations."
        );
        b1.setLogoUrl("https://images.unsplash.com/photo-1540555700478-4be289fbecef?w=400&auto=format&fit=crop&q=80");
        b1.setTagline("Pure Botanical Wisdom from God's Own Country");
        b1.setContactEmail("contact@keralaherbals.com");
        b1.setContactPhone("+91-484-2567890");
        b1.setShippingPolicy("Dispatched within 24 hours. Delivery within 3-4 working days via Express Cargo.");
        b1.setReturnPolicy("14-day hassle-free returns on unsealed containers.");
        b1.setDisclaimerPolicy("Statements have not been evaluated by statutory drug authorities. Traditional Ayurvedic dietary supplements.");
        b1.setStoreStatus(StoreStatus.PUBLISHED);
        b1 = businessRepository.save(b1);

        merchant1.setBusinessId(b1.getId());
        userRepository.save(merchant1);

        // 3. Merchant 2 - Himalayan Veda Apothecary
        User merchant2 = new User(
                "Acharya Devashish",
                "merchant@himalayanveda.com",
                passwordEncoder.encode("Merchant@12345"),
                Role.BUSINESS_OWNER,
                null
        );
        merchant2 = userRepository.save(merchant2);

        Business b2 = new Business(
                merchant2.getId(),
                "Himalayan Veda Apothecary",
                "himalayan-veda",
                "Wildcrafted high-altitude Himalayan herbs and cold-pressed medicinal oils."
        );
        b2.setLogoUrl("https://images.unsplash.com/photo-1512290900672-1f48627b9468?w=400&auto=format&fit=crop&q=80");
        b2.setTagline("Wildcrafted Herbs from the High Valleys");
        b2.setContactEmail("care@himalayanveda.com");
        b2.setContactPhone("+91-135-2456789");
        b2.setShippingPolicy("Standard regional delivery in 4-6 business days.");
        b2.setReturnPolicy("7-day return policy for unopened items.");
        b2.setDisclaimerPolicy("Classical dietary supplement. Not intended for diagnosis or cure of clinical ailments.");
        b2.setStoreStatus(StoreStatus.PUBLISHED);
        b2 = businessRepository.save(b2);

        merchant2.setBusinessId(b2.getId());
        userRepository.save(merchant2);

        // 4. Test Customer
        User customer = new User(
                "Priya Sharma",
                "customer@gmail.com",
                passwordEncoder.encode("Customer@12345"),
                Role.CUSTOMER,
                null
        );
        customer.setPhone("+91-9876543210");
        customer.setShippingAddress("Flat 402, Lotus Residency, Indiranagar, Bengaluru, KA 560038");
        userRepository.save(customer);

        // 5. Products for Kerala Ayurveda (Business 1)
        Product p1 = new Product();
        p1.setBusinessId(b1.getId());
        p1.setName("Organic Triphala Churna");
        p1.setDescription("Authentic classical formulation combining Amalaki, Haritaki, and Bibhitaki for digestive rhythm and gentle daily cleansing.");
        p1.setCategory("Digestive Wellness");
        p1.setPrice(new BigDecimal("299.00"));
        p1.setStockQuantity(45);
        p1.setSku("KAH-TRIPH-01");
        p1.setClassicalForm(ClassicalForm.Churna);
        p1.setDoshaSuitability("Tridoshic (Vata, Pitta, Kapha)");
        p1.setBotanicalIngredients("Emblica officinalis (Amalaki), Terminalia chebula (Haritaki), Terminalia bellirica (Bibhitaki)");
        p1.setPublished(true);
        p1.setImagesJson("/images/triphala.svg");
        productRepository.save(p1);

        Product p2 = new Product();
        p2.setBusinessId(b1.getId());
        p2.setName("Ashwagandha Rasayana Vati");
        p2.setDescription("Potent adaptogenic tablets designed to alleviate stress, support adrenal balance, and enhance physical vigor.");
        p2.setCategory("Vitality & Stress");
        p2.setPrice(new BigDecimal("450.00"));
        p2.setStockQuantity(30);
        p2.setSku("KAH-ASHWA-02");
        p2.setClassicalForm(ClassicalForm.Vati);
        p2.setDoshaSuitability("Vata, Kapha");
        p2.setBotanicalIngredients("Withania somnifera (Ashwagandha root 500mg), Piper longum (Pippali)");
        p2.setPublished(true);
        p2.setImagesJson("/images/ashwagandha.svg");
        productRepository.save(p2);

        Product p3 = new Product();
        p3.setBusinessId(b1.getId());
        p3.setName("Kshirabala Taila 101");
        p3.setDescription("Concentrated classical medicated sesame oil for neuromuscular rejuvenation and joint nourishment.");
        p3.setCategory("Joints & Oils");
        p3.setPrice(new BigDecimal("580.00"));
        p3.setStockQuantity(20);
        p3.setSku("KAH-KSHIRA-03");
        p3.setClassicalForm(ClassicalForm.Taila);
        p3.setDoshaSuitability("Vata");
        p3.setBotanicalIngredients("Sida cordifolia (Bala root), Cow milk, Cold-pressed Sesame oil");
        p3.setPublished(true);
        p3.setImagesJson("/images/taila.svg");
        productRepository.save(p3);

        Product p4 = new Product();
        p4.setBusinessId(b1.getId());
        p4.setName("Drakshasava Classical Tonic");
        p4.setDescription("Naturally fermented botanical tonic promoting digestive agni, appetite stimulation, and post-illness strength.");
        p4.setCategory("Classical Asavas");
        p4.setPrice(new BigDecimal("320.00"));
        p4.setStockQuantity(3); // Under 5 - LOW STOCK ALERT TEST CASE (FR-33)!
        p4.setSku("KAH-DRAKSHA-04");
        p4.setClassicalForm(ClassicalForm.Asava);
        p4.setDoshaSuitability("Vata, Pitta");
        p4.setBotanicalIngredients("Vitis vinifera (Dry raisins), Dhataki flowers, Cinnamon, Cardamom");
        p4.setPublished(true);
        p4.setImagesJson("/images/asava.svg");
        productRepository.save(p4);

        // 6. Products for Himalayan Veda (Business 2)
        Product p5 = new Product();
        p5.setBusinessId(b2.getId());
        p5.setName("High-Altitude Shilajit Resin");
        p5.setDescription("Purified grade-A mineral pitch harvested from Himalayan elevations above 16,000 feet, rich in fulvic acid.");
        p5.setCategory("Immunity & Vigor");
        p5.setPrice(new BigDecimal("1299.00"));
        p5.setStockQuantity(25);
        p5.setSku("HVA-SHILAJ-01");
        p5.setClassicalForm(ClassicalForm.Other);
        p5.setDoshaSuitability("Tridoshic");
        p5.setBotanicalIngredients("Purified Asphaltum punjabianum (Shilajit > 75% Fulvic Acid)");
        p5.setPublished(true);
        p5.setImagesJson("/images/shilajit.svg");
        productRepository.save(p5);

        Product p6 = new Product();
        p6.setBusinessId(b2.getId());
        p6.setName("Kumkumadi Supreme Beauty Taila");
        p6.setDescription("Kashmiri Saffron infused radiance elixir for facial luminosity, texture smoothing, and hyperpigmentation reduction.");
        p6.setCategory("Skincare & Oils");
        p6.setPrice(new BigDecimal("990.00"));
        p6.setStockQuantity(18);
        p6.setSku("HVA-KUMKUM-02");
        p6.setClassicalForm(ClassicalForm.Taila);
        p6.setDoshaSuitability("Pitta, Vata");
        p6.setBotanicalIngredients("Crocus sativus (Kashmiri Saffron), Sandalwood, Lotus stamen, Vetiver");
        p6.setPublished(true);
        p6.setImagesJson("/images/kumkumadi.svg");
        productRepository.save(p6);
    }
}
