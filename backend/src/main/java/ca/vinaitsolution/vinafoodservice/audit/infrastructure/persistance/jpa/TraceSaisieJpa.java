package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code audit.trace_saisie} (EF-62, ADR 0156, ADR 0189) : en ajout seul (SELECT, INSERT accordés) ; contenu aplati en
 * JSON, lu entier.
 */
@Entity
@Table(schema = "audit", name = "trace_saisie")
@IdClass(ConsultationSensibleJpa.Cle.class)
public class TraceSaisieJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private String nature;

    @Column(nullable = false, updatable = false)
    private String objet;

    @Column(name = "site_id", updatable = false)
    private UUID siteId;

    @Column(updatable = false)
    private LocalDate jour;

    @Column(updatable = false)
    private BigDecimal valeur;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private String contenu;

    @Column(nullable = false, updatable = false)
    private String auteur;

    @Column(name = "saisie_le", nullable = false, updatable = false)
    private Instant saisieLe;

    /** Nature, objet saisi, site et jour concernés ({@code null} : absents). */
    public record Repere(String nature, String objet, UUID siteId, LocalDate jour) {
    }

    /** Valeur saisie ({@code null} : absente) et contenu aplati en JSON. */
    public record Saisie(BigDecimal valeur, String contenu) {
    }

    /** Auteur (sujet stable) et instant. */
    public record Signature(String auteur, Instant le) {
    }

    protected TraceSaisieJpa() {
    }

    public TraceSaisieJpa(ConsultationSensibleJpa.Cle cle, Repere repere, Saisie saisie, Signature signature) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.nature = repere.nature();
        this.objet = repere.objet();
        this.siteId = repere.siteId();
        this.jour = repere.jour();
        this.valeur = saisie.valeur();
        this.contenu = saisie.contenu();
        this.auteur = signature.auteur();
        this.saisieLe = signature.le();
    }

    public UUID id() {
        return id;
    }

    public Repere repere() {
        return new Repere(nature, objet, siteId, jour);
    }

    public Saisie saisie() {
        return new Saisie(valeur, contenu);
    }

    public Signature signature() {
        return new Signature(auteur, saisieLe);
    }
}
