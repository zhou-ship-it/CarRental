package com.carrental.system.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "car_variants")
public class CarVariant {
    
	 @Id
	    @GeneratedValue(strategy = GenerationType.IDENTITY)
	    private Long id;
	    
	    @NotBlank(message = "Model name is required")
	    @Size(min = 2, max = 100, message = "Model name must be 2-100 characters")
	    @Column(name = "model_name", nullable = false)
	    private String modelName;
	    
	    @NotBlank(message = "Brand is required")
	    @Column(nullable = false)
	    private String brand;
	    
	    @Column(columnDefinition = "TEXT")
	    private String specs;
	    
	    @Column(columnDefinition = "TEXT")
	    private String features;
	    
	    @Positive(message = "Price must be greater than 0")
	    @Column(name = "price_per_day", nullable = false, precision = 10, scale = 2)
	    private BigDecimal pricePerDay;
	    
	    @Column(nullable = false)
	    private Integer quantity = 0;
	    
	    @Column(name = "late_fee_per_10minutes", nullable = false)
	    private java.math.BigDecimal lateFeePer10Minutes = java.math.BigDecimal.ZERO;
	    private String imageUrl;
	    
	 // Add this field
	    @Column(name = "deleted", nullable = false)
	    private Boolean deleted = false;
	    
	    public Boolean getDeleted() {
			return deleted;
		}

	    public java.math.BigDecimal getLateFeePer10Minutes() {
	        return lateFeePer10Minutes;
	    }
	    public void setLateFeePer10Minutes(java.math.BigDecimal lateFeePer10Minutes) {
	        this.lateFeePer10Minutes = lateFeePer10Minutes;
	    }
		public void setDeleted(Boolean deleted) {
			this.deleted = deleted;
		}

		@OneToMany(mappedBy = "variant", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
	    private List<Car> cars = new ArrayList<>();

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getModelName() {
		return modelName;
	}

	public void setModelName(String modelName) {
		this.modelName = modelName;
	}

	public String getBrand() {
		return brand;
	}

	public void setBrand(String brand) {
		this.brand = brand;
	}

	public String getSpecs() {
		return specs;
	}

	public void setSpecs(String specs) {
		this.specs = specs;
	}

	public String getFeatures() {
		return features;
	}

	public void setFeatures(String features) {
		this.features = features;
	}

	public BigDecimal getPricePerDay() {
		return pricePerDay;
	}

	public void setPricePerDay(BigDecimal pricePerDay) {
		this.pricePerDay = pricePerDay;
	}

	public String getImageUrl() {
		return imageUrl;
	}

	public void setImageUrl(String imageUrl) {
		this.imageUrl = imageUrl;
	}

	public List<Car> getCars() {
		return cars;
	}

	public void setCars(List<Car> cars) {
		this.cars = cars;
	}
	
	public Integer getQuantity() {
	    return quantity;
	}

	public void setQuantity(Integer quantity) {
	    this.quantity = quantity;
	}
}