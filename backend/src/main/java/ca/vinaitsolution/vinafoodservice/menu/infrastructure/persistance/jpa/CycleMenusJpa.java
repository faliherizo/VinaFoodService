package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Entité JPA de {@code menu.cycle_menus} (ADR 0009), avec ses journées d'exception en collection d'éléments. La clé primaire en
 * base reste {@code (locataire_id, id)} ; l'entité est identifiée par {@code id} et les requêtes filtrent {@code locataireId}.
 */
@Entity
@Table(schema = "menu", name = "cycle_menus")
public class CycleMenusJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(name = "site_id", nullable = false, updatable = false)
    private UUID siteId;

    @Column(nullable = false, updatable = false)
    private String nom;

    @Column(name = "duree_jours", nullable = false, updatable = false)
    private int dureeJours;

    @Column(nullable = false, updatable = false)
    private LocalDate debut;

    @Column(name = "numero_version", nullable = false, updatable = false)
    private int numeroVersion;

    @Column(name = "precedente_id", updatable = false)
    private UUID precedenteId;

    @Column(name = "version_creee_par", updatable = false)
    private String versionCreeePar;

    @Column(name = "version_creee_le", updatable = false)
    private Instant versionCreeeLe;

    // État, version et validation ne s'écrivent que par la mise à jour conditionnelle sur la version lue (ADR 0120) : le merge
    // des journées d'exception ne doit jamais écraser une version plus récente.
    @Column(nullable = false, updatable = false)
    private String etat;

    @Column(nullable = false, updatable = false)
    private long version;

    @Column(name = "modifie_par", updatable = false)
    private String modifiePar;

    @Column(name = "modifie_le", updatable = false)
    private Instant modifieLe;

    @Column(name = "soumis_par", updatable = false)
    private String soumisPar;

    @Column(name = "soumis_le", updatable = false)
    private Instant soumisLe;

    @Column(name = "decide_par", updatable = false)
    private String decidePar;

    @Column(name = "decide_le", updatable = false)
    private Instant decideLe;

    @Column(name = "commentaire_retour", updatable = false)
    private String commentaireRetour;

    @Column(name = "regles_figees_le", updatable = false)
    private Instant reglesFigeesLe;

    @ElementCollection
    @CollectionTable(schema = "menu", name = "journee_exception", joinColumns = @JoinColumn(name = "cycle_id"))
    private Set<JourneeExceptionJpa> exceptions = new HashSet<>();

    protected CycleMenusJpa() {
    }

    /** Identifiants du cycle, de son tenant et de son site. */
    public record Identite(UUID id, UUID locataireId, UUID siteId) {
    }

    /** Nom, durée, premier jour, état et place dans la suite des versions (VF-90). */
    public record Description(String nom, int dureeJours, LocalDate debut, String etat, Lignee lignee) {
    }

    /** Numéro de version ; pour une nouvelle version, la précédente et sa création (VF-90). */
    public record Lignee(int numero, Optional<UUID> precedente, Optional<Evenement> creation) {
    }

    /**
     * Version, dernière modification et validation (commentaire général d'un retour, instant des règles figées à l'approbation,
     * VF-90) ; les absents sont {@code null} en base.
     */
    public record Suivi(long version, Optional<Evenement> modification, Optional<Evenement> soumission, Optional<Evenement> decision,
                        Optional<String> commentaireRetour, Optional<Instant> reglesFigeesLe) {
    }

    /** Auteur et instant d'un événement du cycle. */
    public record Evenement(String par, Instant le) {
    }

    public CycleMenusJpa(Identite identite, Description description, Suivi suivi, Set<JourneeExceptionJpa> exceptions) {
        this.id = identite.id();
        this.locataireId = identite.locataireId();
        this.siteId = identite.siteId();
        this.nom = description.nom();
        this.dureeJours = description.dureeJours();
        this.debut = description.debut();
        this.etat = description.etat();
        this.numeroVersion = description.lignee().numero();
        this.precedenteId = description.lignee().precedente().orElse(null);
        this.versionCreeePar = description.lignee().creation().map(Evenement::par).orElse(null);
        this.versionCreeeLe = description.lignee().creation().map(Evenement::le).orElse(null);
        this.version = suivi.version();
        this.modifiePar = suivi.modification().map(Evenement::par).orElse(null);
        this.modifieLe = suivi.modification().map(Evenement::le).orElse(null);
        this.soumisPar = suivi.soumission().map(Evenement::par).orElse(null);
        this.soumisLe = suivi.soumission().map(Evenement::le).orElse(null);
        this.decidePar = suivi.decision().map(Evenement::par).orElse(null);
        this.decideLe = suivi.decision().map(Evenement::le).orElse(null);
        this.commentaireRetour = suivi.commentaireRetour().orElse(null);
        this.reglesFigeesLe = suivi.reglesFigeesLe().orElse(null);
        this.exceptions = new HashSet<>(exceptions);
    }

    public Suivi suivi() {
        return new Suivi(version, evenement(modifiePar, modifieLe), evenement(soumisPar, soumisLe), evenement(decidePar, decideLe),
                Optional.ofNullable(commentaireRetour), Optional.ofNullable(reglesFigeesLe));
    }

    public Lignee lignee() {
        return new Lignee(numeroVersion, Optional.ofNullable(precedenteId), evenement(versionCreeePar, versionCreeeLe));
    }

    private static Optional<Evenement> evenement(String par, Instant le) {
        return Optional.ofNullable(par).map(auteur -> new Evenement(auteur, le));
    }

    public UUID id() {
        return id;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID siteId() {
        return siteId;
    }

    public String nom() {
        return nom;
    }

    public int dureeJours() {
        return dureeJours;
    }

    public LocalDate debut() {
        return debut;
    }

    public String etat() {
        return etat;
    }

    public Set<JourneeExceptionJpa> exceptions() {
        return exceptions;
    }
}
