package com.cyberclub.dao;

import com.cyberclub.config.DatabaseConnectionFactory;
import com.cyberclub.exception.DataAccessException;
import com.cyberclub.model.Workstation;
import com.cyberclub.model.WorkstationStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class WorkstationDao {
    private final DatabaseConnectionFactory connectionFactory;

    public WorkstationDao(DatabaseConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public List<Workstation> findByFilter(Long zoneId, WorkstationStatus status, String search) {
        StringBuilder sql = new StringBuilder(
                "SELECT w.id, w.zone_id, z.name AS zone_name, w.seat_number, w.specs, w.status " +
                "FROM workstations w JOIN gaming_zones z ON w.zone_id = z.id WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();
        if (zoneId != null) {
            sql.append(" AND w.zone_id = ?");
            params.add(zoneId);
        }
        if (status != null) {
            sql.append(" AND w.status = ?");
            params.add(status.name());
        }
        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(w.seat_number) LIKE ? OR LOWER(w.specs) LIKE ?)");
            String pattern = "%" + search.trim().toLowerCase() + "%";
            params.add(pattern);
            params.add(pattern);
        }
        sql.append(" ORDER BY w.seat_number ASC");

        List<Workstation> list = new ArrayList<>();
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
            throw new DataAccessException("Ошибка получения списка игровых мест", e);
        }
    }

    public Optional<Workstation> findById(Long id) {
        String sql = "SELECT w.id, w.zone_id, z.name AS zone_name, w.seat_number, w.specs, w.status " +
                "FROM workstations w JOIN gaming_zones z ON w.zone_id = z.id WHERE w.id = ?";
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
            throw new DataAccessException("Ошибка поиска игрового места", e);
        }
    }

    public Workstation save(Workstation ws) {
        String sql = "INSERT INTO workstations (zone_id, seat_number, specs, status) VALUES (?, ?, ?, ?)";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, ws.getZoneId());
            ps.setString(2, ws.getSeatNumber());
            ps.setString(3, ws.getSpecs());
            ps.setString(4, ws.getStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    ws.setId(keys.getLong(1));
                }
            }
            return ws;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка добавления места (возможно, номер уже занят)", e);
        }
    }

    public void update(Workstation ws) {
        String sql = "UPDATE workstations SET zone_id = ?, seat_number = ?, specs = ?, status = ? WHERE id = ?";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, ws.getZoneId());
            ps.setString(2, ws.getSeatNumber());
            ps.setString(3, ws.getSpecs());
            ps.setString(4, ws.getStatus().name());
            ps.setLong(5, ws.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка обновления игрового места", e);
        }
    }

    public void delete(Long id) {
        String sql = "DELETE FROM workstations WHERE id = ?";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Нельзя удалить место, к которому привязаны сессии", e);
        }
    }

    private Workstation mapRow(ResultSet rs) throws SQLException {
        Workstation ws = new Workstation();
        ws.setId(rs.getLong("id"));
        ws.setZoneId(rs.getLong("zone_id"));
        ws.setZoneName(rs.getString("zone_name"));
        ws.setSeatNumber(rs.getString("seat_number"));
        ws.setSpecs(rs.getString("specs"));
        ws.setStatus(WorkstationStatus.valueOf(rs.getString("status")));
        return ws;
    }
}
