package com.cyberclub.model;

import java.math.BigDecimal;

public class Tariff {
    private Long id;
    private String name;
    private BigDecimal hourlyRate;
    private String description;

    public Tariff() {
    }

    public Tariff(Long id, String name, BigDecimal hourlyRate, String description) {
        this.id = id;
        this.name = name;
        this.hourlyRate = hourlyRate;
        this.description = description;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
