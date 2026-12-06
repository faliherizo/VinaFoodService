package ca.vinaitsolution.vinafoodservice.integration.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ProgrammerEnvoiComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ProgrammerEnvoiComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EnvoisComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureComptableVue;

/** Port publié à la finance (VF-27) : programme l'envoi comptable par la commande du module, dans la transaction de l'appelant. */
public class EnvoisComptablesAdaptateur implements EnvoisComptables {

    private final ProgrammerEnvoiComptableGestionnaire programmation;

    public EnvoisComptablesAdaptateur(ProgrammerEnvoiComptableGestionnaire programmation) {
        this.programmation = programmation;
    }

    @Override
    public void programmer(LocataireId locataire, EcritureComptableVue ecriture) {
        programmation.traiter(new ProgrammerEnvoiComptableCommande(locataire, ecriture));
    }
}
