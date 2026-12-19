package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code integration.chargement_comptable} (VF-27), en ajout seul. */
@Entity
@Table(schema = "integration", name = "chargement_comptable")
@IdClass(ChargementComptableJpa.Cle.class)
public class ChargementComptableJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private String type;

    @Column(nullable = false, updatable = false)
    private String declenchement;

    @Column(nullable = false, updatable = false)
    private Instant debut;

    @Column(nullable = false, updatable = false)
    private Instant fin;

    @Column(updatable = false)
    private String echec;

    @Column(nullable = false, updatable = false)
    private boolean complet;

    @Column(nullable = false, updatable = false)
    private int lues;

    @Column(nullable = false, updatable = false)
    private int importees;

    @Column(name = "deja_presentes", nullable = false, updatable = false)
    private int dejaPresentes;

    @Column(nullable = false, updatable = false)
    private int rejetees;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Données, déclenchement, début, fin, code d'échec ({@code null} : réussi) et relecture complète. */
    public record Deroulement(String type, String declenchement, Instant debut, Instant fin, String echec, boolean complet) {
    }

    /** Lignes lues, importées, déjà présentes et rejetées. */
    public record Compteurs(int lues, int importees, int dejaPresentes, int rejetees) {
    }

    protected ChargementComptableJpa() {
    }

    public ChargementComptableJpa(Cle cle, Deroulement deroulement, Compteurs compteurs) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.type = deroulement.type();
        this.declenchement = deroulement.declenchement();
        this.debut = deroulement.debut();
        this.fin = deroulement.fin();
        this.echec = deroulement.echec();
        this.complet = deroulement.complet();
        this.lues = compteurs.lues();
        this.importees = compteurs.importees();
        this.dejaPresentes = compteurs.dejaPresentes();
        this.rejetees = compteurs.rejetees();
    }

    public Cle cle() {
        return new Cle(locataireId, id);
    }

    public Deroulement deroulement() {
        return new Deroulement(type, declenchement, debut, fin, echec, complet);
    }

    public Compteurs compteurs() {
        return new Compteurs(lues, importees, dejaPresentes, rejetees);
    }
}
