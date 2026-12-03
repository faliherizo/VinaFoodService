package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerCorrespondanceCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CorrespondanceIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CorrespondanceGroupeRepository;

/** Le groupe ne donne plus ce rôle : retiré à la connexion suivante de chaque membre (EF-31). Journalisé (MT-05). */
public class RetirerCorrespondanceGestionnaire {

    private final CorrespondanceGroupeRepository correspondances;

    public RetirerCorrespondanceGestionnaire(CorrespondanceGroupeRepository correspondances) {
        this.correspondances = correspondances;
    }

    @ModificationConfiguration(domaine = "identite.correspondance-groupe.retirer", objet = "id")
    public void traiter(RetirerCorrespondanceCommande commande) {
        if (!correspondances.retirer(commande.locataire(), commande.id())) {
            throw new CorrespondanceIntrouvable();
        }
    }
}
