package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CaracteristiquesMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Parametre;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Violation;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Couverture des types : chaque repas des types visés, chaque jour qui n'est pas une journée d'exception, offre au moins un mets de
 * chaque type de plat exigé (une grillade, une casserole et un plat santé au dîner, par exemple) ; un repas non composé les manque
 * tous. La violation nomme les types manquants.
 */
public final class PolitiqueCouvertureTypes implements PolitiqueComposition {

    public static final CodeStrategie CODE = new CodeStrategie("couverture-types");
    static final String FACTEUR_TYPE_MANQUANT = "typePlatManquant";

    @Override
    public CodeStrategie code() {
        return CODE;
    }

    @Override
    public Set<Parametre> parametresExiges() {
        return Set.of(Parametre.TYPES_REPAS, Parametre.TYPES_PLAT);
    }

    @Override
    public List<Violation> evaluer(MenusCycle menus, Map<RecetteId, CaracteristiquesMets> mets, ParametresRegle parametres) {
        List<TypeRepasId> typesRepas = parametres.typesRepas().stream().sorted().toList();
        return IntStream.rangeClosed(1, menus.duree().jours()).filter(jour -> !menus.estException(jour)).boxed()
                .flatMap(jour -> typesRepas.stream().map(type -> violation(new RepasDuCycle(jour, type), menus, mets, parametres)))
                .flatMap(Optional::stream).toList();
    }

    private static Optional<Violation> violation(RepasDuCycle repas, MenusCycle menus, Map<RecetteId, CaracteristiquesMets> mets,
                                                 ParametresRegle parametres) {
        List<RecetteId> choix = menus.choix(repas);
        Set<TypePlatId> offerts = choix.stream().map(recette -> PolitiqueComposition.de(mets, recette).typePlat())
                .flatMap(Optional::stream).collect(Collectors.toSet());
        List<Facteur> manquants = parametres.typesPlat().stream().filter(type -> !offerts.contains(type))
                .sorted(Comparator.comparing(TypePlatId::valeur))
                .map(type -> new Facteur(FACTEUR_TYPE_MANQUANT, type.valeur().toString())).toList();
        return manquants.isEmpty() ? Optional.empty() : Optional.of(new Violation(repas, choix, manquants));
    }
}
