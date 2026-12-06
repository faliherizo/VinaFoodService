package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Entité JPA de {@code integration.correspondance_comptable} (VF-27) : seul l'objet interne se remplace. */
@Entity
@Table(schema = "integration", name = "correspondance_comptable")
@IdClass(CorrespondanceComptableJpa.Cle.class)
public class CorrespondanceComptableJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private String type;

    @Id
    private String code;

    @Column(name = "interne_id", nullable = false)
    private UUID interneId;

    /** Clé composée : tenant, nature et code. */
    public record Cle(UUID locataireId, String type, String code) implements Serializable {
    }

    protected CorrespondanceComptableJpa() {
    }

    public CorrespondanceComptableJpa(Cle cle, UUID interneId) {
        this.locataireId = cle.locataireId();
        this.type = cle.type();
        this.code = cle.code();
        this.interneId = interneId;
    }

    public void designer(UUID interne) {
        this.interneId = interne;
    }

    public String type() {
        return type;
    }

    public String code() {
        return code;
    }

    public UUID interneId() {
        return interneId;
    }
}
