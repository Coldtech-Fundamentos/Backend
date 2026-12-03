package com.frigora.frigoraplatform.assets.application;

import com.frigora.frigoraplatform.assets.domain.model.Equipment;
import com.frigora.frigoraplatform.assets.domain.model.EquipmentStatus;
import com.frigora.frigoraplatform.assets.infrastructure.persistence.EquipmentRepository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Clock;
import java.util.List;
import java.util.Optional;

@Service
public class EquipmentService {
    private final EquipmentRepository equipment;

    private final JdbcClient jdbc;

    public EquipmentService(EquipmentRepository equipment, JdbcClient jdbc) {
        this.jdbc = jdbc;
        this.equipment = equipment;
    }

    @Transactional(readOnly = true)
    public List<Equipment> findAllForOwner(long ownerId) {
        return equipment.findAllByOwnerIdOrderByIdAsc(ownerId);
    }

    @Transactional(readOnly = true)
    public Optional<Equipment> findByIdForOwner(long id, long ownerId) {
        return equipment.findByIdAndOwnerId(id, ownerId);
    }

    @Transactional
    public Equipment create(
            String model,
            String type,
            String serial,
            EquipmentStatus status,
            LocalDateTime installed,
            LocalDateTime lastSeen,
            Float setPoint,
            String name,
            String manufacturer,
            Boolean online,
            long ownerId,
            Double currentTemperature) {
        var item = equipment.save(
                new Equipment(
                        model,
                        type,
                        serial,
                        status,
                        installed,
                        lastSeen,
                        setPoint,
                        name,
                        manufacturer,
                        online,
                        ownerId));
        if (currentTemperature != null) {
            insertReading(item.getId(), currentTemperature);
        }
        return item;
    }

    public record Reading(long equipmentId, LocalDateTime timestamp, double temperature) {}

    @Transactional(readOnly = true)
    public List<Reading> readings(long ownerId, Long equipmentId) {
        String sql = """
                SELECT r.equipment_id, r.recorded_at, r.temperature FROM equipment_readings r
                JOIN equipment e ON e.id = r.equipment_id WHERE e.owner_id = :owner
                """;
        if (equipmentId != null) sql += " AND e.id = :id";
        var query = jdbc.sql(sql + " ORDER BY r.recorded_at, r.id").param("owner", ownerId);
        if (equipmentId != null) query = query.param("id", equipmentId);
        return query.query((row, index) -> new Reading(row.getLong(1),
                row.getTimestamp(2).toLocalDateTime(), row.getDouble(3))).list();
    }

    @Transactional
    public Optional<Reading> recordReading(long id, long ownerId, double temperature) {
        return equipment.findByIdAndOwnerId(id, ownerId).map(item -> insertReading(id, temperature));
    }

    private Reading insertReading(long id, double temperature) {
        var time = LocalDateTime.now(Clock.systemUTC());
        jdbc.sql("INSERT INTO equipment_readings (equipment_id, recorded_at, temperature) VALUES (?, ?, ?)")
                .params(id, time, temperature).update();
        return new Reading(id, time, temperature);
    }

    @Transactional
    public boolean deleteForOwner(long id, long ownerId) {
        return equipment
                .findByIdAndOwnerId(id, ownerId)
                .map(
                        item -> {
                            equipment.delete(item);
                            return true;
                        })
                .orElse(false);
    }
}
