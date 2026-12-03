package com.sharebite.dto;

public class PickupAssignRequest {
    private String notes;
    private String volunteerId;

    public PickupAssignRequest() {}

    public PickupAssignRequest(String notes) {
        this.notes = notes;
    }

    public PickupAssignRequest(String notes, String volunteerId) {
        this.notes = notes;
        this.volunteerId = volunteerId;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getVolunteerId() {
        return volunteerId;
    }

    public void setVolunteerId(String volunteerId) {
        this.volunteerId = volunteerId;
    }
}
