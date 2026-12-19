package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RelancerImputationCommande;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ImputationEnEchec;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ImputationEnEchecIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ImputationsEnEchecRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ImputationEnEchecId;

/**
 * Relance une imputation abandonnée (VF-41, ADR 0169) : remise en attente, essai au prochain passage. Inconnue ou d'un autre tenant :
 * 404 ; en attente ou déjà reprise : 409.
 */
public class RelancerImputationGestionnaire {

    private final ImputationsEnEchecRepository file;
    private final Horloge horloge;

    public RelancerImputationGestionnaire(ImputationsEnEchecRepository file, Horloge horloge) {
        this.file = file;
        this.horloge = horloge;
    }

    public void traiter(RelancerImputationCommande commande) {
        ImputationEnEchec imputation = file.charger(commande.locataire(), new ImputationEnEchecId(commande.imputation()))
                .orElseThrow(ImputationEnEchecIntrouvable::new);
        imputation.relancer(horloge.maintenant());
        file.enregistrer(imputation);
    }
}
