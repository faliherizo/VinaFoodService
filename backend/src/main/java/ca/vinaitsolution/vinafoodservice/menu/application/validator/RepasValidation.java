package ca.vinaitsolution.vinafoodservice.menu.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.ComposerRepasCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariantesRepas;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Valide les choix saisis d'un repas (VF-08, CA-13) : jour du cycle, type de repas en vigueur, mets actifs du bottin, distincts et
 * au plus 8, variantes servies (VF-89), motif ; toutes les erreurs sont rendues ensemble, par champ ({@code choix[i]} pour un mets
 * inconnu).
 */
public final class RepasValidation {

    public static final String TYPE_REPAS_INCONNU = "menu.repas.type-repas-inconnu";
    public static final String METS_INCONNU = "menu.repas.mets-inconnu";

    private final ReferencesMenu references;
    private final MetsMenu mets;
    private final VariantesValidation variantes;

    public RepasValidation(ReferencesMenu references, MetsMenu mets, VariantesValidation variantes) {
        this.references = references;
        this.mets = mets;
        this.variantes = variantes;
    }

    /** @throws ValidationEchouee avec toutes les erreurs de champ */
    public RepasValidee valider(CycleMenus cycle, ComposerRepasCommande commande) {
        ComposerRepasCommande.Repas saisi = commande.repas();
        ErreursValidation erreurs = new ErreursValidation();
        if (!cycle.contientLeJour(saisi.jour())) {
            erreurs.ajouter("jour", CycleMenus.JOUR_HORS_CYCLE);
        }
        if (saisi.typeRepasId() == null
                || !references.enVigueur(cycle.locataire(), ReferencesMenu.Usage.TYPES_REPAS).contains(saisi.typeRepasId())) {
            erreurs.ajouter("typeRepasId", TYPE_REPAS_INCONNU);
        }
        Optional<ChoixRepas> choix = choix(cycle.locataire(), saisi.choix(), erreurs);
        VariantesRepas servies = choix.isPresent() ? variantes.valider(cycle.locataire(), saisi.choix(), saisi.variantes(), erreurs)
                : VariantesRepas.AUCUNE;
        Optional<Optional<Motif>> motif = erreurs.champ(() -> Motif.facultatif(commande.motif()));
        erreurs.verifier();
        return new RepasValidee(new RepasDuCycle(saisi.jour(), new TypeRepasId(saisi.typeRepasId())), choix.orElseThrow(), servies,
                motif.orElseThrow());
    }

    /** Choix saisis : un choix absent est un mets inconnu à son rang ({@code choix[i]}), jamais une erreur interne. */
    private Optional<ChoixRepas> choix(LocataireId locataire, List<UUID> saisis, ErreursValidation erreurs) {
        List<Integer> absents = IntStream.range(0, saisis.size()).filter(rang -> saisis.get(rang) == null).boxed().toList();
        if (!absents.isEmpty()) {
            absents.forEach(rang -> erreurs.ajouter("choix[" + rang + "]", METS_INCONNU));
            return Optional.empty();
        }
        List<RecetteId> choisis = saisis.stream().map(RecetteId::new).toList();
        Optional<ChoixRepas> choix = erreurs.champ(() -> new ChoixRepas(choisis));
        choix.ifPresent(retenus -> verifierActifs(locataire, choisis, erreurs));
        return choix;
    }

    private void verifierActifs(LocataireId locataire, List<RecetteId> choisis, ErreursValidation erreurs) {
        if (choisis.isEmpty()) {
            return;
        }
        Map<RecetteId, ?> actifs = mets.actifs(locataire, Set.copyOf(choisis));
        IntStream.range(0, choisis.size()).filter(rang -> !actifs.containsKey(choisis.get(rang)))
                .forEach(rang -> erreurs.ajouter("choix[" + rang + "]", METS_INCONNU));
    }
}
