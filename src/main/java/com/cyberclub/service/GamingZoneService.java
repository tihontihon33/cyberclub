package com.cyberclub.service;

import com.cyberclub.dao.GamingZoneDao;
import com.cyberclub.exception.EntityNotFoundException;
import com.cyberclub.exception.ValidationException;
import com.cyberclub.model.GamingZone;

import java.util.List;

public class GamingZoneService {
    private final GamingZoneDao zoneDao;

    public GamingZoneService(GamingZoneDao zoneDao) {
        this.zoneDao = zoneDao;
    }

    public List<GamingZone> getAll() {
        return zoneDao.findAll();
    }

    public GamingZone create(String name, String description) {
        validateName(name);
        GamingZone zone = new GamingZone(null, name.trim(), description == null ? "" : description.trim());
        return zoneDao.save(zone);
    }

    public GamingZone update(Long id, String name, String description) {
        validateName(name);
        GamingZone zone = zoneDao.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Игровая зона не найдена: id=" + id));
        zone.setName(name.trim());
        zone.setDescription(description == null ? "" : description.trim());
        zoneDao.update(zone);
        return zone;
    }

    public void delete(Long id) {
        zoneDao.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Игровая зона не найдена: id=" + id));
        zoneDao.delete(id);
    }

    private void validateName(String name) {
        if (name == null || name.isBlank() || name.trim().length() < 2) {
            throw new ValidationException("Название зоны должно содержать минимум 2 символа");
        }
    }
}
