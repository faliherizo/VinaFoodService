package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.BornesSeuil;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CaracteristiquesMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Parametre;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PopulariteRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PopularitesCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Violation;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Popularité minimale (EF-24, ADR 0126) : aux repas visés, chaque mets dont la popularité prévue (prevision, EF-23) est sous le
 * seuil — un plat délaissé quand il est offert avec les autres choix du repas — est une violation, expliquée par sa popularité, le
 * seuil et les services observés. Un repas sans estimation (trop peu d'observations, aucun mets typé) n'est pas jugé ; leur nombre
 * est publié.
 */
public final class PolitiquePopulariteMinimale implements PolitiqueComposition {

    public static final CodeStrategie CODE = new CodeStrategie("popularite-minimale");
    static final BornesSeuil BORNES = new BornesSeuil(1, 50);
    static final String FACTEUR_SEUIL = "seuil";
    static final String FACTEUR_POPULARITE = "popularitePrevue";
    static final String FACTEUR_OBSERVATIONS = "observations";
    static final String FACTEUR_NON_ESTIMES = "repasNonEstimes";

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
    public boolean exigePopularites() {
        return true;
    }

    /** Sans popularité lue, aucun repas n'est estimé : rien n'est jugé. */
    @Override
    public List<Violation> evaluer(MenusCycle menus, Map<RecetteId, CaracteristiquesMets> mets, ParametresRegle parametres) {
        return evaluer(menus, mets, parametres, PopularitesCycle.AUCUNE);
    }

    @Override
    public List<Violation> evaluer(MenusCycle menus, Map<RecetteId, CaracteristiquesMets> mets, ParametresRegle parametres,
                                   PopularitesCycle popularites) {
        BigDecimal seuil = BigDecimal.valueOf(parametres.seuil().orElse(BORNES.minimum()));
        return PolitiqueComposition.repasVises(menus, parametres).entrySet().stream()
                .flatMap(repas -> popularites.de(repas.getKey()).filter(PopulariteRepas::estimee).stream()
                        .flatMap(popularite -> violations(repas.getKey(), repas.getValue(), popularite, seuil)))
                .toList();
    }

    @Override
    public List<Facteur> facteurs(MenusCycle menus, Map<RecetteId, CaracteristiquesMets> mets, ParametresRegle parametres,
                                  PopularitesCycle popularites) {
        long nonEstimes = PolitiqueComposition.repasVises(menus, parametres).keySet().stream()
                .filter(repas -> popularites.de(repas).filter(PopulariteRepas::estimee).isEmpty()).count();
        return nonEstimes == 0 ? List.of() : List.of(new Facteur(FACTEUR_NON_ESTIMES, String.valueOf(nonEstimes)));
    }

    private static Stream<Violation> violations(RepasDuCycle repas, List<RecetteId> choix, PopulariteRepas popularite,
                                                BigDecimal seuil) {
        return choix.stream().flatMap(recette -> popularite.de(recette).filter(prevue -> prevue.compareTo(seuil) < 0).stream()
                .map(prevue -> new Violation(repas, List.of(recette), List.of(new Facteur(FACTEUR_SEUIL, seuil.toPlainString()),
                        new Facteur(FACTEUR_POPULARITE, prevue.toPlainString()),
                        new Facteur(FACTEUR_OBSERVATIONS, String.valueOf(popularite.observations()))))));
    }
}
