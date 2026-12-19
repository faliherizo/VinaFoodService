package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ImputationsEnEchecLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerImputationsEnEchecRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ImputationEnEchecVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatReprise;

import java.util.Arrays;
import java.util.Optional;

/** File de reprise des imputations (VF-41) : un état inconnu nomme le champ en erreur (400). */
public class ListerImputationsEnEchecGestionnaire {

    public static final String ETAT_INVALIDE = "finance.imputation.etat-invalide";

    private final ImputationsEnEchecLecture lecture;

    public ListerImputationsEnEchecGestionnaire(ImputationsEnEchecLecture lecture) {
        this.lecture = lecture;
    }

    public Page<ImputationEnEchecVue> traiter(ListerImputationsEnEchecRequete requete) {
        return lecture.imputations(requete.locataire(), etat(requete.etat()), requete.pagination());
    }

    private static Optional<EtatReprise> etat(Optional<String> saisie) {
        return saisie.map(texte -> Arrays.stream(EtatReprise.values()).filter(etat -> etat.name().equals(texte)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("etat", ETAT_INVALIDE)));
    }
}
