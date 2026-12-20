package ca.vinaitsolution.vinafoodservice.configuration.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.TableauDeBord;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.IndicateurTableau;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/**
 * Indicateurs d'une composition (MT-06 a, VF-52) : connus du code, 1 à {@value TableauDeBord#MAXIMUM}, sans doublon. La première
 * règle violée est rapportée sur le champ {@code indicateurs}.
 */
public final class IndicateursValidation {

    public static final String INDICATEUR_INCONNU = "configuration.tableau.indicateur-inconnu";
    public static final String NOMBRE_INVALIDE = "configuration.tableau.nombre-invalide";
    public static final String EN_DOUBLE = "configuration.tableau.indicateur-en-double";
    static final String CHAMP = "indicateurs";

    private IndicateursValidation() {
    }

    /** Les indicateurs demandés, ou vide après avoir ajouté l'erreur à {@code erreurs}. */
    public static Optional<List<IndicateurTableau>> indicateurs(List<String> noms, List<ErreurChamp> erreurs) {
        Optional<String> code = refus(noms);
        code.ifPresent(refus -> erreurs.add(new ErreurChamp(CHAMP, refus)));
        return code.isPresent() ? Optional.empty()
                : Optional.of(noms.stream().map(nom -> IndicateurTableau.parNom(nom).orElseThrow()).toList());
    }

    private static Optional<String> refus(List<String> noms) {
        if (noms.stream().anyMatch(nom -> IndicateurTableau.parNom(nom).isEmpty())) {
            return Optional.of(INDICATEUR_INCONNU);
        }
        if (noms.isEmpty() || noms.size() > TableauDeBord.MAXIMUM) {
            return Optional.of(NOMBRE_INVALIDE);
        }
        return new HashSet<>(noms).size() == noms.size() ? Optional.empty() : Optional.of(EN_DOUBLE);
    }
}
