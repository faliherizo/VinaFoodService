package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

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

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Non-redondance (EF-20) : dans un même repas, deux mets ou plus qui partagent une famille de la règle (poulet rôti, vol-au-vent au
 * poulet, salade de poulet) sont une violation, qui nomme la famille.
 */
public final class PolitiqueNonRedondance implements PolitiqueComposition {

    public static final CodeStrategie CODE = new CodeStrategie("non-redondance");
    static final String FACTEUR_FAMILLE = "famille";

    @Override
    public CodeStrategie code() {
        return CODE;
    }

    @Override
    public Set<Parametre> parametresExiges() {
        return Set.of(Parametre.FAMILLES);
    }

    @Override
    public List<Violation> evaluer(MenusCycle menus, Map<RecetteId, CaracteristiquesMets> mets, ParametresRegle parametres) {
        List<FamilleId> familles = parametres.familles().stream().sorted(Comparator.comparing(FamilleId::valeur)).toList();
        return PolitiqueComposition.repasVises(menus, parametres).entrySet().stream()
                .flatMap(repas -> familles.stream().map(famille -> violation(repas.getKey(), repas.getValue(), famille, mets)))
                .flatMap(Optional::stream).toList();
    }

    private static Optional<Violation> violation(RepasDuCycle repas, List<RecetteId> choix, FamilleId famille,
                                                 Map<RecetteId, CaracteristiquesMets> mets) {
        List<RecetteId> partagent = choix.stream().filter(recette -> PolitiqueComposition.de(mets, recette).familles().contient(famille))
                .toList();
        return partagent.size() < 2 ? Optional.empty()
                : Optional.of(new Violation(repas, partagent, List.of(new Facteur(FACTEUR_FAMILLE, famille.valeur().toString()))));
    }
}
