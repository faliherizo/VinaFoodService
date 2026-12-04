package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Set;

/**
 * Remplace la protection de l'administration du tenant (ENF-10) ; {@code preuvesSession} : méthodes et contextes prouvés par la
 * session qui la définit ({@code amr}, {@code acrs}), pour refuser une exigence qui l'enfermerait dehors. Journalisée.
 */
public record DefinirProtectionAdministrationCommande(LocataireId locataire, boolean secondFacteurExige, String preuve,
                                                      Set<String> preuvesSession) {

    public DefinirProtectionAdministrationCommande {
        preuvesSession = Set.copyOf(preuvesSession);
    }
}
