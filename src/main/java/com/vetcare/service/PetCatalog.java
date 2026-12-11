package com.vetcare.service;

import com.vetcare.domain.Owner;
import com.vetcare.domain.Pet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Une dueños y mascotas para las pantallas que necesitan verlos juntos
 * (citas, reportes). Solo usa los servicios existentes; no toca la base directamente.
 */
public class PetCatalog {

    private final OwnerService ownerService;
    private final PetService petService;

    public PetCatalog(OwnerService ownerService, PetService petService) {
        this.ownerService = ownerService;
        this.petService = petService;
    }

    /** Foto de todos los dueños y mascotas en este momento. */
    public Snapshot load() {
        List<Owner> owners = ownerService.findAll();
        List<Pet> pets = new ArrayList<>();
        for (Owner owner : owners) {
            pets.addAll(petService.findByOwner(owner.getId()));
        }
        pets.sort(Comparator.comparing(Pet::getName, String.CASE_INSENSITIVE_ORDER));
        return new Snapshot(owners, pets);
    }

    /** Resultado inmutable de {@link #load()} con búsquedas rápidas por id. */
    public static final class Snapshot {

        private static final String UNKNOWN = "—";

        private final List<Owner> owners;
        private final List<Pet> pets;
        private final Map<Long, Owner> ownersById = new HashMap<>();
        private final Map<Long, Pet> petsById = new HashMap<>();

        Snapshot(List<Owner> owners, List<Pet> pets) {
            this.owners = List.copyOf(owners);
            this.pets = List.copyOf(pets);
            this.owners.forEach(owner -> ownersById.put(owner.getId(), owner));
            this.pets.forEach(pet -> petsById.put(pet.getId(), pet));
        }

        public static Snapshot empty() {
            return new Snapshot(List.of(), List.of());
        }

        public List<Owner> owners() {
            return owners;
        }

        public List<Pet> pets() {
            return pets;
        }

        public Owner ownerById(long ownerId) {
            return ownersById.get(ownerId);
        }

        public String ownerName(long ownerId) {
            Owner owner = ownersById.get(ownerId);
            return owner == null ? UNKNOWN : owner.getFullName();
        }

        /** "Firulais (Juan Pérez)": la mascota con el nombre de su dueño. */
        public String petLabel(long petId) {
            Pet pet = petsById.get(petId);
            return pet == null ? UNKNOWN : pet.getName() + " (" + ownerName(pet.getOwnerId()) + ")";
        }
    }
}
