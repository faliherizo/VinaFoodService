package ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.RejeterLignePrixCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ListePrixRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.MotifRejet;

import java.util.Optional;

/** Rejette une ligne en quarantaine avec un motif (VF-03, CA-7) : aucun prix ne s'ajoute. */
public class RejeterLignePrixGestionnaire extends ExamenLignePrixGestionnaire {

    public RejeterLignePrixGestionnaire(ListePrixRepository listes, PorteeTarification portee, Horloge horloge) {
        super(listes, portee, horloge);
    }

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur {@code motif} */
    public VersionEnregistreeVue traiter(RejeterLignePrixCommande commande) {
        MotifRejet motif = new MotifRejet(commande.motif());
        return examiner(new LigneVisee(commande.locataire(), commande.liste(), commande.numero()), Optional.of(motif),
                commande.versionLue(), commande.auteur());
    }
}
