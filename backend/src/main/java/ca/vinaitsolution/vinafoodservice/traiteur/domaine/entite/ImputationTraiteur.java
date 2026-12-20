package ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CategorieImputation;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.ForfaitParPersonne;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TypeTraiteurId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres d'imputation des services de traiteur du tenant (ADR 0176) : catégorie budgétaire et forfaits par personne de ses
 * types de service ; versionnés (ADR 0040). Sans paramètres enregistrés, le tenant a ceux {@linkplain #parDefaut(LocataireId) par
 * défaut} : consommation, aucun forfait, version 0.
 */
public final class ImputationTraiteur {

    /** Forfaits au plus : un par type de service désigné, lecture bornée. */
    public static final int FORFAITS_MAX = 50;

    private final LocataireId locataire;
    private Reglages reglages;
    private Revision revision;

    /** Catégorie et forfaits, un au plus par type. */
    public record Reglages(CategorieImputation categorie, List<ForfaitParPersonne> forfaits) {

        public Reglages {
            Objects.requireNonNull(categorie, "categorie");
            forfaits = List.copyOf(forfaits);
            if (forfaits.size() > FORFAITS_MAX) {
                throw new IllegalArgumentException("Au plus " + FORFAITS_MAX + " forfaits");
            }
            if (forfaits.stream().map(ForfaitParPersonne::type).distinct().count() != forfaits.size()) {
                throw new IllegalArgumentException("Un forfait au plus par type de service");
            }
        }

        /** Forfait par personne du type ; 0 $ s'il n'en a pas. */
        public BigDecimal forfait(TypeTraiteurId type) {
            return forfaits.stream().filter(forfait -> forfait.type().equals(type)).map(ForfaitParPersonne::montant).findFirst()
                    .orElse(BigDecimal.ZERO.setScale(2));
        }
    }

    public ImputationTraiteur(LocataireId locataire, Reglages reglages, Revision revision) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.reglages = Objects.requireNonNull(reglages, "reglages");
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    public static ImputationTraiteur parDefaut(LocataireId locataire) {
        return new ImputationTraiteur(locataire, new Reglages(CategorieImputation.CONSOMMATION, List.of()),
                new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /**
     * Remplace catégorie et forfaits sur la version lue.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre version a été
     *                                                                                    enregistrée entre-temps
     */
    public void remplacer(Reglages nouveaux, Modification modification) {
        Objects.requireNonNull(nouveaux, "nouveaux");
        revision = revision.succeder(modification);
        reglages = nouveaux;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Reglages reglages() {
        return reglages;
    }

    public Revision revision() {
        return revision;
    }
}
