package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ConsignerImputationEnEchecCommande;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ImputationEnEchec;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ImputationsEnEchecRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ImputationEnEchecId;

/**
 * Consigne l'imputation d'un fait qui a échoué (VF-41, ADR 0169) : premier essai de reprise dans une minute ; un fait déjà consigné est
 * remis en attente sous son identifiant d'origine.
 */
public class ConsignerImputationEnEchecGestionnaire {

    private final ImputationsEnEchecRepository file;
    private final Horloge horloge;
    private final GenerateurIdentifiant identifiants;

    public ConsignerImputationEnEchecGestionnaire(ImputationsEnEchecRepository file, Horloge horloge, GenerateurIdentifiant identifiants) {
        this.file = file;
        this.horloge = horloge;
        this.identifiants = identifiants;
    }

    public void traiter(ConsignerImputationEnEchecCommande commande) {
        file.consigner(ImputationEnEchec.consigner(new ImputationEnEchecId(identifiants.nouveau()), commande.locataire(), commande.fait(),
                new ImputationEnEchec.Echec(commande.code(), horloge.maintenant())));
    }
}
