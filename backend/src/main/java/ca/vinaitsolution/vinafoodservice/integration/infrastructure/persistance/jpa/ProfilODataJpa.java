package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code integration.profil_odata} (VF-47) : noms distants en listes {@code CODE=Nom} séparées par des virgules (codes
 * d'énumération et identifiants OData validés : ni « = » ni « , »), filtre incrémental, envoi du secret et révision.
 */
@Entity
@Table(schema = "integration", name = "profil_odata")
public class ProfilODataJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(nullable = false)
    private String collections;

    @Column(nullable = false)
    private String champs;

    @Column(name = "filtre_incremental", nullable = false)
    private String filtreIncremental;

    @Column(name = "envoi_secret", nullable = false)
    private String envoiSecret;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Noms distants, filtre incrémental et envoi du secret, tels qu'enregistrés. */
    public record Contenu(String collections, String champs, String filtreIncremental, String envoiSecret) {
    }

    /** Version, auteur et instant du remplacement. */
    public record Revision(long version, String par, Instant le) {
    }

    protected ProfilODataJpa() {
    }

    public ProfilODataJpa(UUID locataireId, Contenu contenu, Revision revision) {
        this.locataireId = locataireId;
        remplacer(contenu, revision);
    }

    public final void remplacer(Contenu contenu, Revision revision) {
        this.collections = contenu.collections();
        this.champs = contenu.champs();
        this.filtreIncremental = contenu.filtreIncremental();
        this.envoiSecret = contenu.envoiSecret();
        this.version = revision.version();
        this.modifiePar = revision.par();
        this.modifieLe = revision.le();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public Contenu contenu() {
        return new Contenu(collections, champs, filtreIncremental, envoiSecret);
    }

    public Revision revision() {
        return new Revision(version, modifiePar, modifieLe);
    }
}
