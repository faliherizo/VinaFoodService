package ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.FixerPlafondCourrielsCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.ParametresAlertesHorsPortee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.CanauxCourrielAvisRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PermissionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PlafondCourrielsAvis;

import java.util.Objects;

/**
 * Plafond quotidien des courriels d'avis par personne (VF-59, ADR 0186) : réservé à qui configure les alertes sur tout le tenant ;
 * consigné au journal de configuration.
 */
public class FixerPlafondCourrielsGestionnaire {

    private final CanauxCourrielAvisRepository canaux;
    private final PorteeUtilisateur portee;
    private final Horloge horloge;

    public FixerPlafondCourrielsGestionnaire(CanauxCourrielAvisRepository canaux, PorteeUtilisateur portee, Horloge horloge) {
        this.canaux = Objects.requireNonNull(canaux, "canaux");
        this.portee = Objects.requireNonNull(portee, "portee");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /**
     * @throws ParametresAlertesHorsPortee si {@code pilotage.alertes.configurer} ne vaut pas sur tout le tenant
     * @throws ValidationEchouee           sur un plafond absent ou hors des bornes
     */
    @ModificationConfiguration(domaine = "pilotage.alertes.courriels")
    public void traiter(FixerPlafondCourrielsCommande commande) {
        if (portee.installationsAutorisees(PermissionPilotage.CONFIGURER_ALERTES.code()).isPresent()) {
            throw new ParametresAlertesHorsPortee();
        }
        if (commande.plafondQuotidien() == null) {
            throw ValidationEchouee.surLeChamp(PlafondCourrielsAvis.CHAMP, PlafondCourrielsAvis.HORS_BORNES);
        }
        canaux.fixerPlafond(commande.locataire(), new PlafondCourrielsAvis(commande.plafondQuotidien()), commande.auteur(),
                horloge.maintenant());
    }
}
