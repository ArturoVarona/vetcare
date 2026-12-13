package com.vetcare.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.vetcare.domain.VeterinaryService;
import com.vetcare.exception.BusinessRule;
import com.vetcare.exception.EntityNotFound;
import com.vetcare.repository.ServiceRepository;

public class ServiceCatalog {

    private static final BigDecimal MAX_PRICE =
            new BigDecimal("99999999.99");

    private final ServiceRepository repository;

    public ServiceCatalog(ServiceRepository repository) {
        this.repository = repository;
    }

    public VeterinaryService register(String name,
                                      String description,
                                      BigDecimal price) {

        validate(name, price);

        String cleanName = name.trim();

        if (repository.findByName(cleanName).isPresent()) {
            throw new BusinessRule("Ya existe un servicio con ese nombre");
        }

        VeterinaryService service = new VeterinaryService(
                cleanName,
                cleanDescription(description),
                normalizePrice(price));

        return repository.save(service);
    }

    public VeterinaryService findById(long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFound("Servicio no encontrado"));
    }

    public List<VeterinaryService> findAll() {
        return repository.findAll();
    }

    public List<VeterinaryService> findActive() {
        return repository.findActive();
    }

    public void update(long id, String name, String description,
                       BigDecimal price, boolean active) {

        validate(name, price);

        VeterinaryService service = findById(id);

        repository.findByName(name.trim()).ifPresent(existing -> {
            if (!existing.getId().equals(service.getId())) {
                throw new BusinessRule("Ya existe un servicio con ese nombre");
            }
        });

        service.setName(name.trim());
        service.setDescription(cleanDescription(description));
        service.setPrice(normalizePrice(price));
        service.setActive(active);

        repository.update(service);
    }

    public void deactivate(long id) {
        VeterinaryService service = findById(id);
        service.setActive(false);
        repository.update(service);
    }

    public void activate(long id) {
        VeterinaryService service = findById(id);
        service.setActive(true);
        repository.update(service);
    }

    private void validate(String name, BigDecimal price) {

        if (name == null || name.isBlank()) {
            throw new BusinessRule("El nombre del servicio es obligatorio");
        }

        if (name.trim().length() > 100) {
            throw new BusinessRule("El nombre no puede superar los 100 caracteres");
        }

        if (price == null) {
            throw new BusinessRule("El precio es obligatorio");
        }

        if (price.signum() < 0) {
            throw new BusinessRule("El precio no puede ser negativo");
        }

        if (price.compareTo(MAX_PRICE) > 0) {
            throw new BusinessRule("El precio supera el limite permitido");
        }
    }

    private BigDecimal normalizePrice(BigDecimal price) {
        return price.setScale(2, RoundingMode.HALF_UP);
    }

    private String cleanDescription(String description) {
        return description == null || description.isBlank()
                ? null
                : description.trim();
    }
}
