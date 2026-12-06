package ca.vinaitsolution.vinafoodservice.pilotage.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerParametresAnomaliesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/** Réglages de la détection saisis (EF-63), contrôlés aux frontières : chaque erreur nomme son rang ({@code reglages[1].seuil}). */
public final class ParametresAnomaliesValidation {

    public static final String ACTIF_REQUIS = "pilotage.anomalies.actif-requis";

    private ParametresAnomaliesValidation() {
    }

    public static List<ReglageAnomalie> reglages(List<RemplacerParametresAnomaliesCommande.ReglageSaisi> saisis, ErreursValidation erreurs) {
        return IntStream.range(0, saisis.size()).mapToObj(rang -> erreurs.champ(() -> prefixer("reglages[" + rang + "].",
                saisis.get(rang)))).flatMap(Optional::stream).toList();
    }

    private static ReglageAnomalie prefixer(String prefixe, RemplacerParametresAnomaliesCommande.ReglageSaisi saisi) {
        try {
            return reglage(saisi);
        } catch (ValidationEchouee echec) {
            throw new ValidationEchouee(echec.erreurs().stream().map(erreur -> new ErreurChamp(prefixe + erreur.champ(), erreur.code()))
                    .toList());
        }
    }

    private static ReglageAnomalie reglage(RemplacerParametresAnomaliesCommande.ReglageSaisi saisi) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<TypeAnomalie> connu = erreurs.champ(() -> AnomaliesValidation.type("type", saisi.type().orElse("")));
        if (saisi.actif().isEmpty()) {
            erreurs.ajouter("actif", ACTIF_REQUIS);
        }
        if (saisi.seuil().isEmpty()) {
            erreurs.ajouter("seuil", ReglageAnomalie.SEUIL_INVALIDE);
        }
        if (saisi.fenetre().isEmpty()) {
            erreurs.ajouter("fenetre", ReglageAnomalie.FENETRE_INVALIDE);
        }
        erreurs.verifier();
        return new ReglageAnomalie(connu.orElseThrow(), saisi.actif().orElseThrow(), saisi.seuil().orElseThrow(),
                saisi.fenetre().orElseThrow());
    }
}
