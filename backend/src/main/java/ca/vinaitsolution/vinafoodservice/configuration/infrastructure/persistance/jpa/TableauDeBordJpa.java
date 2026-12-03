package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/** Tableau de bord du tenant : indicateurs retenus, tableau JSON de leurs noms dans l'ordre. */
@Entity
@Table(schema = "configuration", name = "tableau_de_bord")
public class TableauDeBordJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String indicateurs;

    protected TableauDeBordJpa() {
    }

    public TableauDeBordJpa(UUID locataireId, String indicateurs) {
        this.locataireId = locataireId;
        this.indicateurs = indicateurs;
    }

    public String indicateurs() {
        return indicateurs;
    }
}
