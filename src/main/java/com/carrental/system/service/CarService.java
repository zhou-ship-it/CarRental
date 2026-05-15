package com.carrental.system.service;

import com.carrental.system.entity.Car;
import com.carrental.system.entity.CarVariant;
import com.carrental.system.repository.CarRepository;
import com.carrental.system.repository.CarVariantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class CarService {

    private final CarVariantRepository variantRepository;
    private final CarRepository carRepository;
    private final String UPLOAD_DIR = "uploads/cars/";

    public CarService(CarVariantRepository variantRepository, CarRepository carRepository) {
        this.variantRepository = variantRepository;
        this.carRepository = carRepository;
    }

    private String saveFile(MultipartFile file) throws IOException {
        Path dir = Paths.get(UPLOAD_DIR);
        if (!Files.exists(dir)) Files.createDirectories(dir);
        String fileName = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();
        Path filePath = dir.resolve(fileName);
        Files.copy(file.getInputStream(), filePath);
        return fileName;
    }

    @Transactional
    public CarVariant saveVariant(CarVariant variant, MultipartFile imageFile) {
        System.out.println("=== SERVICE SAVE VARIANT ===");
        System.out.println("Model: " + variant.getModelName());
        System.out.println("Brand: " + variant.getBrand());
        System.out.println("Price: " + variant.getPricePerDay());
        System.out.println("Quantity received: " + variant.getQuantity());  // Add debug
        
        try {
            // Ensure deleted is false for new variants
            variant.setDeleted(false);
            if (variant.getQuantity() == null) {
                variant.setQuantity(0);
            }
            // Handle image upload
            if (imageFile != null && !imageFile.isEmpty()) {
                try {
                    String fileName = saveFile(imageFile);
                    variant.setImageUrl(fileName);
                    System.out.println("Image saved: " + fileName);
                    
                    
                } catch (IOException e) {
                    System.err.println("Image save failed: " + e.getMessage());
                    // Continue without image - don't fail the whole operation
                }
            } else {
                System.out.println("No image uploaded");
            }
            
            System.out.println("Saving variant to database...");
            CarVariant saved = variantRepository.save(variant);
            System.out.println("Variant saved with ID: " + saved.getId());
            System.out.println("Deleted flag: " + saved.getDeleted());
            
            return saved;
        } catch (Exception e) {
            System.err.println("Exception: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Error saving variant: " + e.getMessage(), e);
        }
    }

    @Transactional
    public Car saveCar(Car car, Long variantId) {
        CarVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new RuntimeException("Variant not found"));
        car.setVariant(variant);
        car.setStatus(Car.CarStatus.AVAILABLE);
        car.setDeleted(false);  // Explicitly set deleted to false
        return carRepository.save(car);
    }
 // In CarService.java

    public Optional<CarVariant> getVariantById(Long id) {
        return variantRepository.findById(id);
    }

    @Transactional
    public CarVariant updateVariant(Long id, CarVariant updatedVariant, MultipartFile imageFile) {
        CarVariant existing = variantRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Variant not found"));
        
        // Update fields (don't change ID or deleted flag)
        existing.setModelName(updatedVariant.getModelName());
        existing.setBrand(updatedVariant.getBrand());
        existing.setSpecs(updatedVariant.getSpecs());
        existing.setFeatures(updatedVariant.getFeatures());
        existing.setPricePerDay(updatedVariant.getPricePerDay());
        existing.setQuantity(updatedVariant.getQuantity());
        
        // Handle new image upload
        if (imageFile != null && !imageFile.isEmpty()) {
            try {
                String fileName = saveFile(imageFile);
                existing.setImageUrl(fileName);
            } catch (IOException e) {
                throw new RuntimeException("Error updating image", e);
            }
        }
        
        // Save the existing entity (this updates, doesn't create new)
        return variantRepository.save(existing);
    }
    
    public List<CarVariant> getAllVariants() {
        return variantRepository.findByDeletedFalse();
    }

    public List<Car> getAllCars() {
        List<Car> allCars = carRepository.findByDeletedFalse();
        return allCars.stream()
            .filter(car -> car.getVariant() != null)
            .filter(car -> car.getVariant().getDeleted() == null || !car.getVariant().getDeleted())
            .toList();
    }
    
    @Transactional
    public void softDeleteVariant(Long id) {
        CarVariant variant = variantRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Variant not found"));
        
        // Check for any cars (including deleted ones) or active bookings
        long activeCarCount = carRepository.countByVariantId(id);
        
        if (activeCarCount > 0) {
            throw new RuntimeException("Cannot delete variant: " + activeCarCount + " car(s) are still assigned to it. Please delete or reassign the cars first.");
        }
        
        variant.setDeleted(true);
        variantRepository.save(variant);
    }

    @Transactional
    public void softDeleteCar(Long id) {
        Car car = carRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Car not found"));
        if (car.getStatus() == Car.CarStatus.RENTED) {
            throw new RuntimeException("Cannot delete a car that is currently rented.");
        }
        car.setDeleted(true);
        carRepository.save(car);
    }
    
    public List<Car> getCarsByVariantId(Long variantId) {
        return carRepository.findByVariantIdAndDeletedFalse(variantId);
    }
    
    public Car getCarById(Long id) {
        return carRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Car not found"));
    }

    @Transactional
    public Car updateCar(Car car) {
        return carRepository.save(car);
    }
}