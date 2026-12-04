package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code identite.jeton_scim} : une ligne par tenant, seule l'empreinte du secret (ADR 0009, ADR 0111). */
@Entity
@Table(schema = "identite", name = "jeton_scim")
public class JetonScimJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(name = "empreinte", nullable = false)
    private String empreinte;

    @Column(name = "emis_le", nullable = false)
    private Instant emisLe;

    protected JetonScimJpa() {
    }

    public JetonScimJpa(UUID locataireId, String empreinte, Instant emisLe) {
        this.locataireId = locataireId;
        this.empreinte = empreinte;
        this.emisLe = emisLe;
    }

    public String empreinte() {
        return empreinte;
    }

    public Instant emisLe() {
        return emisLe;
    }
}
