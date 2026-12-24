package ca.vinaitsolution.vinafoodservice.menu.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.ComposerRepasCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.port.VariantesMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VarianteServie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariantesRepas;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Valide les variantes servies saisies d'un repas (VF-89) : chacune vise un mets parmi les choix, une seule fois ; ses substitutions
 * (rang ≥ 1, distincts, denrée présente, au plus {@value VarianteServie#CHOIX_MAX}) ; puis la version active du mets doit les prévoir.
 * Erreurs par champ : {@code variantes[i].recetteId}, {@code variantes[i].substitutions}, {@code variantes}.
 */
public final class VariantesValidation {

    public static final String EN_DOUBLE = "menu.variante.en-double";
    public static final String NON_PREVUE = "menu.variante.non-prevue";
    public static final String TROP_NOMBREUSES = "menu.variante.trop-nombreuses";

    private final VariantesMenu variantes;

    public VariantesValidation(VariantesMenu variantes) {
        this.variantes = variantes;
    }

    /**
     * Variantes valides des mets choisis ; les erreurs sont ajoutées à celles du repas. Plus de {@value ChoixRepas#MAXIMUM} variantes
     * sont refusées d'entrée (une par mets choisi au plus) : la version active n'est lue que pour une demande bornée.
     */
    public VariantesRepas valider(LocataireId locataire, List<UUID> choix, List<ComposerRepasCommande.VarianteSaisie> saisies,
                                  ErreursValidation erreurs) {
        if (saisies.size() > ChoixRepas.MAXIMUM) {
            erreurs.ajouter("variantes", TROP_NOMBREUSES);
            return VariantesRepas.AUCUNE;
        }
        Map<Integer, RecetteId> rangs = new HashMap<>();
        Map<RecetteId, VarianteServie> lues = new HashMap<>();
        Set<RecetteId> vues = new HashSet<>();
        for (int rang = 0; rang < saisies.size(); rang++) {
            int courant = rang;
            lire(new Saisie(rang, saisies.get(rang)), choix, vues, erreurs).ifPresent(lue -> {
                lues.put(lue.mets(), lue.variante());
                rangs.put(courant, lue.mets());
            });
        }
        signalerNonPrevues(lues.isEmpty() ? Set.of() : variantes.nonPrevues(locataire, lues), rangs, erreurs);
        return new VariantesRepas(lues);
    }

    private record Saisie(int rang, ComposerRepasCommande.VarianteSaisie variante) {

        String champ() {
            return "variantes[" + rang + "]";
        }
    }

    private record Lue(RecetteId mets, VarianteServie variante) {
    }

    /** Variante substituée d'une saisie valide ; vide si elle est refusée (erreur ajoutée) ou si elle est la composition prévue. */
    private static Optional<Lue> lire(Saisie saisie, List<UUID> choix, Set<RecetteId> vues, ErreursValidation erreurs) {
        ComposerRepasCommande.VarianteSaisie lue = saisie.variante();
        if (lue == null || lue.recetteId() == null || !choix.contains(lue.recetteId())) {
            erreurs.ajouter(saisie.champ() + ".recetteId", CycleMenus.VARIANTE_METS_ABSENT);
            return Optional.empty();
        }
        RecetteId mets = new RecetteId(lue.recetteId());
        if (!vues.add(mets)) {
            erreurs.ajouter("variantes", EN_DOUBLE);
            return Optional.empty();
        }
        Optional<VarianteServie> variante = variante(lue.substitutions());
        if (variante.isEmpty()) {
            erreurs.ajouter(saisie.champ() + ".substitutions", VarianteServie.INVALIDE);
        }
        return variante.filter(servie -> !servie.estPrevue()).map(servie -> new Lue(mets, servie));
    }

    private static void signalerNonPrevues(Set<RecetteId> nonPrevues, Map<Integer, RecetteId> rangs, ErreursValidation erreurs) {
        rangs.forEach((rang, mets) -> {
            if (nonPrevues.contains(mets)) {
                erreurs.ajouter("variantes[" + rang + "].substitutions", NON_PREVUE);
            }
        });
    }

    /** Substitutions saisies ; vide si l'une est absente, hors bornes ou répète un rang (jamais une erreur interne). */
    private static Optional<VarianteServie> variante(List<ComposerRepasCommande.SubstitutionSaisie> substitutions) {
        if (substitutions == null || substitutions.size() > VarianteServie.CHOIX_MAX) {
            return Optional.empty();
        }
        SortedMap<Integer, UUID> choix = new TreeMap<>();
        for (ComposerRepasCommande.SubstitutionSaisie substitution : substitutions) {
            if (substitution == null || substitution.rang() == null || substitution.rang() < 1 || substitution.denreeId() == null
                    || choix.put(substitution.rang(), substitution.denreeId()) != null) {
                return Optional.empty();
            }
        }
        return Optional.of(new VarianteServie(choix));
    }
}
