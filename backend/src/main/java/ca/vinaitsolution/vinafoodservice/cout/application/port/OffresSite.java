package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Offre;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Offres des denrées chez ces fournisseurs au jour (couche anticorruption vers catalogue et tarification) : les articles actifs qui
 * ont un prix en vigueur ; une denrée sans offre est absente.
 */
public interface OffresSite {

    /** Critères d'une lecture d'offres : fournisseurs du site, denrées d'une page de recettes, date des prix. */
    record Criteres(Set<FournisseurId> fournisseurs, Set<DenreeId> denrees, LocalDate jour) {

        public Criteres {
            fournisseurs = Set.copyOf(fournisseurs);
            denrees = Set.copyOf(denrees);
        }
    }

    Map<DenreeId, List<Offre>> offres(LocataireId locataire, Criteres criteres);
}
