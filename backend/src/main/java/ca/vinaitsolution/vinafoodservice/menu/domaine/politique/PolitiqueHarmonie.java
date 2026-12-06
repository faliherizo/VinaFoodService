package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Accord;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CaracteristiquesMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Parametre;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Violation;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Harmonie (EF-21) : pour chaque accord proscrit (A, B) de la règle, un repas qui offre un mets de la famille A et un autre mets de
 * la famille B (des pâtes servies avec une purée, par exemple) est une violation qui nomme les deux familles.
 */
public final class PolitiqueHarmonie implements PolitiqueComposition {

    public static final CodeStrategie CODE = new CodeStrategie("harmonie");
    static final String FACTEUR_PREMIERE = "famillePremiere";
    static final String FACTEUR_SECONDE = "familleSeconde";

    @Override
    public CodeStrategie code() {
        return CODE;
    }

    @Override
    public Set<Parametre> parametresExiges() {
        return Set.of(Parametre.ACCORDS);
    }

    @Override
    public List<Violation> evaluer(MenusCycle menus, Map<RecetteId, CaracteristiquesMets> mets, ParametresRegle parametres) {
        return PolitiqueComposition.repasVises(menus, parametres).entrySet().stream()
                .flatMap(repas -> parametres.accords().stream().map(accord -> violation(repas.getKey(), repas.getValue(), accord, mets)))
                .flatMap(Optional::stream).toList();
    }

    private static Optional<Violation> violation(RepasDuCycle repas, List<RecetteId> choix, Accord accord,
                                                 Map<RecetteId, CaracteristiquesMets> mets) {
        List<RecetteId> premiers = deLaFamille(choix, accord.premiere(), mets);
        List<RecetteId> seconds = deLaFamille(choix, accord.seconde(), mets);
        boolean desaccord = premiers.stream().anyMatch(premier -> seconds.stream().anyMatch(second -> !second.equals(premier)));
        if (!desaccord) {
            return Optional.empty();
        }
        List<RecetteId> enCause = choix.stream().filter(recette -> premiers.contains(recette) || seconds.contains(recette)).toList();
        return Optional.of(new Violation(repas, enCause, List.of(new Facteur(FACTEUR_PREMIERE, accord.premiere().valeur().toString()),
                new Facteur(FACTEUR_SECONDE, accord.seconde().valeur().toString()))));
    }

    private static List<RecetteId> deLaFamille(List<RecetteId> choix, FamilleId famille, Map<RecetteId, CaracteristiquesMets> mets) {
        return choix.stream().filter(recette -> PolitiqueComposition.de(mets, recette).familles().contient(famille)).toList();
    }
}
