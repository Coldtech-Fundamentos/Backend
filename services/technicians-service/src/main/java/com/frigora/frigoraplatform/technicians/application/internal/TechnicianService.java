package com.frigora.frigoraplatform.technicians.application.internal;

import com.frigora.frigoraplatform.technicians.domain.model.aggregates.Technician;
import com.frigora.frigoraplatform.technicians.domain.model.commands.CreateTechnicianCommand;
import com.frigora.frigoraplatform.technicians.infrastructure.persistence.jpa.repositories.JpaTechnicianRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TechnicianService {
    private final JpaTechnicianRepository technicians;

    public Technician create(CreateTechnicianCommand command) {
        return technicians.save(new Technician(command));
    }

    public Optional<Technician> find(int id, int providerId) {
        return technicians.findByIdAndProviderId(id, providerId);
    }

    public List<Technician> list(int providerId) {
        return technicians.findAllByProviderId(providerId);
    }

    @Transactional
    public Optional<Technician> update(
            int id, int providerId, String name, String specialty, String phone) {
        return technicians
                .findForUpdateByIdAndProviderId(id, providerId)
                .map(
                        technician -> {
                            technician.update(name, specialty, phone);
                            return technician;
                        });
    }

    @Transactional
    public void delete(int id, int providerId) {
        technicians.findForUpdateByIdAndProviderId(id, providerId).ifPresent(technicians::delete);
    }
}
