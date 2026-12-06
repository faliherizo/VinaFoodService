package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code integration.connecteur_comptable} (VF-27) : réglage versionné, santé et planification tenues à part par les
 * échanges. Aucun secret : seul le nom de sa référence au coffre.
 */
@Entity
@Table(schema = "integration", name = "connecteur_comptable")
public class ConnecteurComptableJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(nullable = false)
    private String protocole;

    private String adresse;

    private String jeton;

    @Column(name = "secret_reference")
    private String secretReference;

    @Column(nullable = false)
    private String capacites;

    @Column(name = "frequence_budgets_heures", nullable = false)
    private int frequenceBudgetsHeures;

    @Column(name = "frequence_factures_heures", nullable = false)
    private int frequenceFacturesHeures;

    @Column(nullable = false)
    private boolean actif;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    @Column(name = "dernier_succes")
    private Instant dernierSucces;

    @Column(name = "dernier_echec")
    private Instant dernierEchec;

    @Column(name = "dernier_code")
    private String dernierCode;

    @Column(name = "echecs_consecutifs", nullable = false)
    private int echecsConsecutifs;

    @Column(name = "ouvert_jusqua")
    private Instant ouvertJusqua;

    @Column(name = "prochain_budgets")
    private Instant prochainBudgets;

    @Column(name = "prochain_factures")
    private Instant prochainFactures;

    @Column(name = "prochain_paiements")
    private Instant prochainPaiements;

    /** Stratégie, adresses, nom du secret, capacités (liste séparée par des virgules), cadences et activation. */
    public record Reglage(String protocole, String adresse, String jeton, String secretReference, String capacites,
                          int frequenceBudgetsHeures, int frequenceFacturesHeures, boolean actif) {
    }

    /** Version, auteur et instant du réglage. */
    public record Revision(long version, String par, Instant le) {
    }

    /** Santé ({@code null} : absent). */
    public record Sante(Instant dernierSucces, Instant dernierEchec, String dernierCode, int echecsConsecutifs, Instant ouvertJusqua) {
    }

    /** Prochains chargements planifiés ({@code null} : à la demande). */
    public record Prochains(Instant budgets, Instant factures, Instant paiements) {
    }

    protected ConnecteurComptableJpa() {
    }

    public ConnecteurComptableJpa(UUID locataireId, Reglage reglage, Revision revision) {
        this.locataireId = locataireId;
        regler(reglage, revision);
    }

    public final void regler(Reglage reglage, Revision revision) {
        this.protocole = reglage.protocole();
        this.adresse = reglage.adresse();
        this.jeton = reglage.jeton();
        this.secretReference = reglage.secretReference();
        this.capacites = reglage.capacites();
        this.frequenceBudgetsHeures = reglage.frequenceBudgetsHeures();
        this.frequenceFacturesHeures = reglage.frequenceFacturesHeures();
        this.actif = reglage.actif();
        this.version = revision.version();
        this.modifiePar = revision.par();
        this.modifieLe = revision.le();
    }

    public void noter(Sante sante) {
        this.dernierSucces = sante.dernierSucces();
        this.dernierEchec = sante.dernierEchec();
        this.dernierCode = sante.dernierCode();
        this.echecsConsecutifs = sante.echecsConsecutifs();
        this.ouvertJusqua = sante.ouvertJusqua();
    }

    public void programmer(Prochains prochains) {
        this.prochainBudgets = prochains.budgets();
        this.prochainFactures = prochains.factures();
        this.prochainPaiements = prochains.paiements();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public Reglage reglage() {
        return new Reglage(protocole, adresse, jeton, secretReference, capacites, frequenceBudgetsHeures, frequenceFacturesHeures, actif);
    }

    public Revision revision() {
        return new Revision(version, modifiePar, modifieLe);
    }

    public Sante sante() {
        return new Sante(dernierSucces, dernierEchec, dernierCode, echecsConsecutifs, ouvertJusqua);
    }

    public Prochains prochains() {
        return new Prochains(prochainBudgets, prochainFactures, prochainPaiements);
    }
}
