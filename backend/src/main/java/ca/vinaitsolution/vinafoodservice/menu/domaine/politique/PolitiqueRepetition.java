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
import java.util.SortedMap;
import java.util.stream.IntStream;

/**
 * Répétition : un même mets ne revient pas moins de « seuil » jours après sa dernière présence, en comptant que le cycle recommence
 * après son dernier jour (servi les jours 13 et 2 d'un cycle de 14 jours : 3 jours d'écart). Deux repas du même jour : 0 jour.
 */
public final class PolitiqueRepetition implements PolitiqueComposition {

    public static final CodeStrategie CODE = new CodeStrategie("repetition");
    static final BornesSeuil BORNES = new BornesSeuil(1, 120);
    static final String FACTEUR_SEUIL = "seuil";
    static final String FACTEUR_ECART = "ecart";
    static final String FACTEUR_JOUR_PRECEDENT = "jourPrecedent";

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
    public List<Violation> evaluer(MenusCycle menus, Map<RecetteId, CaracteristiquesMets> mets, ParametresRegle parametres) {
        int seuil = parametres.seuil().orElse(BORNES.minimum());
        SortedMap<RepasDuCycle, List<RecetteId>> vises = PolitiqueComposition.repasVises(menus, parametres);
        return vises.values().stream().flatMap(List::stream).distinct().sorted(Comparator.comparing(RecetteId::valeur))
                .flatMap(recette -> violations(recette, presences(recette, vises), menus, seuil).stream())
                .sorted(Comparator.comparing(Violation::repas)).toList();
    }

    private static List<RepasDuCycle> presences(RecetteId recette, SortedMap<RepasDuCycle, List<RecetteId>> vises) {
        return vises.entrySet().stream().filter(repas -> repas.getValue().contains(recette)).map(Map.Entry::getKey).toList();
    }

    /** Chaque présence est comparée à la précédente ; la première, à la dernière du tour précédent du cycle. */
    private static List<Violation> violations(RecetteId recette, List<RepasDuCycle> presences, MenusCycle menus, int seuil) {
        int nombre = presences.size();
        return IntStream.range(0, nombre).mapToObj(rang -> {
            RepasDuCycle courante = presences.get(rang);
            RepasDuCycle precedente = presences.get((rang + nombre - 1) % nombre);
            int ecart = rang == 0 ? courante.jour() + menus.duree().jours() - precedente.jour()
                    : courante.jour() - precedente.jour();
            return ecart >= seuil ? Optional.<Violation>empty()
                    : Optional.of(new Violation(courante, List.of(recette), List.of(new Facteur(FACTEUR_SEUIL, String.valueOf(seuil)),
                    new Facteur(FACTEUR_ECART, String.valueOf(ecart)),
                    new Facteur(FACTEUR_JOUR_PRECEDENT, String.valueOf(precedente.jour())))));
        }).flatMap(Optional::stream).toList();
    }
}
