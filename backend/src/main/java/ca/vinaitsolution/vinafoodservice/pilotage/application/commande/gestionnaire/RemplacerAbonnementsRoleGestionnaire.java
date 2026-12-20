package ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerAbonnementsRoleCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AbonnesAlertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SitesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.AbonnementsValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.AbonnementAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.ParametresAlertesHorsPortee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RoleAbonneIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AbonnementsAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Abonne;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.CibleAbonnement;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PermissionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Remplace l'abonnement d'un rôle du tenant aux alertes (VF-50, ADR 0178) : réservé à qui configure les alertes sur tout le tenant ;
 * toute cible nomme un site du tenant ou tous les sites ; chaque membre ne sera avisé que de ce qu'il lit lui-même. Consigné au
 * journal de configuration.
 */
public class RemplacerAbonnementsRoleGestionnaire {

    /** Rôles et sites du tenant. */
    public record References(AbonnesAlertesPilotage abonnes, SitesPilotage sites) {

        public References {
            Objects.requireNonNull(abonnes, "abonnes");
            Objects.requireNonNull(sites, "sites");
        }
    }

    private final References references;
    private final AbonnementsAlertesRepository abonnements;
    private final PorteeUtilisateur portee;
    private final Horloge horloge;

    public RemplacerAbonnementsRoleGestionnaire(References references, AbonnementsAlertesRepository abonnements, PorteeUtilisateur portee,
                                                Horloge horloge) {
        this.references = Objects.requireNonNull(references, "references");
        this.abonnements = Objects.requireNonNull(abonnements, "abonnements");
        this.portee = Objects.requireNonNull(portee, "portee");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /**
     * @throws ParametresAlertesHorsPortee si {@code pilotage.alertes.configurer} ne vaut pas sur tout le tenant
     * @throws RoleAbonneIntrouvable       si le rôle est inconnu ou d'un autre tenant
     * @throws ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable si un site n'est pas du tenant
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee           par cible
     */
    @ModificationConfiguration(domaine = "pilotage.alertes.abonnements", objet = "role")
    public void traiter(RemplacerAbonnementsRoleCommande commande) {
        if (portee.installationsAutorisees(PermissionPilotage.CONFIGURER_ALERTES.code()).isPresent()) {
            throw new ParametresAlertesHorsPortee();
        }
        if (references.abonnes().roles(commande.locataire()).stream().noneMatch(role -> role.id().equals(commande.role()))) {
            throw new RoleAbonneIntrouvable();
        }
        Set<TypeAlerte> tous = EnumSet.allOf(TypeAlerte.class);
        AbonnementsValidation.Admis admis = new AbonnementsValidation.Admis(references.sites().sites(commande.locataire()).stream()
                .collect(Collectors.toMap(SitePilotageVue::id, site -> tous)), tous);
        List<CibleAbonnement> cibles = AbonnementsValidation.cibles(commande.cibles(), admis);
        abonnements.remplacer(new AbonnementAlertes(commande.locataire(), Abonne.role(commande.role()), cibles), commande.auteur(),
                horloge.maintenant());
    }
}
