package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Code et nom d'une structure (région, site, lieu de stockage, partenaire). */
@Embeddable
public record DescriptionJpa(@Column(nullable = false, updatable = false) String code, @Column(nullable = false) String nom) {
}
