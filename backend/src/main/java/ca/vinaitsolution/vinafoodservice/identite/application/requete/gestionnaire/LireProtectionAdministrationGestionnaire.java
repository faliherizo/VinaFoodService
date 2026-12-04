package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.identite.application.port.FederationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireProtectionAdministrationRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ProtectionAdministrationVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PreuveSecondFacteur;

import java.util.Optional;

/** Protection de l'administration du tenant ; celle par défaut (non exigée, preuve {@code mfa}) s'il n'en a pas défini. */
public class LireProtectionAdministrationGestionnaire {

    private final FederationLecture lecture;

    public LireProtectionAdministrationGestionnaire(FederationLecture lecture) {
        this.lecture = lecture;
    }

    public Optional<ProtectionAdministrationVue> traiter(LireProtectionAdministrationRequete requete) {
        return Optional.of(lecture.protection(requete.locataire())
                .orElseGet(() -> new ProtectionAdministrationVue(false, PreuveSecondFacteur.PAR_DEFAUT.valeur())));
    }
}
