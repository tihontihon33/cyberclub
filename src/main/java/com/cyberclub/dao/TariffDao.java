package com.cyberclub.dao;

import com.cyberclub.config.DatabaseConnectionFactory;
import com.cyberclub.exception.DataAccessException;
import com.cyberclub.model.Tariff;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TariffDao {
    private final DatabaseConnectionFactory connectionFactory;

    public TariffDao(DatabaseConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public List<Tariff> findAll() {
        String sql = "SELECT id, name, hourly_rate, description FROM tariffs ORDER BY hourly_rate ASC";
        List<Tariff> list = new ArrayList<>();
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка получения списка тарифов", e);
        }
    }

    public Optional<Tariff> findById(Long id) {
        String sql = "SELECT id, name, hourly_rate, description FROM tariffs WHERE id = ?";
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
            throw new DataAccessException("Ошибка поиска тарифа", e);
        }
    }

    public Tariff save(Tariff tariff) {
        String sql = "INSERT INTO tariffs (name, hourly_rate, description) VALUES (?, ?, ?)";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, tariff.getName());
            ps.setBigDecimal(2, tariff.getHourlyRate());
            ps.setString(3, tariff.getDescription());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    tariff.setId(keys.getLong(1));
                }
            }
            return tariff;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка добавления тарифа (возможно, название уже существует)", e);
        }
    }

    public void update(Tariff tariff) {
        String sql = "UPDATE tariffs SET name = ?, hourly_rate = ?, description = ? WHERE id = ?";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tariff.getName());
            ps.setBigDecimal(2, tariff.getHourlyRate());
            ps.setString(3, tariff.getDescription());
            ps.setLong(4, tariff.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка обновления тарифа", e);
        }
    }

    public void delete(Long id) {
        String sql = "DELETE FROM tariffs WHERE id = ?";
        try (Connection conn = connectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Нельзя удалить тариф, который используется в сессиях", e);
        }
    }

    private Tariff mapRow(ResultSet rs) throws SQLException {
        return new Tariff(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getBigDecimal("hourly_rate"),
                rs.getString("description")
        );
    }
}
