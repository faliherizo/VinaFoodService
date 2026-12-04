package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirProtectionAdministrationCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ProtectionAdministration;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.SecondFacteurRequisPourProteger;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ProtectionAdministrationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PreuveSecondFacteur;

/**
 * Remplace la protection de l'administration du tenant (ENF-10, ADR 0111). Exiger le second facteur depuis une session qui n'en porte
 * pas la preuve est refusé : l'administration se priverait elle-même de ses permissions. Journalisé (MT-05).
 */
public class DefinirProtectionAdministrationGestionnaire {

    private final ProtectionAdministrationRepository protections;

    public DefinirProtectionAdministrationGestionnaire(ProtectionAdministrationRepository protections) {
        this.protections = protections;
    }

    @ModificationConfiguration(domaine = "identite.protection-administration.definir")
    public void traiter(DefinirProtectionAdministrationCommande commande) {
        ProtectionAdministration protection = new ProtectionAdministration(commande.locataire(), commande.secondFacteurExige(),
                new PreuveSecondFacteur(commande.preuve()));
        if (protection.secondFacteurExige() && !protection.estProuvee(commande.preuvesSession())) {
            throw new SecondFacteurRequisPourProteger();
        }
        protections.enregistrer(protection);
    }
}
