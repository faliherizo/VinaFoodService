package ca.vinaitsolution.vinafoodservice.production.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.CoutsProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Perte;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.service.DepassementProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Valorisation;

import java.util.Objects;
import java.util.Optional;

/**
 * Évaluation d'une perte au moment de son écriture, à la saisie comme à la correction : contrôle de cohérence avec la production
 * enregistrée (EF-63 : un dépassement se confirme) et valeur du mets perdu au coût de revient du site et du jour (EF-46). La perte
 * d'une denrée n'est pas valorisée ici : le coût d'un lot appartient à l'inventaire (VF-11).
 */
public record EvaluationPerte(ProductionRepository productions, CoutsProduction couts) {

    static final String DEPASSE_PRODUCTION = "production.perte.depasse-production";

    public EvaluationPerte {
        Objects.requireNonNull(productions, "productions");
        Objects.requireNonNull(couts, "couts");
    }

    /** @throws ValidationEchouee sur {@code quantite} si la perte dépasse la production enregistrée sans confirmation */
    public Perte.Evaluation evaluer(LocataireId locataire, Perte.Constat constat, boolean confirmerDepassement) {
        Optional<RecetteId> recette = constat.objet().recette();
        if (recette.isEmpty() || constat.quantite().estNulle()) {
            return new Perte.Evaluation(Optional.empty(), false);
        }
        Optional<Quantite> reference = DepassementProduction.reference(productions.duJour(locataire, constat.site(), constat.jour()),
                constat.repas(), recette.get());
        boolean depasse = DepassementProduction.depasse(constat.quantite(), reference);
        if (depasse && !confirmerDepassement) {
            throw ValidationEchouee.surLeChamp("quantite", DEPASSE_PRODUCTION);
        }
        Optional<Valorisation> valeur = couts.coutParPortion(locataire, constat.site(), constat.jour(), recette.get())
                .map(cout -> Valorisation.dePortions(cout.coutParPortion(), constat.quantite(), cout.estPartiel()));
        return new Perte.Evaluation(valeur, depasse);
    }
}
