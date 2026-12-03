package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.DebitDepasse;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ControlerDebitCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CleDebit;

/**
 * Limite de débit des routes anonymes de la connexion locale (API4:2023, ASVS V2.2.1, ADR 0044) : par couple (origine, identifiant)
 * pour une demande qui vise un compte — un établissement derrière un NAT n'est pas bloqué parce qu'une personne s'acharne —, puis
 * toujours par origine — sans quoi une pulvérisation d'identifiants ou de codes d'organisation variés depuis une adresse n'aurait aucune
 * borne et épuiserait les permis Argon2id de tous —, puis par organisation. Le code d'organisation est validé avant d'arriver ici (un
 * code mal formé est refusé en 400 sans rien coûter). Le refus (429) ne dépend que du nombre de demandes, jamais de l'existence d'un
 * compte ou d'une organisation.
 */
public class ControlerDebitGestionnaire {

    public static final String CODE = "identite.connexion.debit-depasse";

    private final LimiteDebit limite;

    public ControlerDebitGestionnaire(LimiteDebit limite) {
        this.limite = limite;
    }

    public void traiter(ControlerDebitCommande commande) {
        commande.identifiant().ifPresent(identifiant ->
                exiger(new CleDebit(CleDebit.Portee.ORIGINE_IDENTIFIANT, commande.origine() + "/" + identifiant.valeur())));
        exiger(new CleDebit(CleDebit.Portee.ORIGINE, commande.origine()));
        exiger(new CleDebit(CleDebit.Portee.ORGANISATION, commande.organisation().valeur()));
    }

    private void exiger(CleDebit cle) {
        limite.consommer(cle).ifPresent(attente -> {
            throw new DebitDepasse(CODE, attente);
        });
    }
}
