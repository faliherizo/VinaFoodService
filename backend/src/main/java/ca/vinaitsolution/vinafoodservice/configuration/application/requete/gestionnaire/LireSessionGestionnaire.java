package ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.configuration.application.port.PermissionsCourantes;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.LireSessionRequete;
import ca.vinaitsolution.vinafoodservice.configuration.application.service.CompositionDuProfil;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.SessionVue;

import java.util.Optional;
import java.util.Set;

/**
 * Session de l'utilisateur (MT-06 a, règles 1 et 4) : ses permissions et les indicateurs retenus qu'elles autorisent, ceux de la
 * composition de son profil (VF-52).
 */
public class LireSessionGestionnaire {

    private final CompositionDuProfil compositions;
    private final PermissionsCourantes courantes;

    public LireSessionGestionnaire(CompositionDuProfil compositions, PermissionsCourantes courantes) {
        this.compositions = compositions;
        this.courantes = courantes;
    }

    public Optional<SessionVue> traiter(LireSessionRequete requete) {
        Set<String> permissions = courantes.permissions();
        return Optional.of(new SessionVue(courantes.sujet(), permissions.stream().sorted().toList(),
                compositions.de(requete.locataire(), new Acteur(courantes.sujet())).indicateurs().stream()
                        .filter(indicateur -> permissions.contains(indicateur.permission())).map(Enum::name).toList()));
    }
}
