package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ResoudrePermissionsRequete;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Permissions effectives (MT-07, règle 4) : rôles attribués à l'utilisateur actif ; l'administrateur initial du tenant
 * (MT-01) reçoit en plus l'administration des accès, et elle seule — jamais d'accès clinique implicite.
 */
public class ResoudrePermissionsGestionnaire {

    public static final String LIRE = "identite.lire";
    public static final String ADMINISTRER = "identite.administrer";

    private final AccesLecture lecture;
    private final RegistreLocataires registre;

    public ResoudrePermissionsGestionnaire(AccesLecture lecture, RegistreLocataires registre) {
        this.lecture = lecture;
        this.registre = registre;
    }

    public Optional<PermissionsEffectivesVue> traiter(ResoudrePermissionsRequete requete) {
        Optional<PermissionsEffectivesVue> attribuees = lecture.permissionsDe(requete.locataire(), requete.sujet());
        if (!registre.estAdministrateurInitial(requete.locataire(), requete.sujet())) {
            return attribuees;
        }
        PermissionsEffectivesVue base = attribuees.orElseGet(PermissionsEffectivesVue::aucune);
        Set<String> toutLeTenant = new HashSet<>(base.toutLeTenant());
        toutLeTenant.addAll(Set.of(LIRE, ADMINISTRER));
        return Optional.of(new PermissionsEffectivesVue(toutLeTenant, base.parInstallation()));
    }
}
