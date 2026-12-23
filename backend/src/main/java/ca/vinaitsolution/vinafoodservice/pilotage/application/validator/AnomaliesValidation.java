package ca.vinaitsolution.vinafoodservice.pilotage.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomaliesFiltreesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Optional;

/**
 * Filtres et décisions saisis des anomalies (EF-63) : des valeurs des énumérations du logiciel, sinon 400 sur le champ ; premier
 * jour examiné entre {@value #JOURS_MAX} jours en arrière et aujourd'hui (14 derniers jours par défaut).
 */
public final class AnomaliesValidation {

    public static final String TYPE_INVALIDE = "pilotage.anomalies.type-invalide";
    public static final String ETAT_INVALIDE = "pilotage.anomalie.decision-invalide";
    public static final String DEPUIS_INVALIDE = "pilotage.anomalies.depuis-invalide";
    /** Jours examinables au plus, aujourd'hui compris (borne de lecture des ports publiés). */
    public static final int JOURS_MAX = 31;
    public static final int JOURS_PAR_DEFAUT = 14;

    private AnomaliesValidation() {
    }

    /** @throws ValidationEchouee si le type n'est pas un type d'anomalie du logiciel */
    public static TypeAnomalie type(String champ, String saisi) {
        return TypeAnomalie.parNom(saisi).orElseThrow(() -> ValidationEchouee.surLeChamp(champ, TYPE_INVALIDE));
    }

    /** @throws ValidationEchouee si l'état est inconnu */
    public static EtatAnomalie etat(String champ, String saisi) {
        return Arrays.stream(EtatAnomalie.values()).filter(etat -> etat.name().equals(saisi)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp(champ, ETAT_INVALIDE));
    }

    /** Premier jour le plus ancien qu'une lecture examine, aujourd'hui compris. */
    public static LocalDate plusAncien(LocalDate aujourdhui) {
        return aujourdhui.minusDays(JOURS_MAX - 1L);
    }

    /** @throws ValidationEchouee si le premier jour est dans le futur ou plus ancien que la borne */
    public static LocalDate depuis(Optional<LocalDate> saisi, LocalDate aujourdhui) {
        LocalDate depuis = saisi.orElse(aujourdhui.minusDays(JOURS_PAR_DEFAUT - 1L));
        if (depuis.isAfter(aujourdhui) || depuis.isBefore(plusAncien(aujourdhui))) {
            throw ValidationEchouee.surLeChamp("depuis", DEPUIS_INVALIDE);
        }
        return depuis;
    }

    /**
     * Critères validés des filtres de la liste et de l'export des anomalies (VF-83) : type, état et premier jour examiné.
     *
     * @throws ValidationEchouee sur un type, un état ou un premier jour invalide
     */
    public static AnomaliesFiltreesVue.Criteres criteres(AnomaliesRequete.Filtres filtres, LocalDate aujourdhui) {
        return new AnomaliesFiltreesVue.Criteres(filtres.site(), filtres.type().map(saisi -> type("type", saisi)),
                filtres.etat().map(saisi -> etat("etat", saisi)), depuis(filtres.depuis(), aujourdhui));
    }
}
