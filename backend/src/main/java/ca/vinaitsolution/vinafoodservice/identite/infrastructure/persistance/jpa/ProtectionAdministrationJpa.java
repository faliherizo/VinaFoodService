package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** Entité JPA de {@code identite.protection_administration} : une ligne par tenant (ADR 0009, ENF-10). */
@Entity
@Table(schema = "identite", name = "protection_administration")
public class ProtectionAdministrationJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(name = "second_facteur_exige", nullable = false)
    private boolean secondFacteurExige;

    @Column(name = "preuve", nullable = false)
    private String preuve;

    protected ProtectionAdministrationJpa() {
    }

    public ProtectionAdministrationJpa(UUID locataireId, boolean secondFacteurExige, String preuve) {
        this.locataireId = locataireId;
        this.secondFacteurExige = secondFacteurExige;
        this.preuve = preuve;
    }

    public boolean secondFacteurExige() {
        return secondFacteurExige;
    }

    public String preuve() {
        return preuve;
    }
}
