package com.cyberclub.dao;

import com.cyberclub.config.DatabaseConnectionFactory;
import com.cyberclub.exception.DataAccessException;
import com.cyberclub.model.GamingZone;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class GamingZoneDao {
    private final DatabaseConnectionFactory connectionFactory;

    public GamingZoneDao(DatabaseConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public List<GamingZone> findAll() {
        String sql = "SELECT id, name, description FROM gaming_zones ORDER BY name ASC";
        List<GamingZone> list = new ArrayList<>();
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка получения списка игровых зон", e);
        }
    }

    public Optional<GamingZone> findById(Long id) {
        String sql = "SELECT id, name, description FROM gaming_zones WHERE id = ?";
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
            throw new DataAccessException("Ошибка поиска игровой зоны", e);
        }
    }

    public long count() {
        String sql = "SELECT COUNT(*) FROM gaming_zones";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка подсчета зон", e);
        }
    }

    public GamingZone save(GamingZone zone) {
        String sql = "INSERT INTO gaming_zones (name, description) VALUES (?, ?)";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, zone.getName());
            ps.setString(2, zone.getDescription());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    zone.setId(keys.getLong(1));
                }
            }
            return zone;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка добавления зоны (возможно, название уже занято)", e);
        }
    }

    public void update(GamingZone zone) {
        String sql = "UPDATE gaming_zones SET name = ?, description = ? WHERE id = ?";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, zone.getName());
            ps.setString(2, zone.getDescription());
            ps.setLong(3, zone.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка обновления игровой зоны", e);
        }
    }

    public void delete(Long id) {
        String sql = "DELETE FROM gaming_zones WHERE id = ?";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Нельзя удалить зону, к которой привязаны игровые места", e);
        }
    }

    private GamingZone mapRow(ResultSet rs) throws SQLException {
        return new GamingZone(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("description")
        );
    }
}
