package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireHotesAutorisesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.HotesAutorisesVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ListeHotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ListeHotesAutorisesRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.Optional;

/** Hôtes autorisés du tenant, triés, et leur version (0 : jamais définis) ; lecture sur tout le tenant. */
public class LireHotesAutorisesGestionnaire {

    private final ListeHotesAutorisesRepository hotes;
    private final PorteeEchanges portee;

    public LireHotesAutorisesGestionnaire(ListeHotesAutorisesRepository hotes, PorteeEchanges portee) {
        this.hotes = hotes;
        this.portee = portee;
    }

    public Optional<HotesAutorisesVue> traiter(LireHotesAutorisesRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        ListeHotesAutorises liste = hotes.charger(requete.locataire());
        return Optional.of(new HotesAutorisesVue(liste.hotes().motifs().stream().sorted().toList(), liste.revision().version().numero()));
    }
}
