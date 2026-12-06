package ca.vinaitsolution.vinafoodservice.menu.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.SimulerRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.SimulerRequete.Mets;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.SimulerRequete.Repas;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.SimulerRequete.Valeur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ModeVariation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RemplacementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPart;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPresences;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariationPrix;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Validation des variations saisies d'un scénario aux frontières (VF-20, OWASP A03, A04) : nature connue, champs exigés par la
 * nature, bornes du domaine ; toutes les erreurs sont rapportées en une fois, chacune nommant {@code variations[rang].champ}.
 */
public final class VariationsValidation {

    public static final String NATURE_INCONNUE = "menu.simulation.nature-inconnue";
    public static final String CHAMP_EXIGE = "menu.simulation.champ-exige";
    public static final String REPAS_INCOMPLET = "menu.simulation.repas-incomplet";
    public static final String MODE_INCONNU = "menu.simulation.mode-inconnu";

    private VariationsValidation() {
    }

    /** @throws ValidationEchouee nommant chaque champ en défaut, ou {@code variations} au-delà du nombre admis */
    public static Variations valider(List<SimulerRequete.Variation> saisies) {
        if (saisies.size() > Variations.MAXIMUM) {
            throw ValidationEchouee.surLeChamp("variations", Variations.TROP_NOMBREUSES);
        }
        List<Variation> variations = new ArrayList<>();
        List<ErreurChamp> erreurs = new ArrayList<>();
        for (int rang = 0; rang < saisies.size(); rang++) {
            String prefixe = "variations[" + rang + "].";
            try {
                variations.add(variation(saisies.get(rang)));
            } catch (ValidationEchouee echec) {
                echec.erreurs().forEach(erreur -> erreurs.add(new ErreurChamp(prefixe + erreur.champ(), erreur.code())));
            }
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        return new Variations(variations);
    }

    private static Variation variation(SimulerRequete.Variation saisie) {
        String nature = Optional.ofNullable(saisie.nature()).orElse("");
        return switch (nature) {
            case RemplacementMets.NATURE -> remplacement(saisie);
            case VariationPresences.NATURE -> new VariationPresences(mode(valeur(saisie)), exiger(valeur(saisie).valeur(), "valeur"),
                    Optional.ofNullable(valeur(saisie).contingentId()));
            case VariationPrix.NATURE -> new VariationPrix(exiger(valeur(saisie).denreeId(), "denreeId"),
                    exiger(valeur(saisie).valeur(), "valeur"));
            case VariationPart.NATURE -> new VariationPart(new RecetteId(exiger(mets(saisie).metsId(), "metsId")),
                    exiger(valeur(saisie).valeur(), "valeur"));
            default -> throw ValidationEchouee.surLeChamp("nature", NATURE_INCONNUE);
        };
    }

    private static RemplacementMets remplacement(SimulerRequete.Variation saisie) {
        Repas repas = Optional.ofNullable(saisie.repas()).orElse(new Repas(null, null));
        if (repas.jour() == null != (repas.typeRepasId() == null)) {
            throw ValidationEchouee.surLeChamp(repas.jour() == null ? "jour" : "typeRepasId", REPAS_INCOMPLET);
        }
        Optional<RepasDuCycle> vise = repas.jour() == null ? Optional.empty()
                : Optional.of(new RepasDuCycle(repas.jour(), new TypeRepasId(repas.typeRepasId())));
        return new RemplacementMets(vise, new RecetteId(exiger(mets(saisie).remplaceId(), "remplaceId")),
                new RecetteId(exiger(mets(saisie).proposeId(), "proposeId")));
    }

    private static ModeVariation mode(Valeur valeur) {
        String mode = Optional.ofNullable(valeur.mode()).orElse("");
        return Arrays.stream(ModeVariation.values()).filter(connu -> connu.name().equals(mode)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("mode", MODE_INCONNU));
    }

    private static Mets mets(SimulerRequete.Variation saisie) {
        return Optional.ofNullable(saisie.mets()).orElse(new Mets(null, null, null));
    }

    private static Valeur valeur(SimulerRequete.Variation saisie) {
        return Optional.ofNullable(saisie.valeur()).orElse(new Valeur(null, null, null, null));
    }

    private static <T> T exiger(T valeur, String champ) {
        if (valeur == null) {
            throw ValidationEchouee.surLeChamp(champ, CHAMP_EXIGE);
        }
        return valeur;
    }
}
