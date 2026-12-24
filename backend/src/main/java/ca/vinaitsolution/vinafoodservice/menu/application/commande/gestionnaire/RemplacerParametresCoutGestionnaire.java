package ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.RemplacerParametresCoutCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ParametresCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ParametrageHorsPortee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ParametresCoutRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

/**
 * Remplace la stratégie du coût par convive du tenant sur la version lue (VF-89 ; ADR 0005, 0040, 0204) ; consigné au journal de
 * configuration. La stratégie vaut pour tous les sites : il faut configurer sur tout le tenant.
 */
public class RemplacerParametresCoutGestionnaire {

    public static final String STRATEGIE_INCONNUE = "menu.parametres-cout.strategie-inconnue";

    private final ParametresCoutRepository parametres;
    private final RegistreCoutConvive registre;
    private final Services services;

    /** Services techniques injectés. */
    public record Services(PorteeUtilisateur portee, Horloge horloge) {
    }

    public RemplacerParametresCoutGestionnaire(ParametresCoutRepository parametres, RegistreCoutConvive registre, Services services) {
        this.parametres = parametres;
        this.registre = registre;
        this.services = services;
    }

    /**
     * @throws ParametrageHorsPortee si {@code menu.configurer} ne vaut pas sur tout le tenant
     * @throws ValidationEchouee     sur {@code strategie} si le logiciel n'offre pas cette stratégie
     */
    @ModificationConfiguration(domaine = "menu.parametres-cout.remplacer")
    public VersionEnregistreeVue traiter(RemplacerParametresCoutCommande commande) {
        if (services.portee().installationsAutorisees(PermissionMenu.CONFIGURER.code()).isPresent()) {
            throw new ParametrageHorsPortee();
        }
        if (commande.strategie() == null || registre.strategie(commande.strategie()).isEmpty()) {
            throw ValidationEchouee.surLeChamp("strategie", STRATEGIE_INCONNUE);
        }
        ParametresCoutConvive remplaces = parametres.charger(commande.locataire())
                .orElseGet(() -> ParametresCoutConvive.parDefaut(commande.locataire()))
                .remplacer(commande.strategie(), new Modification(commande.versionLue(), commande.auteur(), services.horloge().maintenant()));
        parametres.enregistrer(remplaces, commande.versionLue());
        return new VersionEnregistreeVue(remplaces.revision().version().numero());
    }
}
