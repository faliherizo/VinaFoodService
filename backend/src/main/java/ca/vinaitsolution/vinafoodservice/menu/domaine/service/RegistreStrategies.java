package ca.vinaitsolution.vinafoodservice.menu.domaine.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Parametre;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Stratégies de composition offertes par le logiciel (ADR 0119), injectées par la configuration : la liste publiée, la stratégie
 * d'un code, et la vérification des paramètres d'une règle (exigés présents, seuil dans ses bornes).
 */
public final class RegistreStrategies {

    public static final String PARAMETRE_REQUIS = "menu.regle.parametre-requis";
    public static final String SEUIL_INVALIDE = "menu.regle.seuil-invalide";

    private final SortedMap<CodeStrategie, PolitiqueComposition> strategies = new TreeMap<>();

    public RegistreStrategies(List<PolitiqueComposition> politiques) {
        politiques.forEach(politique -> {
            if (strategies.putIfAbsent(politique.code(), politique) != null) {
                throw new IllegalArgumentException("Stratégie déclarée deux fois : " + politique.code().valeur());
            }
        });
    }

    /** Stratégies offertes, par code. */
    public List<PolitiqueComposition> strategies() {
        return List.copyOf(strategies.values());
    }

    public Optional<PolitiqueComposition> strategie(CodeStrategie code) {
        return Optional.ofNullable(strategies.get(code));
    }

    /** Erreurs des paramètres d'une règle de cette stratégie, par champ ; vide s'ils sont valides. */
    public List<ErreurChamp> erreurs(PolitiqueComposition politique, ParametresRegle parametres) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        politique.parametresExiges().stream().filter(parametre -> !parametres.renseigne(parametre)).sorted()
                .forEach(parametre -> erreurs.add(new ErreurChamp(parametre.champ(), PARAMETRE_REQUIS)));
        politique.bornesSeuil().ifPresent(bornes -> parametres.seuil().filter(seuil -> !bornes.contient(seuil))
                .ifPresent(seuil -> erreurs.add(new ErreurChamp(Parametre.SEUIL.champ(), SEUIL_INVALIDE))));
        return List.copyOf(erreurs);
    }
}
