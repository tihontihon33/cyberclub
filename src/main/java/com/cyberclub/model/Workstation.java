package com.cyberclub.model;

public class Workstation {
    private Long id;
    private Long zoneId;
    private String zoneName;
    private String seatNumber;
    private String specs;
    private WorkstationStatus status;

    public Workstation() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getZoneId() { return zoneId; }
    public void setZoneId(Long zoneId) { this.zoneId = zoneId; }
    public String getZoneName() { return zoneName; }
    public void setZoneName(String zoneName) { this.zoneName = zoneName; }
    public String getSeatNumber() { return seatNumber; }
    public void setSeatNumber(String seatNumber) { this.seatNumber = seatNumber; }
    public String getSpecs() { return specs; }
    public void setSpecs(String specs) { this.specs = specs; }
    public WorkstationStatus getStatus() { return status; }
    public void setStatus(WorkstationStatus status) { this.status = status; }
}
