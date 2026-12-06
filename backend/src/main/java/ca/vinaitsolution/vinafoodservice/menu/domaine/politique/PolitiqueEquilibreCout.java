package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.BornesSeuil;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CaracteristiquesMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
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
import java.util.stream.Stream;

/**
 * Équilibre de coût (EF-22) : un repas qui offre plus de mets « plus cher » (intervalles d'EF-12 au site du cycle) que le seuil — un
 * filet mignon et une casserole de fruits de mer en croûte, pour un seuil de 1 — est une violation. Un mets non classé (coût partiel,
 * type sans bornes) ne compte pas ; leur nombre est publié.
 */
public final class PolitiqueEquilibreCout implements PolitiqueComposition {

    public static final CodeStrategie CODE = new CodeStrategie("equilibre-cout");
    static final BornesSeuil BORNES = new BornesSeuil(1, 8);
    static final String FACTEUR_SEUIL = "seuil";
    static final String FACTEUR_PLUS_CHERS = "plusChers";
    static final String FACTEUR_NON_CLASSES = "nonClasses";
    static final String FACTEUR_METS_NON_CLASSE = "metsNonClasse";

    @Override
    public CodeStrategie code() {
        return CODE;
    }

    @Override
    public Set<Parametre> parametresExiges() {
        return Set.of(Parametre.SEUIL);
    }

    @Override
    public Optional<BornesSeuil> bornesSeuil() {
        return Optional.of(BORNES);
    }

    @Override
    public boolean exigeCouts() {
        return true;
    }

    @Override
    public List<Violation> evaluer(MenusCycle menus, Map<RecetteId, CaracteristiquesMets> mets, ParametresRegle parametres) {
        int seuil = parametres.seuil().orElse(BORNES.minimum());
        return PolitiqueComposition.repasVises(menus, parametres).entrySet().stream()
                .map(repas -> violation(repas.getKey(), repas.getValue(), seuil, mets)).flatMap(Optional::stream).toList();
    }

    /**
     * Mets servis aux repas visés qui ne sont pas classés (coût partiel, type sans bornes, coût non lu) : ils ne comptent jamais
     * parmi les « plus cher », et la règle le dit même quand elle est respectée (facteur {@value #FACTEUR_NON_CLASSES} : leur
     * nombre ; un facteur {@value #FACTEUR_METS_NON_CLASSE} par mets, dans l'ordre de leurs identifiants).
     */
    @Override
    public List<Facteur> facteurs(MenusCycle menus, Map<RecetteId, CaracteristiquesMets> mets, ParametresRegle parametres) {
        List<RecetteId> nonClasses = PolitiqueComposition.repasVises(menus, parametres).values().stream().flatMap(List::stream)
                .distinct().filter(recette -> !PolitiqueComposition.de(mets, recette).estClasse())
                .sorted(Comparator.comparing(RecetteId::valeur)).toList();
        if (nonClasses.isEmpty()) {
            return List.of();
        }
        return Stream.concat(Stream.of(new Facteur(FACTEUR_NON_CLASSES, String.valueOf(nonClasses.size()))),
                nonClasses.stream().map(recette -> new Facteur(FACTEUR_METS_NON_CLASSE, recette.valeur().toString()))).toList();
    }

    private static Optional<Violation> violation(RepasDuCycle repas, List<RecetteId> choix, int seuil,
                                                 Map<RecetteId, CaracteristiquesMets> mets) {
        List<RecetteId> plusChers = choix.stream().filter(recette -> PolitiqueComposition.de(mets, recette).estPlusCher()).toList();
        if (plusChers.size() <= seuil) {
            return Optional.empty();
        }
        long nonClasses = choix.stream().filter(recette -> !PolitiqueComposition.de(mets, recette).estClasse()).count();
        return Optional.of(new Violation(repas, plusChers, List.of(new Facteur(FACTEUR_SEUIL, String.valueOf(seuil)),
                new Facteur(FACTEUR_PLUS_CHERS, String.valueOf(plusChers.size())),
                new Facteur(FACTEUR_NON_CLASSES, String.valueOf(nonClasses)))));
    }
}
