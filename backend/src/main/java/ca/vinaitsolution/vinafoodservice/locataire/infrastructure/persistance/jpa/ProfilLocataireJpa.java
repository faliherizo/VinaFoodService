package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Colonnes du profil d'un tenant ; langues actives en liste séparée par des virgules, « fr-CA,en-CA ». */
@Embeddable
public record ProfilLocataireJpa(@Column(nullable = false, updatable = false) String code,
                                 @Column(nullable = false, updatable = false) String nom,
                                 @Column(name = "langues_actives", nullable = false, updatable = false) String languesActives,
                                 @Column(name = "fuseau_horaire", nullable = false, updatable = false) String fuseauHoraire) {
}
