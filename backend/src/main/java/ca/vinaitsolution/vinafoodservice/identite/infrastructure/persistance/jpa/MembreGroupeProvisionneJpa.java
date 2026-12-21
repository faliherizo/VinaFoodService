package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Entité JPA de {@code identite.membre_groupe_provisionne} (ADR 0111) : un compte membre. Jamais chargée ; seuls ses identifiants sont lus. */
@Entity
@Table(schema = "identite", name = "membre_groupe_provisionne")
@IdClass(MembreGroupeProvisionneJpa.Cle.class)
public class MembreGroupeProvisionneJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "groupe_id")
    private UUID groupeId;

    @Id
    @Column(name = "utilisateur_id")
    private UUID utilisateurId;

    protected MembreGroupeProvisionneJpa() {
    }

    /** Clé de {@code identite.membre_groupe_provisionne}. */
    public record Cle(UUID locataireId, UUID groupeId, UUID utilisateurId) implements Serializable {
    }
}
