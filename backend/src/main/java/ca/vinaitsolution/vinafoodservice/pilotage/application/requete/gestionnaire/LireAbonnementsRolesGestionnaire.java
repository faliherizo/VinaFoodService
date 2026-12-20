package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.RemplacerAbonnementsRoleGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AbonnementsRolesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AbonnementsRolesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.RoleAbonneVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.AbonnementAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AbonnementsAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Abonne;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Rôles du tenant avec leurs cibles d'abonnement aux alertes, et les sites du tenant (VF-50). */
public class LireAbonnementsRolesGestionnaire {

    private final RemplacerAbonnementsRoleGestionnaire.References references;
    private final AbonnementsAlertesRepository abonnements;

    public LireAbonnementsRolesGestionnaire(RemplacerAbonnementsRoleGestionnaire.References references,
                                            AbonnementsAlertesRepository abonnements) {
        this.references = Objects.requireNonNull(references, "references");
        this.abonnements = Objects.requireNonNull(abonnements, "abonnements");
    }

    @LectureComposeeBornee(borne = "≤ 200 rôles ; ≤ 200 sites ; ≤ 10 000 cibles lues")
    public AbonnementsRolesVue traiter(AbonnementsRolesRequete requete) {
        Map<Abonne, AbonnementAlertes> parAbonne = abonnements.tous(requete.locataire()).stream()
                .collect(Collectors.toMap(AbonnementAlertes::abonne, Function.identity()));
        List<RoleAbonneVue> roles = references.abonnes().roles(requete.locataire()).stream().map(role -> new RoleAbonneVue(role,
                parAbonne.getOrDefault(Abonne.role(role.id()), AbonnementAlertes.aucun(requete.locataire(), Abonne.role(role.id())))
                        .cibles())).toList();
        return new AbonnementsRolesVue(roles, references.sites().sites(requete.locataire()));
    }
}
