package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureSortanteVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Stratégie d'échange avec la plateforme d'intégration du système comptable (VF-27, ENF-04 ; ADR 0161) : une implémentation par
 * protocole (OData v4 de la plateforme, doublure de démonstration), choisie par le tenant. Une spécification qui change ne touche que
 * l'implémentation et les correspondances.
 * <p>
 * Contrat commun (suites de contrat) : aucun appel n'est fait dans une transaction ; le secret est lu au coffre par l'implémentation et ne
 * remonte jamais ; tout échec lève {@link EchangeEchoue} au code stable, jamais le message du système distant ; les lectures rendent au
 * plus {@value #LIGNES_MAXIMUM} lignes, modifiées depuis l'instant donné s'il y en a un ; un envoi transmet sa clé d'idempotence, de
 * sorte qu'un second envoi du même fait n'écrit rien de plus.
 */
public interface PasserelleComptable {

    int LIGNES_MAXIMUM = 5_000;

    CodeProtocole protocole();

    /** La stratégie appelle-t-elle le réseau (et exige-t-elle adresses autorisées et secret) ? */
    boolean exigeAdresse();

    /** @throws EchangeEchoue si les budgets ne peuvent être lus */
    List<BudgetExterneVue> budgets(ConnecteurComptable connecteur, Optional<Instant> depuis);

    /** @throws EchangeEchoue si les factures ne peuvent être lues */
    List<FactureExterneVue> factures(ConnecteurComptable connecteur, Optional<Instant> depuis);

    /** @throws EchangeEchoue si les paiements ne peuvent être lus */
    List<PaiementExterneVue> paiements(ConnecteurComptable connecteur, Optional<Instant> depuis);

    /** @throws EchangeEchoue si le système comptable n'accuse pas réception */
    void envoyer(ConnecteurComptable connecteur, EcritureSortanteVue ecriture);

    /** Connexion et authentification, sans effet dans le système comptable. @throws EchangeEchoue en cas d'échec */
    void tester(ConnecteurComptable connecteur);
}
