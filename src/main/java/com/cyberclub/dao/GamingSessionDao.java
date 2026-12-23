package com.cyberclub.dao;

import com.cyberclub.config.DatabaseConnectionFactory;
import com.cyberclub.exception.DataAccessException;
import com.cyberclub.model.GamingSession;
import com.cyberclub.model.PaymentStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class GamingSessionDao {
    private final DatabaseConnectionFactory connectionFactory;

    public GamingSessionDao(DatabaseConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public List<GamingSession> findByFilter(String search, Long zoneId, Long tariffId,
                                            PaymentStatus paymentStatus, String sortBy) {
        StringBuilder sql = new StringBuilder(
                "SELECT s.id, s.workstation_id, w.seat_number, z.name AS zone_name, " +
                "s.tariff_id, t.name AS tariff_name, t.hourly_rate, s.client_name, " +
                "s.start_time, s.end_time, s.total_cost, s.payment_status " +
                "FROM gaming_sessions s " +
                "JOIN workstations w ON s.workstation_id = w.id " +
                "JOIN gaming_zones z ON w.zone_id = z.id " +
                "JOIN tariffs t ON s.tariff_id = t.id WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(s.client_name) LIKE ? OR LOWER(w.seat_number) LIKE ? OR LOWER(t.name) LIKE ?)");
            String pattern = "%" + search.trim().toLowerCase() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (zoneId != null) {
            sql.append(" AND w.zone_id = ?");
            params.add(zoneId);
        }
        if (tariffId != null) {
            sql.append(" AND s.tariff_id = ?");
            params.add(tariffId);
        }
        if (paymentStatus != null) {
            sql.append(" AND s.payment_status = ?");
            params.add(paymentStatus.name());
        }

        String orderBy = switch (sortBy == null ? "" : sortBy) {
            case "end_asc" -> " ORDER BY s.end_time ASC";
            case "cost_desc" -> " ORDER BY s.total_cost DESC";
            case "seat_asc" -> " ORDER BY w.seat_number ASC";
            default -> " ORDER BY s.start_time DESC";
        };
        sql.append(orderBy);

        List<GamingSession> list = new ArrayList<>();
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка получения списка сессий", e);
        }
    }

    public Optional<GamingSession> findById(Long id) {
        String sql = "SELECT s.id, s.workstation_id, w.seat_number, z.name AS zone_name, " +
                "s.tariff_id, t.name AS tariff_name, t.hourly_rate, s.client_name, " +
                "s.start_time, s.end_time, s.total_cost, s.payment_status " +
                "FROM gaming_sessions s " +
                "JOIN workstations w ON s.workstation_id = w.id " +
                "JOIN gaming_zones z ON w.zone_id = z.id " +
                "JOIN tariffs t ON s.tariff_id = t.id WHERE s.id = ?";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка поиска сессии", e);
        }
    }

    public GamingSession save(GamingSession session) {
        String sql = "INSERT INTO gaming_sessions (workstation_id, tariff_id, client_name, " +
                "start_time, end_time, total_cost, payment_status) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, session.getWorkstationId());
            ps.setLong(2, session.getTariffId());
            ps.setString(3, session.getClientName());
            ps.setTimestamp(4, Timestamp.valueOf(session.getStartTime()));
            ps.setTimestamp(5, Timestamp.valueOf(session.getEndTime()));
            ps.setBigDecimal(6, session.getTotalCost());
            ps.setString(7, session.getPaymentStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    session.setId(keys.getLong(1));
                }
            }
            return session;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка сохранения сессии", e);
        }
    }

    public void update(GamingSession session) {
        String sql = "UPDATE gaming_sessions SET client_name = ?, end_time = ?, total_cost = ?, payment_status = ? WHERE id = ?";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, session.getClientName());
            ps.setTimestamp(2, Timestamp.valueOf(session.getEndTime()));
            ps.setBigDecimal(3, session.getTotalCost());
            ps.setString(4, session.getPaymentStatus().name());
            ps.setLong(5, session.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка обновления сессии", e);
        }
    }

    public void delete(Long id) {
        String sql = "DELETE FROM gaming_sessions WHERE id = ?";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка удаления сессии", e);
        }
    }

    private GamingSession mapRow(ResultSet rs) throws SQLException {
        GamingSession s = new GamingSession();
        s.setId(rs.getLong("id"));
        s.setWorkstationId(rs.getLong("workstation_id"));
        s.setSeatNumber(rs.getString("seat_number"));
        s.setZoneName(rs.getString("zone_name"));
        s.setTariffId(rs.getLong("tariff_id"));
        s.setTariffName(rs.getString("tariff_name"));
        s.setHourlyRate(rs.getBigDecimal("hourly_rate"));
        s.setClientName(rs.getString("client_name"));
        s.setStartTime(rs.getTimestamp("start_time").toLocalDateTime());
        s.setEndTime(rs.getTimestamp("end_time").toLocalDateTime());
        s.setTotalCost(rs.getBigDecimal("total_cost"));
        s.setPaymentStatus(PaymentStatus.valueOf(rs.getString("payment_status")));
        return s;
    }
}
