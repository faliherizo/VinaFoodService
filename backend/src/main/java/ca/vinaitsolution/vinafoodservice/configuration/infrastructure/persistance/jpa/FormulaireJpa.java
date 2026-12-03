package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/** Formulaire d'événement : code, libellés et versions en JSON. */
@Entity
@Table(schema = "configuration", name = "formulaire")
public class FormulaireJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(nullable = false, updatable = false)
    private String code;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private String libelles;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String versions;

    protected FormulaireJpa() {
    }

    public FormulaireJpa(UUID id, UUID locataireId, String code, String libelles) {
        this.id = id;
        this.locataireId = locataireId;
        this.code = code;
        this.libelles = libelles;
    }

    public UUID id() {
        return id;
    }

    public String code() {
        return code;
    }

    public String libelles() {
        return libelles;
    }

    public String versions() {
        return versions;
    }

    public void reviser(String nouvelles) {
        versions = nouvelles;
    }
}
