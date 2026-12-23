package com.cyberclub.service;

import com.cyberclub.dao.TariffDao;
import com.cyberclub.exception.EntityNotFoundException;
import com.cyberclub.exception.ValidationException;
import com.cyberclub.model.Tariff;

import java.math.BigDecimal;
import java.util.List;

public class TariffService {
    private final TariffDao tariffDao;

    public TariffService(TariffDao tariffDao) {
        this.tariffDao = tariffDao;
    }

    public List<Tariff> getAll() {
        return tariffDao.findAll();
    }

    public Tariff create(String name, BigDecimal hourlyRate, String description) {
        validate(name, hourlyRate);
        Tariff tariff = new Tariff(null, name.trim(), hourlyRate, description == null ? "" : description.trim());
        return tariffDao.save(tariff);
    }

    public Tariff update(Long id, String name, BigDecimal hourlyRate, String description) {
        validate(name, hourlyRate);
        Tariff tariff = tariffDao.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Тариф не найден: id=" + id));
        tariff.setName(name.trim());
        tariff.setHourlyRate(hourlyRate);
        tariff.setDescription(description == null ? "" : description.trim());
        tariffDao.update(tariff);
        return tariff;
    }

    public void delete(Long id) {
        tariffDao.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Тариф не найден: id=" + id));
        tariffDao.delete(id);
    }

    private void validate(String name, BigDecimal hourlyRate) {
        if (name == null || name.isBlank() || name.trim().length() < 2) {
            throw new ValidationException("Название тарифа должно содержать минимум 2 символа");
        }
        if (hourlyRate == null || hourlyRate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Цена за час должна быть положительным числом больше 0");
        }
    }
}
