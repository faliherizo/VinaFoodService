package ca.vinaitsolution.vinafoodservice.integration.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ProgrammerEnvoiBonCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ProgrammerEnvoiBonGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire.ReprendreEnvoiBonGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EnvoisBons;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BonAEnvoyerVue;

/**
 * Port publié à l'approvisionnement : programme l'envoi du bon, ou le reprend (VF-92), par les commandes du module, dans la transaction
 * de l'appelant.
 */
public class EnvoisBonsAdaptateur implements EnvoisBons {

    private final ProgrammerEnvoiBonGestionnaire programmation;
    private final ReprendreEnvoiBonGestionnaire reprise;

    public EnvoisBonsAdaptateur(ProgrammerEnvoiBonGestionnaire programmation, ReprendreEnvoiBonGestionnaire reprise) {
        this.programmation = programmation;
        this.reprise = reprise;
    }

    @Override
    public void relancer(LocataireId locataire, BonAEnvoyerVue bon) {
        reprise.traiter(new ProgrammerEnvoiBonCommande(locataire, bon));
    }

    @Override
    public void programmer(LocataireId locataire, BonAEnvoyerVue bon) {
        programmation.traiter(new ProgrammerEnvoiBonCommande(locataire, bon));
    }
}
