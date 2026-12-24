package ca.vinaitsolution.vinafoodservice.menu.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.ComposerRepasCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.port.VariantesMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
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

    private final VariantesMenu variantes;

    public VariantesValidation(VariantesMenu variantes) {
        this.variantes = variantes;
    }

    /** Variantes valides des mets choisis ; les erreurs sont ajoutées à celles du repas. */
    public VariantesRepas valider(LocataireId locataire, List<UUID> choix, List<ComposerRepasCommande.VarianteSaisie> saisies,
                                  ErreursValidation erreurs) {
        Map<Integer, RecetteId> rangs = new HashMap<>();
        Map<RecetteId, VarianteServie> lues = new HashMap<>();
        Set<RecetteId> vues = new HashSet<>();
        for (int rang = 0; rang < saisies.size(); rang++) {
            ComposerRepasCommande.VarianteSaisie saisie = saisies.get(rang);
            String champ = "variantes[" + rang + "]";
            if (saisie == null || saisie.recetteId() == null || !choix.contains(saisie.recetteId())) {
                erreurs.ajouter(champ + ".recetteId", CycleMenus.VARIANTE_METS_ABSENT);
                continue;
            }
            RecetteId mets = new RecetteId(saisie.recetteId());
            if (!vues.add(mets)) {
                erreurs.ajouter("variantes", EN_DOUBLE);
                continue;
            }
            Optional<VarianteServie> variante = variante(saisie.substitutions());
            if (variante.isEmpty()) {
                erreurs.ajouter(champ + ".substitutions", VarianteServie.INVALIDE);
            } else if (!variante.get().estPrevue()) {
                lues.put(mets, variante.get());
                rangs.put(rang, mets);
            }
        }
        Set<RecetteId> nonPrevues = lues.isEmpty() ? Set.of() : variantes.nonPrevues(locataire, lues);
        rangs.forEach((rang, mets) -> {
            if (nonPrevues.contains(mets)) {
                erreurs.ajouter("variantes[" + rang + "].substitutions", NON_PREVUE);
            }
        });
        return new VariantesRepas(lues);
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
