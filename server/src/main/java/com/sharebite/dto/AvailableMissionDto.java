package com.sharebite.dto;

import com.sharebite.model.FoodCategory;
import com.sharebite.model.StorageCondition;

import java.time.Instant;

public class AvailableMissionDto {
    private String claimId;
    private String donationId;
    private String donationTitle;
    private FoodCategory foodCategory;
    private Integer estimatedServings;
    private Double quantity;
    private String unit;
    private StorageCondition storageConditions;
    private String donorName;
    private String pickupAddress;
    private Double pickupLatitude;
    private Double pickupLongitude;
    private Instant pickupDeadline;
    private String ngoId;
    private String ngoName;
    private String ngoAddress;
    private Integer allocatedServings;
    private Instant reservedAt;

    public AvailableMissionDto() {}

    public String getClaimId() {
        return claimId;
    }

    public void setClaimId(String claimId) {
        this.claimId = claimId;
    }

    public String getDonationId() {
        return donationId;
    }

    public void setDonationId(String donationId) {
        this.donationId = donationId;
    }

    public String getDonationTitle() {
        return donationTitle;
    }

    public void setDonationTitle(String donationTitle) {
        this.donationTitle = donationTitle;
    }

    public FoodCategory getFoodCategory() {
        return foodCategory;
    }

    public void setFoodCategory(FoodCategory foodCategory) {
        this.foodCategory = foodCategory;
    }

    public Integer getEstimatedServings() {
        return estimatedServings;
    }

    public void setEstimatedServings(Integer estimatedServings) {
        this.estimatedServings = estimatedServings;
    }

    public Double getQuantity() {
        return quantity;
    }

    public void setQuantity(Double quantity) {
        this.quantity = quantity;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public StorageCondition getStorageConditions() {
        return storageConditions;
    }

    public void setStorageConditions(StorageCondition storageConditions) {
        this.storageConditions = storageConditions;
    }

    public String getDonorName() {
        return donorName;
    }

    public void setDonorName(String donorName) {
        this.donorName = donorName;
    }

    public String getPickupAddress() {
        return pickupAddress;
    }

    public void setPickupAddress(String pickupAddress) {
        this.pickupAddress = pickupAddress;
    }

    public Double getPickupLatitude() {
        return pickupLatitude;
    }

    public void setPickupLatitude(Double pickupLatitude) {
        this.pickupLatitude = pickupLatitude;
    }

    public Double getPickupLongitude() {
        return pickupLongitude;
    }

    public void setPickupLongitude(Double pickupLongitude) {
        this.pickupLongitude = pickupLongitude;
    }

    public Instant getPickupDeadline() {
        return pickupDeadline;
    }

    public void setPickupDeadline(Instant pickupDeadline) {
        this.pickupDeadline = pickupDeadline;
    }

    public String getNgoId() {
        return ngoId;
    }

    public void setNgoId(String ngoId) {
        this.ngoId = ngoId;
    }

    public String getNgoName() {
        return ngoName;
    }

    public void setNgoName(String ngoName) {
        this.ngoName = ngoName;
    }

    public String getNgoAddress() {
        return ngoAddress;
    }

    public void setNgoAddress(String ngoAddress) {
        this.ngoAddress = ngoAddress;
    }

    public Integer getAllocatedServings() {
        return allocatedServings;
    }

    public void setAllocatedServings(Integer allocatedServings) {
        this.allocatedServings = allocatedServings;
    }

    public Instant getReservedAt() {
        return reservedAt;
    }

    public void setReservedAt(Instant reservedAt) {
        this.reservedAt = reservedAt;
    }
}
