package ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.RemplacerParametresTarificationCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ParametresTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ParametresTarificationRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;

/**
 * Remplace le seuil de variation du tenant sur la version lue (VF-03, CA-8 ; ADR 0040) ; le remplacement est consigné au journal
 * de configuration.
 */
public class RemplacerParametresTarificationGestionnaire {

    private final ParametresTarificationRepository parametres;
    private final PorteeTarification portee;
    private final Horloge horloge;

    public RemplacerParametresTarificationGestionnaire(ParametresTarificationRepository parametres, PorteeTarification portee,
                                                       Horloge horloge) {
        this.parametres = parametres;
        this.portee = portee;
        this.horloge = horloge;
    }

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur {@code seuilVariation} */
    @ModificationConfiguration(domaine = "tarification.parametres.remplacer")
    public VersionEnregistreeVue traiter(RemplacerParametresTarificationCommande commande) {
        portee.exiger(PermissionTarification.ECRIRE);
        SeuilVariation seuil = new SeuilVariation(commande.seuilVariation().orElse(0));
        ParametresTarification courants = parametres.charger(commande.locataire())
                .orElseGet(() -> ParametresTarification.parDefaut(commande.locataire()));
        ParametresTarification remplaces = courants.remplacer(seuil, new Modification(commande.versionLue(), commande.auteur(),
                horloge.maintenant()));
        parametres.enregistrer(remplaces, commande.versionLue());
        return new VersionEnregistreeVue(remplaces.revision().version().numero());
    }
}
