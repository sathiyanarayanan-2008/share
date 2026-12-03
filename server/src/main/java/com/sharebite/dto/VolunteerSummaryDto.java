package com.sharebite.dto;

import com.sharebite.model.VerificationStatus;

public class VolunteerSummaryDto {
    private String id;
    private String name;
    private String email;
    private String phone;
    private VerificationStatus verificationStatus;

    public VolunteerSummaryDto() {}

    public VolunteerSummaryDto(String id, String name, String email, String phone, VerificationStatus verificationStatus) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.verificationStatus = verificationStatus;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public VerificationStatus getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(VerificationStatus verificationStatus) {
        this.verificationStatus = verificationStatus;
    }
}
