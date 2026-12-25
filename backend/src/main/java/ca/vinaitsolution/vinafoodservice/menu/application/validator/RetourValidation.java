package ca.vinaitsolution.vinafoodservice.menu.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.DeciderCycleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Retour;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Valide un retour saisi (VF-90) : commentaire général facultatif s'il y a des commentaires par cellule ; chaque cellule, un jour du
 * cycle et un type de repas en vigueur du tenant, une seule fois, et son commentaire (1 à 2 000 caractères) ; au plus
 * {@value Retour#CELLULES_MAX} cellules, refusées avant toute lecture. Toutes les erreurs sont rendues ensemble, par champ
 * ({@code commentaires[i].jour}, {@code commentaires[i].typeRepasId}, {@code commentaires[i].commentaire}).
 */
public final class RetourValidation {

    public static final String TYPE_REPAS_INCONNU = "menu.retour.type-repas-inconnu";
    public static final String CELLULE_EN_DOUBLE = "menu.retour.cellule-en-double";

    private final ReferencesMenu references;

    public RetourValidation(ReferencesMenu references) {
        this.references = references;
    }

    /**
     * Refuse un retour de plus de {@value Retour#CELLULES_MAX} cellules, avant toute lecture du cycle ou des référentiels (API4).
     *
     * @throws ValidationEchouee sur le champ {@code commentaires}
     */
    public static void borner(DeciderCycleCommande.Decision decision) {
        if (decision.cellules().size() > Retour.CELLULES_MAX) {
            throw ValidationEchouee.surLeChamp("commentaires", Retour.TROP_DE_CELLULES);
        }
    }

    /** @throws ValidationEchouee avec toutes les erreurs de champ */
    public Retour valider(CycleMenus cycle, DeciderCycleCommande.Decision decision) {
        borner(decision);
        List<DeciderCycleCommande.CelluleSaisie> saisies = decision.cellules();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<String> general = decision.commentaire().filter(texte -> !texte.isBlank() || saisies.isEmpty());
        Optional<Optional<Commentaire>> commentaire = erreurs.champ(() -> general.map(Commentaire::new));
        Set<UUID> types = saisies.isEmpty() ? Set.of() : references.enVigueur(cycle.locataire(), ReferencesMenu.Usage.TYPES_REPAS);
        Map<RepasDuCycle, Commentaire> cellules = new HashMap<>();
        for (int rang = 0; rang < saisies.size(); rang++) {
            cellule(cycle, saisies.get(rang), new Lecture(rang, types, erreurs))
                    .ifPresent(lue -> ajouter(cellules, lue, erreurs));
        }
        boolean cellulesValides = cellules.size() == saisies.size();
        Optional<Retour> retour = commentaire.filter(lu -> cellulesValides).flatMap(lu -> erreurs.champ(() -> new Retour(lu, cellules)));
        erreurs.verifier();
        return retour.orElseThrow();
    }

    /** Rang de la cellule saisie, types de repas en vigueur et erreurs collectées. */
    private record Lecture(int rang, Set<UUID> types, ErreursValidation erreurs) {

        String champ(String nom) {
            return "commentaires[" + rang + "]." + nom;
        }
    }

    /** Cellule validée et son rang (pour nommer un doublon). */
    private record CelluleLue(int rang, RepasDuCycle repas, Commentaire commentaire) {
    }

    private static Optional<CelluleLue> cellule(CycleMenus cycle, DeciderCycleCommande.CelluleSaisie saisie, Lecture lecture) {
        boolean valide = true;
        if (saisie.jour() == null || !cycle.contientLeJour(saisie.jour())) {
            lecture.erreurs().ajouter(lecture.champ("jour"), CycleMenus.CELLULE_HORS_CYCLE);
            valide = false;
        }
        if (saisie.typeRepasId() == null || !lecture.types().contains(saisie.typeRepasId())) {
            lecture.erreurs().ajouter(lecture.champ("typeRepasId"), TYPE_REPAS_INCONNU);
            valide = false;
        }
        Optional<Commentaire> commentaire = Optional.empty();
        try {
            commentaire = Optional.of(new Commentaire(saisie.commentaire()));
        } catch (ValidationEchouee invalide) {
            invalide.erreurs().forEach(erreur -> lecture.erreurs().ajouter(lecture.champ("commentaire"), erreur.code()));
        }
        if (!valide || commentaire.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new CelluleLue(lecture.rang(), new RepasDuCycle(saisie.jour(), new TypeRepasId(saisie.typeRepasId())),
                commentaire.get()));
    }

    private static void ajouter(Map<RepasDuCycle, Commentaire> cellules, CelluleLue lue, ErreursValidation erreurs) {
        if (cellules.putIfAbsent(lue.repas(), lue.commentaire()) != null) {
            erreurs.ajouter("commentaires[" + lue.rang() + "]", CELLULE_EN_DOUBLE);
        }
    }
}
