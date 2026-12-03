package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.util.UUID;

/** Complément d'aide d'un écran (MT-11) : clé (tenant, écran), blocs par langue en JSON typé par le mappeur. */
@Entity
@Table(schema = "configuration", name = "complement_aide")
@IdClass(ComplementAideJpa.Cle.class)
public class ComplementAideJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "cle_ecran")
    private String cleEcran;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String blocs;

    /** Clé composée. */
    public record Cle(UUID locataireId, String cleEcran) implements Serializable {
    }

    protected ComplementAideJpa() {
    }

    public ComplementAideJpa(Cle cle, String blocs) {
        this.locataireId = cle.locataireId();
        this.cleEcran = cle.cleEcran();
        this.blocs = blocs;
    }

    public void remplacer(String nouveaux) {
        this.blocs = nouveaux;
    }

    public String cleEcran() {
        return cleEcran;
    }

    public String blocs() {
        return blocs;
    }
}
