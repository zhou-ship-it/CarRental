package com.carrental.system.controller;

import com.carrental.system.entity.Car;
import com.carrental.system.entity.CarVariant;
import com.carrental.system.service.CarService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequestMapping("/admin")
public class CarController {

    private final CarService carService;

    public CarController(CarService carService) {
        this.carService = carService;
    }

    // --- Variant Management ---
    @GetMapping("/variants")
    public String listVariants(Model model) {
        model.addAttribute("variants", carService.getAllVariants());
        return "admin/variants";
    }

    @GetMapping("/variants/new")
    public String newVariantForm(Model model) {
        model.addAttribute("variant", new CarVariant());
        return "admin/variant-form";
    }

    @PostMapping("/variants/save")
    public String saveVariant(@ModelAttribute CarVariant variant, 
                              @RequestParam("imageFile") MultipartFile imageFile, 
                              Model model) {
        try {
            System.out.println("=== SAVE VARIANT DEBUG ===");
            System.out.println("Model Name: " + variant.getModelName());
            System.out.println("Brand: " + variant.getBrand());
            System.out.println("Price: " + variant.getPricePerDay());
            System.out.println("Image File Empty: " + (imageFile == null || imageFile.isEmpty()));
            
            if (variant.getModelName() == null || variant.getModelName().isEmpty()) {
                model.addAttribute("error", "Model name is required");
                return "admin/variant-form";
            }
            if (variant.getBrand() == null || variant.getBrand().isEmpty()) {
                model.addAttribute("error", "Brand is required");
                return "admin/variant-form";
            }
            if (variant.getPricePerDay() == null || variant.getPricePerDay().compareTo(java.math.BigDecimal.ZERO) <= 0) {
                model.addAttribute("error", "Price must be greater than 0");
                return "admin/variant-form";
            }
            
            System.out.println("Calling service to save variant...");
            CarVariant saved = carService.saveVariant(variant, imageFile);
            System.out.println("Variant saved with ID: " + saved.getId());
            
            return "redirect:/admin/variants";
        } catch (Exception e) {
            System.out.println("ERROR: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("error", e.getMessage());
            return "admin/variant-form";
        }
    }

    // --- Car Management ---
    @GetMapping("/cars")
    public String listCars(Model model) {
        model.addAttribute("cars", carService.getAllCars());
        return "admin/variants";  // Reuse the variants page which already shows cars per variant
    }

    @GetMapping("/cars/new")
    public String newCarForm(@RequestParam(value = "variantId", required = false) Long variantId, Model model) {
        model.addAttribute("car", new Car());
        model.addAttribute("variants", carService.getAllVariants());
        model.addAttribute("preSelectedVariantId", variantId);
        return "admin/car-form";
    }

    @PostMapping("/cars/save")
    public String saveCar(@ModelAttribute Car car, @RequestParam("variantId") Long variantId) {
        carService.saveCar(car, variantId);
        return "redirect:/admin/variants";  // Redirect to variants page instead
    }
    
 // GET: Show edit form with pre-filled data
    @GetMapping("/variants/edit/{id}")
    public String editVariantForm(@PathVariable Long id, Model model) {
        CarVariant variant = carService.getVariantById(id)
                .orElseThrow(() -> new RuntimeException("Variant not found"));
        model.addAttribute("variant", variant);
        return "admin/variant-form"; // Reuse the same form
    }
    
    @PostMapping("/variants/delete/{id}")
    public String deleteVariant(@PathVariable Long id) {
        try {
            carService.softDeleteVariant(id);
        } catch (RuntimeException e) {
            // In production, redirect with error message. For now, log and continue.
            e.printStackTrace();
        }
        return "redirect:/admin/variants";
    }

    @PostMapping("/cars/delete/{id}")
    public String deleteCar(@PathVariable Long id) {
        try {
            carService.softDeleteCar(id);
        } catch (RuntimeException e) {
            e.printStackTrace();
        }
        return "redirect:/admin/cars";
    }

    // POST: Handle update (same endpoint as save, but with ID)
    @PostMapping("/variants/update/{id}")
    public String updateVariant(@PathVariable Long id,
                                @ModelAttribute CarVariant variant,
                                @RequestParam("imageFile") MultipartFile imageFile,
                                Model model) {
        try {
            // Make sure the variant has the correct ID
            variant.setId(id);
            
            // Basic validation
            if (variant.getModelName() == null || variant.getModelName().isEmpty()) {
                model.addAttribute("error", "Model name is required");
                model.addAttribute("variant", variant);
                return "admin/variant-form";
            }
            if (variant.getPricePerDay() == null || variant.getPricePerDay().compareTo(java.math.BigDecimal.ZERO) <= 0) {
                model.addAttribute("error", "Price must be greater than 0");
                model.addAttribute("variant", variant);
                return "admin/variant-form";
            }
            
            carService.updateVariant(id, variant, imageFile);
            return "redirect:/admin/variants";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("variant", variant);
            return "admin/variant-form";
        }
    }
}