package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code traiteur.cout_service} (ADR 0176), en ajout seul : coût d'un service, identifié par la demande servie. */
@Entity
@Table(schema = "traiteur", name = "cout_service")
@IdClass(CoutServiceJpa.Cle.class)
public class CoutServiceJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID siteId;

    private BigDecimal valeurSorties;

    private BigDecimal forfaitParPersonne;

    private int personnes;

    private BigDecimal montant;

    private String categorie;

    private String reference;

    private Instant etabliLe;

    /** Tenant et demande servie : un service, une imputation. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Valeur des sorties, forfait par personne, personnes servies et coût de revient. */
    public record Montants(BigDecimal valeurSorties, BigDecimal forfaitParPersonne, int personnes, BigDecimal montant) {
    }

    /** Catégorie budgétaire, référence et instant. */
    public record Imputation(String categorie, String reference, Instant etabliLe) {
    }

    protected CoutServiceJpa() {
    }

    public CoutServiceJpa(Cle cle, UUID siteId, Montants montants, Imputation imputation) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.siteId = siteId;
        this.valeurSorties = montants.valeurSorties();
        this.forfaitParPersonne = montants.forfaitParPersonne();
        this.personnes = montants.personnes();
        this.montant = montants.montant();
        this.categorie = imputation.categorie();
        this.reference = imputation.reference();
        this.etabliLe = imputation.etabliLe();
    }

    public Cle cle() {
        return new Cle(locataireId, id);
    }

    public UUID siteId() {
        return siteId;
    }

    public Montants montants() {
        return new Montants(valeurSorties, forfaitParPersonne, personnes, montant);
    }

    public Imputation imputation() {
        return new Imputation(categorie, reference, etabliLe);
    }
}
