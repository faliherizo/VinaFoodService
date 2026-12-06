package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code integration.hotes_autorises} : un enregistrement par tenant, hôtes séparés par une espace. */
@Entity
@Table(schema = "integration", name = "hotes_autorises")
public class HotesAutorisesJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(nullable = false)
    private String hotes;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    protected HotesAutorisesJpa() {
    }

    public HotesAutorisesJpa(UUID locataireId, String hotes, ConnecteurJpa.Revision revision) {
        this.locataireId = locataireId;
        remplacer(hotes, revision);
    }

    public final void remplacer(String nouveaux, ConnecteurJpa.Revision revision) {
        this.hotes = nouveaux;
        this.version = revision.version();
        this.modifiePar = revision.par();
        this.modifieLe = revision.le();
    }

    public String hotes() {
        return hotes;
    }

    public ConnecteurJpa.Revision revision() {
        return new ConnecteurJpa.Revision(version, modifiePar, modifieLe);
    }
}
