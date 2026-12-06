package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.DefinirHotesAutorisesCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ListeHotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ListeHotesAutorisesRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.HotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.HashSet;

/**
 * Remplace les hôtes que les connecteurs du tenant peuvent appeler (SSRF, ADR 0157) : fonction administrative sur tout le tenant, sur la
 * version lue. Retirer un hôte n'efface aucun connecteur : ses appels sont refusés au prochain échange. Consigné au journal de
 * configuration.
 */
public class DefinirHotesAutorisesGestionnaire {

    private final ListeHotesAutorisesRepository hotes;
    private final PorteeEchanges portee;
    private final Horloge horloge;

    public DefinirHotesAutorisesGestionnaire(ListeHotesAutorisesRepository hotes, PorteeEchanges portee, Horloge horloge) {
        this.hotes = hotes;
        this.portee = portee;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "integration.hotes.definir")
    public VersionEnregistreeVue traiter(DefinirHotesAutorisesCommande commande) {
        portee.exigerToutLeTenant(PermissionIntegration.CONNECTER);
        HotesAutorises nouveaux = new HotesAutorises(new HashSet<>(commande.hotes()));
        ListeHotesAutorises liste = hotes.charger(commande.locataire()).remplacer(nouveaux, new Modification(commande.versionLue(),
                commande.auteur(), horloge.maintenant()));
        hotes.enregistrer(liste, commande.versionLue());
        return new VersionEnregistreeVue(liste.revision().version().numero());
    }
}
