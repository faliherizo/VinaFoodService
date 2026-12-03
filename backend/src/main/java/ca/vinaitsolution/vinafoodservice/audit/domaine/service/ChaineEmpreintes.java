package ca.vinaitsolution.vinafoodservice.audit.domaine.service;

import ca.vinaitsolution.vinafoodservice.audit.domaine.entite.EntreeJournalConfiguration;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TeteChaine;

import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * Vérification d'un tronçon de la chaîne (MT-05, règle 3) : rangs consécutifs depuis la tête donnée, chaque entrée liée à la
 * précédente et d'empreinte recalculée identique. Rend le premier rang altéré.
 */
public final class ChaineEmpreintes {

    private ChaineEmpreintes() {
    }

    public static Optional<Long> premierRangAltere(TeteChaine depart, List<EntreeJournalConfiguration> entrees,
                                                   UnaryOperator<String> empreinte) {
        TeteChaine precedente = depart;
        for (EntreeJournalConfiguration entree : entrees) {
            boolean estLiee = entree.rang() == precedente.rang() + 1 && entree.chainage().precedente().equals(precedente.empreinte());
            if (!estLiee || !entree.estIntegre(empreinte)) {
                return Optional.of(precedente.rang() + 1);
            }
            precedente = new TeteChaine(entree.rang(), entree.chainage().empreinte());
        }
        return Optional.empty();
    }
}
