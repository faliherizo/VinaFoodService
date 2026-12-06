package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureComptableVue;

/**
 * Port publié par le module integration à la finance (VF-27, ENF-04) : un fait (engagement, demande de crédit ou de charge) entre dans
 * la boîte d'envoi comptable, dans la transaction qui le crée, si le connecteur financier actif assure cet envoi ; sinon rien.
 * Rejouer le même fait ne programme pas un second envoi.
 */
public interface EnvoisComptables {

    void programmer(LocataireId locataire, EcritureComptableVue ecriture);
}
