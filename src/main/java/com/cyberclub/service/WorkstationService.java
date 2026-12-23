package com.cyberclub.service;

import com.cyberclub.dao.GamingZoneDao;
import com.cyberclub.dao.WorkstationDao;
import com.cyberclub.exception.EntityNotFoundException;
import com.cyberclub.exception.ValidationException;
import com.cyberclub.model.Workstation;
import com.cyberclub.model.WorkstationStatus;

import java.util.List;
import java.util.regex.Pattern;

public class WorkstationService {
    private static final Pattern SEAT_PATTERN = Pattern.compile("^[A-Za-z0-9-]{2,20}$");

    private final WorkstationDao workstationDao;
    private final GamingZoneDao zoneDao;

    public WorkstationService(WorkstationDao workstationDao, GamingZoneDao zoneDao) {
        this.workstationDao = workstationDao;
        this.zoneDao = zoneDao;
    }

    public List<Workstation> getFiltered(Long zoneId, WorkstationStatus status, String search) {
        return workstationDao.findByFilter(zoneId, status, search);
    }

    public Workstation create(Long zoneId, String seatNumber, String specs) {
        validate(zoneId, seatNumber, specs);
        Workstation ws = new Workstation();
        ws.setZoneId(zoneId);
        ws.setSeatNumber(seatNumber.trim().toUpperCase());
        ws.setSpecs(specs.trim());
        ws.setStatus(WorkstationStatus.AVAILABLE);
        return workstationDao.save(ws);
    }

    public Workstation update(Long id, Long zoneId, String seatNumber, String specs, WorkstationStatus status) {
        validate(zoneId, seatNumber, specs);
        if (status == null) {
            throw new ValidationException("Укажите статус игрового места");
        }
        Workstation ws = workstationDao.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Игровое место не найдено: id=" + id));
        ws.setZoneId(zoneId);
        ws.setSeatNumber(seatNumber.trim().toUpperCase());
        ws.setSpecs(specs.trim());
        ws.setStatus(status);
        workstationDao.update(ws);
        return ws;
    }

    public void delete(Long id) {
        workstationDao.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Игровое место не найдено: id=" + id));
        workstationDao.delete(id);
    }

    private void validate(Long zoneId, String seatNumber, String specs) {
        if (zoneId == null || zoneDao.findById(zoneId).isEmpty()) {
            throw new EntityNotFoundException("Указанная игровая зона не найдена");
        }
        if (seatNumber == null || !SEAT_PATTERN.matcher(seatNumber.trim()).matches()) {
            throw new ValidationException("Номер места: 2–20 символов (латинские буквы, цифры, дефис, например PC-04)");
        }
        if (specs == null || specs.isBlank()) {
            throw new ValidationException("Укажите характеристики ПК");
        }
    }
}
