package com.vetcare.repository;

import java.util.List;
import java.util.Optional;
import com.vetcare.domain.VeterinaryService;

public interface ServiceRepository {

    VeterinaryService save(VeterinaryService service);

    Optional<VeterinaryService> findById(long id);

    Optional<VeterinaryService> findByName(String name);

    List<VeterinaryService> findAll();

    List<VeterinaryService> findActive();

    void update(VeterinaryService service);
}
