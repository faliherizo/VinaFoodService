package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/** Entrée du journal de configuration (MT-05) : écrite une fois, jamais modifiée (le rôle applicatif n'a pas `UPDATE`). */
@Entity
@Table(schema = "audit", name = "entree_journal_configuration")
public class EntreeJournalConfigurationJpa {

    /** Clé : tenant et rang dans sa chaîne. */
    @Embeddable
    public record Cle(@Column(name = "locataire_id") UUID locataireId, @Column(name = "rang") long rang) {
    }

    /** Champs de l'entrée, regroupés pour la construction. */
    public record Champs(Instant horodatage, String acteur, String domaine, String famille) {
    }

    /** Objet, version, contenu JSON aplati et chaînage. */
    public record Suite(String objet, int version, String contenu, String empreintePrecedente, String empreinte) {
    }

    @EmbeddedId
    private Cle cle;

    @Column(nullable = false, updatable = false)
    private Instant horodatage;

    @Column(nullable = false, updatable = false)
    private String acteur;

    @Column(nullable = false, updatable = false)
    private String domaine;

    @Column(nullable = false, updatable = false)
    private String famille;

    @Column(nullable = false, updatable = false)
    private String objet;

    @Column(nullable = false, updatable = false)
    private int version;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private String contenu;

    @Column(name = "empreinte_precedente", nullable = false, updatable = false)
    private String empreintePrecedente;

    @Column(nullable = false, updatable = false)
    private String empreinte;

    protected EntreeJournalConfigurationJpa() {
    }

    public EntreeJournalConfigurationJpa(Cle cle, Champs champs, Suite suite) {
        this.cle = cle;
        this.horodatage = champs.horodatage();
        this.acteur = champs.acteur();
        this.domaine = champs.domaine();
        this.famille = champs.famille();
        this.objet = suite.objet();
        this.version = suite.version();
        this.contenu = suite.contenu();
        this.empreintePrecedente = suite.empreintePrecedente();
        this.empreinte = suite.empreinte();
    }

    public Cle cle() {
        return cle;
    }

    public Champs champs() {
        return new Champs(horodatage, acteur, domaine, famille);
    }

    public Suite suite() {
        return new Suite(objet, version, contenu, empreintePrecedente, empreinte);
    }
}
