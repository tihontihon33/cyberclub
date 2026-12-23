package com.cyberclub.config;

import com.cyberclub.dao.GamingSessionDao;
import com.cyberclub.dao.GamingZoneDao;
import com.cyberclub.dao.TariffDao;
import com.cyberclub.dao.UserDao;
import com.cyberclub.dao.WorkstationDao;
import com.cyberclub.model.GamingSession;
import com.cyberclub.model.GamingZone;
import com.cyberclub.model.PaymentStatus;
import com.cyberclub.model.Role;
import com.cyberclub.model.Tariff;
import com.cyberclub.model.User;
import com.cyberclub.model.Workstation;
import com.cyberclub.model.WorkstationStatus;
import com.cyberclub.security.PasswordHasher;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.logging.Logger;

public class DatabaseInitializer {
    private static final Logger LOGGER = Logger.getLogger(DatabaseInitializer.class.getName());

    private final DatabaseConnectionFactory connectionFactory;
    private final UserDao userDao;
    private final GamingZoneDao zoneDao;
    private final TariffDao tariffDao;
    private final WorkstationDao workstationDao;
    private final GamingSessionDao sessionDao;
    private final PasswordHasher passwordHasher;

    public DatabaseInitializer(DatabaseConnectionFactory connectionFactory,
                               UserDao userDao,
                               GamingZoneDao zoneDao,
                               TariffDao tariffDao,
                               WorkstationDao workstationDao,
                               GamingSessionDao sessionDao,
                               PasswordHasher passwordHasher) {
        this.connectionFactory = connectionFactory;
        this.userDao = userDao;
        this.zoneDao = zoneDao;
        this.tariffDao = tariffDao;
        this.workstationDao = workstationDao;
        this.sessionDao = sessionDao;
        this.passwordHasher = passwordHasher;
    }

    public void initialize() {
        runSchema();
        if (userDao.count() == 0) {
            seedUsers();
            LOGGER.info("Созданы тестовые учетные записи (admin, operator).");
        }
        if (zoneDao.count() == 0) {
            seedTestData();
            LOGGER.info("База данных заполнена тестовыми данными.");
        }
    }

    private void runSchema() {
        try (InputStream in = getClass().getResourceAsStream("/db/schema.sql")) {
            if (in == null) {
                throw new IllegalStateException("Файл /db/schema.sql не найден");
            }
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            try (Connection conn = connectionFactory.getConnection();
                 Statement stmt = conn.createStatement()) {
                for (String part : sql.split(";")) {
                    String trimmed = part.trim();
                    if (!trimmed.isEmpty()) {
                        stmt.execute(trimmed);
                    }
                }
            }
        } catch (IOException | SQLException e) {
            throw new IllegalStateException("Ошибка создания таблиц БД", e);
        }
    }

    private void seedUsers() {
        String adminSalt = passwordHasher.generateSalt();
        userDao.save(new User(null, "admin",
                passwordHasher.hashPassword("admin123", adminSalt), adminSalt, Role.ADMIN, LocalDateTime.now()));

        String operSalt = passwordHasher.generateSalt();
        userDao.save(new User(null, "operator",
                passwordHasher.hashPassword("oper123", operSalt), operSalt, Role.OPERATOR, LocalDateTime.now()));
    }

    private void seedTestData() {
        GamingZone standard = zoneDao.save(new GamingZone(null, "Standard", "Основной зал: RTX 4060, 240Hz"));
        GamingZone vip = zoneDao.save(new GamingZone(null, "VIP", "Премиум зал: RTX 4080, 360Hz OLED"));
        GamingZone bootcamp = zoneDao.save(new GamingZone(null, "Bootcamp", "Командная комната на 5 ПК"));

        Tariff dayStandard = tariffDao.save(new Tariff(null, "Стандарт Дневной", new BigDecimal("6.00"), "Базовый тариф для общего зала"));
        Tariff vipTariff = tariffDao.save(new Tariff(null, "VIP Пакет", new BigDecimal("10.50"), "Тариф для VIP-зоны"));
        Tariff nightTariff = tariffDao.save(new Tariff(null, "Ночной", new BigDecimal("4.50"), "Сниженная ставка ночью"));

        Workstation pc1 = addWs(standard.getId(), "PC-01", "RTX 4060 / i5-13400F / 240Hz", WorkstationStatus.OCCUPIED);
        addWs(standard.getId(), "PC-02", "RTX 4060 / i5-13400F / 240Hz", WorkstationStatus.AVAILABLE);
        addWs(standard.getId(), "PC-03", "RTX 4060 / i5-13400F / 240Hz", WorkstationStatus.MAINTENANCE);
        Workstation vip1 = addWs(vip.getId(), "VIP-01", "RTX 4080 / i7-14700K / 360Hz", WorkstationStatus.OCCUPIED);
        addWs(vip.getId(), "VIP-02", "RTX 4080 / i7-14700K / 360Hz", WorkstationStatus.AVAILABLE);
        addWs(bootcamp.getId(), "BC-01", "RTX 4070 Ti / Ryzen 7 7800X3D", WorkstationStatus.AVAILABLE);

        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);

        GamingSession s1 = new GamingSession();
        s1.setWorkstationId(pc1.getId());
        s1.setTariffId(dayStandard.getId());
        s1.setClientName("Алексей Смирнов");
        s1.setStartTime(now.minusMinutes(30));
        s1.setEndTime(now.plusMinutes(90));
        s1.setTotalCost(new BigDecimal("12.00"));
        s1.setPaymentStatus(PaymentStatus.PAID);
        sessionDao.save(s1);

        GamingSession s2 = new GamingSession();
        s2.setWorkstationId(vip1.getId());
        s2.setTariffId(vipTariff.getId());
        s2.setClientName("Дмитрий Волков");
        s2.setStartTime(now.minusMinutes(15));
        s2.setEndTime(now.plusMinutes(105));
        s2.setTotalCost(new BigDecimal("21.00"));
        s2.setPaymentStatus(PaymentStatus.UNPAID);
        sessionDao.save(s2);

        GamingSession s3 = new GamingSession();
        s3.setWorkstationId(pc1.getId());
        s3.setTariffId(nightTariff.getId());
        s3.setClientName("Игорь Петров");
        s3.setStartTime(now.minusHours(5));
        s3.setEndTime(now.minusHours(3));
        s3.setTotalCost(new BigDecimal("9.00"));
        s3.setPaymentStatus(PaymentStatus.PAID);
        sessionDao.save(s3);
    }

    private Workstation addWs(Long zoneId, String seatNumber, String specs, WorkstationStatus status) {
        Workstation ws = new Workstation();
        ws.setZoneId(zoneId);
        ws.setSeatNumber(seatNumber);
        ws.setSpecs(specs);
        ws.setStatus(status);
        return workstationDao.save(ws);
    }
}
