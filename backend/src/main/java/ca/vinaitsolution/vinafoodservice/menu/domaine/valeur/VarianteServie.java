package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Collections;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Variante servie d'un gabarit (VF-89, EF-02, ADR 0204) : pour chaque composante substituable choisie (rang d'ingrédient, à partir
 * de 1), la denrée servie. Sans choix, c'est la composition prévue. Le bottin dit si la version active la prévoit ; le menu n'en garde
 * que le choix.
 */
public record VarianteServie(SortedMap<Integer, UUID> choix) {

    /** Composantes choisies au plus : le nombre d'ingrédients d'une version. */
    public static final int CHOIX_MAX = 60;
    public static final String INVALIDE = "menu.variante.invalide";
    public static final VarianteServie PREVUE = new VarianteServie(new TreeMap<>());

    public VarianteServie {
        Objects.requireNonNull(choix, "choix");
        if (choix.size() > CHOIX_MAX || choix.entrySet().stream()
                .anyMatch(entree -> entree.getKey() == null || entree.getKey() < 1 || entree.getValue() == null)) {
            throw ValidationEchouee.surLeChamp("variantes", INVALIDE);
        }
        choix = Collections.unmodifiableSortedMap(new TreeMap<>(choix));
    }

    /** Composition prévue : aucune composante choisie. */
    public boolean estPrevue() {
        return choix.isEmpty();
    }
}
