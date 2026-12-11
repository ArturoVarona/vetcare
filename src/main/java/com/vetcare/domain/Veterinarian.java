package com.vetcare.domain;

public record Veterinarian(long id, String fullName) {

    @Override
    public String toString() {
        return fullName;
    }
}