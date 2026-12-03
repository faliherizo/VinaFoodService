package ca.vinaitsolution.vinafoodservice.notification.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/** Destinataires du tenant : objet JSON type → adresses. */
@Entity
@Table(schema = "notification", name = "destinataires")
public class DestinatairesJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "par_type", nullable = false)
    private String parType;

    protected DestinatairesJpa() {
    }

    public DestinatairesJpa(UUID locataireId, String parType) {
        this.locataireId = locataireId;
        this.parType = parType;
    }

    public String parType() {
        return parType;
    }
}
