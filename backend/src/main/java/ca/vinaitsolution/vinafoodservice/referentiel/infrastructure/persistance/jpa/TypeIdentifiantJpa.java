package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/**
 * Entité JPA de {@code referentiel.type_identifiant} (ADR 0189) : définition figée à la création ; seule l'activation (et sa
 * justification) se modifie, par un {@code update} HQL.
 */
@Entity
@Table(schema = "referentiel", name = "type_identifiant")
@IdClass(CatalogueJpa.Cle.class)
public class TypeIdentifiantJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private String code;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private String libelles;

    @Column(nullable = false, updatable = false)
    private String portee;

    @Column(name = "algorithme_validation", nullable = false, updatable = false)
    private String algorithmeValidation;

    @Column(name = "parametre_validation", updatable = false)
    private String parametreValidation;

    @Column(nullable = false, updatable = false)
    private String sensibilite;

    @Column(name = "caracteres_visibles", nullable = false, updatable = false)
    private short caracteresVisibles;

    @Column(name = "est_unique", nullable = false, updatable = false)
    private boolean estUnique;

    @Column(name = "exige_motif_demasquage", nullable = false, updatable = false)
    private boolean exigeMotifDemasquage;

    @Column(name = "est_actif", nullable = false)
    private boolean estActif;

    @Column(name = "justification_activation")
    private String justificationActivation;

    /** Code, libellés en JSON, portée. */
    public record Designation(String code, String libelles, String portee) {
    }

    /** Algorithme et paramètre de validation ({@code null} : aucun), sensibilité et caractères visibles. */
    public record Regles(String algorithmeValidation, String parametreValidation, String sensibilite, int caracteresVisibles) {
    }

    /** Unicité, motif exigé au démasquage, activation et sa justification ({@code null} : aucune). */
    public record Usage(boolean estUnique, boolean exigeMotifDemasquage, boolean estActif, String justificationActivation) {
    }

    protected TypeIdentifiantJpa() {
    }

    public TypeIdentifiantJpa(CatalogueJpa.Cle cle, Designation designation, Regles regles, Usage usage) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.code = designation.code();
        this.libelles = designation.libelles();
        this.portee = designation.portee();
        this.algorithmeValidation = regles.algorithmeValidation();
        this.parametreValidation = regles.parametreValidation();
        this.sensibilite = regles.sensibilite();
        this.caracteresVisibles = (short) regles.caracteresVisibles();
        this.estUnique = usage.estUnique();
        this.exigeMotifDemasquage = usage.exigeMotifDemasquage();
        this.estActif = usage.estActif();
        this.justificationActivation = usage.justificationActivation();
    }

    public CatalogueJpa.Cle cle() {
        return new CatalogueJpa.Cle(locataireId, id);
    }

    public Designation designation() {
        return new Designation(code, libelles, portee);
    }

    public Regles regles() {
        return new Regles(algorithmeValidation, parametreValidation, sensibilite, caracteresVisibles);
    }

    public Usage usage() {
        return new Usage(estUnique, exigeMotifDemasquage, estActif, justificationActivation);
    }
}
