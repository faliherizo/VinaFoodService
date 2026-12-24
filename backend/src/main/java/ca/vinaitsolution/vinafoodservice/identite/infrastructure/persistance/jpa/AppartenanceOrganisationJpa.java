package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code identite.appartenance_organisation} (VF-01c, ADR 0201) : une période {@code [debut, fin)} d'appartenance au
 * donneur d'ordre ({@code donneurOrdre}, sans partenaire) ou à une organisation partenaire. Insérée, puis seulement terminée, corrigée
 * ou retirée par les écritures conditionnelles du dépôt.
 */
@Entity
@Table(schema = "identite", name = "appartenance_organisation")
public class AppartenanceOrganisationJpa {

    @Id
    private UUID id;
    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;
    @Column(name = "utilisateur_id", nullable = false, updatable = false)
    private UUID utilisateurId;
    @Column(name = "donneur_ordre", nullable = false)
    private boolean donneurOrdre;
    @Column(name = "partenaire_id")
    private UUID partenaireId;
    @Column(name = "debut", nullable = false, updatable = false)
    private LocalDate debut;
    @Column(name = "fin")
    private LocalDate fin;

    @Column(name = "modifie_le", insertable = false, updatable = false)
    private Instant modifieLe;

    protected AppartenanceOrganisationJpa() {
    }

    /** Colonnes d'une période ; {@code partenaireId} nul si et seulement si {@code donneurOrdre}. */
    public record Colonnes(UUID id, UUID locataireId, UUID utilisateurId, boolean donneurOrdre, UUID partenaireId, LocalDate debut,
                           LocalDate fin) {
    }

    public AppartenanceOrganisationJpa(Colonnes colonnes) {
        this.id = colonnes.id();
        this.locataireId = colonnes.locataireId();
        this.utilisateurId = colonnes.utilisateurId();
        this.donneurOrdre = colonnes.donneurOrdre();
        this.partenaireId = colonnes.partenaireId();
        this.debut = colonnes.debut();
        this.fin = colonnes.fin();
    }

    public Colonnes colonnes() {
        return new Colonnes(id, locataireId, utilisateurId, donneurOrdre, partenaireId, debut, fin);
    }
}
