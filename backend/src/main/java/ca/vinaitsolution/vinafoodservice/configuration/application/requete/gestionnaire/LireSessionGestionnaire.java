package ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.configuration.application.port.PermissionsCourantes;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.LireSessionRequete;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.SessionVue;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.TableauDeBord;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.TableauDeBordRepository;

import java.util.Optional;
import java.util.Set;

/** Session de l'utilisateur (MT-06 a, règles 1 et 4) : ses permissions et les indicateurs retenus qu'elles autorisent. */
public class LireSessionGestionnaire {

    private final TableauDeBordRepository tableaux;
    private final PermissionsCourantes courantes;

    public LireSessionGestionnaire(TableauDeBordRepository tableaux, PermissionsCourantes courantes) {
        this.tableaux = tableaux;
        this.courantes = courantes;
    }

    public Optional<SessionVue> traiter(LireSessionRequete requete) {
        Set<String> permissions = courantes.permissions();
        TableauDeBord tableau = tableaux.charger(requete.locataire()).orElseGet(() -> TableauDeBord.parDefaut(requete.locataire()));
        return Optional.of(new SessionVue(courantes.sujet(), permissions.stream().sorted().toList(),
                tableau.visibles(permissions).stream().map(Enum::name).toList()));
    }
}
