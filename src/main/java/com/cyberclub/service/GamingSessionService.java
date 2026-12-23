package com.cyberclub.service;

import com.cyberclub.dao.GamingSessionDao;
import com.cyberclub.dao.TariffDao;
import com.cyberclub.dao.WorkstationDao;
import com.cyberclub.exception.EntityNotFoundException;
import com.cyberclub.exception.ValidationException;
import com.cyberclub.model.GamingSession;
import com.cyberclub.model.PaymentStatus;
import com.cyberclub.model.Tariff;
import com.cyberclub.model.Workstation;
import com.cyberclub.model.WorkstationStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

public class GamingSessionService {
    private static final BigDecimal MINUTES_IN_HOUR = new BigDecimal("60");

    private final GamingSessionDao sessionDao;
    private final WorkstationDao workstationDao;
    private final TariffDao tariffDao;

    public GamingSessionService(GamingSessionDao sessionDao, WorkstationDao workstationDao, TariffDao tariffDao) {
        this.sessionDao = sessionDao;
        this.workstationDao = workstationDao;
        this.tariffDao = tariffDao;
    }

    public List<GamingSession> getFiltered(String search, Long zoneId, Long tariffId,
                                           PaymentStatus paymentStatus, String sortBy) {
        List<GamingSession> sessions = sessionDao.findByFilter(search, zoneId, tariffId, paymentStatus, sortBy);
        LocalDateTime now = LocalDateTime.now();
        for (GamingSession s : sessions) {
            s.setRemainingMinutes(calculateRemainingMinutes(s.getEndTime(), now));
        }
        return sessions;
    }

    public GamingSession create(Long workstationId, Long tariffId, String clientName,
                                LocalDateTime startTime, LocalDateTime endTime, PaymentStatus paymentStatus) {
        if (workstationId == null) {
            throw new ValidationException("Выберите игровое место");
        }
        if (tariffId == null) {
            throw new ValidationException("Выберите тариф");
        }
        validateClientName(clientName);
        validateInterval(startTime, endTime);

        Workstation ws = workstationDao.findById(workstationId)
                .orElseThrow(() -> new EntityNotFoundException("Игровое место не найдено"));
        Tariff tariff = tariffDao.findById(tariffId)
                .orElseThrow(() -> new EntityNotFoundException("Тариф не найден"));

        long minutes = Duration.between(startTime, endTime).toMinutes();
        BigDecimal totalCost = calculateCost(tariff.getHourlyRate(), minutes);

        GamingSession session = new GamingSession();
        session.setWorkstationId(ws.getId());
        session.setTariffId(tariff.getId());
        session.setClientName(clientName.trim());
        session.setStartTime(startTime);
        session.setEndTime(endTime);
        session.setTotalCost(totalCost);
        session.setPaymentStatus(paymentStatus != null ? paymentStatus : PaymentStatus.UNPAID);

        GamingSession saved = sessionDao.save(session);
        if (endTime.isAfter(LocalDateTime.now()) && ws.getStatus() == WorkstationStatus.AVAILABLE) {
            ws.setStatus(WorkstationStatus.OCCUPIED);
            workstationDao.update(ws);
        }
        saved.setRemainingMinutes(calculateRemainingMinutes(endTime, LocalDateTime.now()));
        return saved;
    }

    public GamingSession update(Long id, String clientName, LocalDateTime endTime, PaymentStatus paymentStatus) {
        GamingSession session = sessionDao.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Сессия не найдена: id=" + id));

        validateClientName(clientName);
        validateInterval(session.getStartTime(), endTime);
        if (paymentStatus == null) {
            throw new ValidationException("Укажите статус оплаты");
        }

        long minutes = Duration.between(session.getStartTime(), endTime).toMinutes();
        session.setClientName(clientName.trim());
        session.setEndTime(endTime);
        session.setTotalCost(calculateCost(session.getHourlyRate(), minutes));
        session.setPaymentStatus(paymentStatus);

        sessionDao.update(session);
        session.setRemainingMinutes(calculateRemainingMinutes(endTime, LocalDateTime.now()));
        return session;
    }

    public void delete(Long id) {
        GamingSession session = sessionDao.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Сессия не найдена: id=" + id));
        sessionDao.delete(id);

        workstationDao.findById(session.getWorkstationId()).ifPresent(ws -> {
            if (ws.getStatus() == WorkstationStatus.OCCUPIED) {
                ws.setStatus(WorkstationStatus.AVAILABLE);
                workstationDao.update(ws);
            }
        });
    }

    private void validateClientName(String clientName) {
        if (clientName == null || clientName.isBlank() || clientName.trim().length() < 2) {
            throw new ValidationException("Имя клиента должно содержать минимум 2 символа");
        }
    }

    private void validateInterval(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) {
            throw new ValidationException("Укажите время начала и окончания сессии");
        }
        if (!end.isAfter(start)) {
            throw new ValidationException("Время окончания должно быть позже времени начала");
        }
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < 15 || minutes > 1440) {
            throw new ValidationException("Длительность сессии должна быть от 15 минут до 24 часов");
        }
    }

    private BigDecimal calculateCost(BigDecimal hourlyRate, long minutes) {
        return hourlyRate
                .multiply(BigDecimal.valueOf(minutes))
                .divide(MINUTES_IN_HOUR, 2, RoundingMode.HALF_UP);
    }

    private long calculateRemainingMinutes(LocalDateTime endTime, LocalDateTime now) {
        long minutes = Duration.between(now, endTime).toMinutes();
        return Math.max(0, minutes);
    }
}
