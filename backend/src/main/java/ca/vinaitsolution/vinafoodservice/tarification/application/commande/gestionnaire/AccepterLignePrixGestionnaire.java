package ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.AccepterLignePrixCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ListePrixRepository;

import java.util.Optional;

/** Accepte une ligne en quarantaine (VF-03, CA-7) : son prix s'ajoute ; l'examinateur et l'instant sont retenus. */
public class AccepterLignePrixGestionnaire extends ExamenLignePrixGestionnaire {

    public AccepterLignePrixGestionnaire(ListePrixRepository listes, PorteeTarification portee, Horloge horloge) {
        super(listes, portee, horloge);
    }

    public VersionEnregistreeVue traiter(AccepterLignePrixCommande commande) {
        return examiner(new LigneVisee(commande.locataire(), commande.liste(), commande.numero()), Optional.empty(),
                commande.versionLue(), commande.auteur());
    }
}
