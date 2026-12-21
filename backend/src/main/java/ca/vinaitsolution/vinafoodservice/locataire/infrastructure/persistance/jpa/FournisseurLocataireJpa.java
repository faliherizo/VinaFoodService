package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Fournisseur d'identité d'un tenant (ADR 0036) : le document JSON, seul écrit, et les trois champs que les recherches filtrent, que la
 * <strong>base</strong> calcule à partir de lui. Ils ne peuvent donc pas s'en écarter, même écrits par une version antérieure.
 */
@Embeddable
public record FournisseurLocataireJpa(
        @JdbcTypeCode(SqlTypes.JSON) @Column(name = "fournisseur_identite", insertable = false) String document,
        @Column(name = "fournisseur_emetteur", insertable = false, updatable = false) String emetteur,
        @Column(name = "fournisseur_est_actif", insertable = false, updatable = false) boolean estActif,
        @Column(name = "fournisseur_est_visible", insertable = false, updatable = false) boolean estVisible) {
}
