package ca.vinaitsolution.vinafoodservice.integration.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ProgrammerEnvoiBonCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ProgrammerEnvoiBonGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EnvoisBons;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BonAEnvoyerVue;

/** Port publié à l'approvisionnement : programme l'envoi du bon par la commande du module, dans la transaction de l'appelant. */
public class EnvoisBonsAdaptateur implements EnvoisBons {

    private final ProgrammerEnvoiBonGestionnaire programmation;

    public EnvoisBonsAdaptateur(ProgrammerEnvoiBonGestionnaire programmation) {
        this.programmation = programmation;
    }

    @Override
    public void programmer(LocataireId locataire, BonAEnvoyerVue bon) {
        programmation.traiter(new ProgrammerEnvoiBonCommande(locataire, bon));
    }
}
