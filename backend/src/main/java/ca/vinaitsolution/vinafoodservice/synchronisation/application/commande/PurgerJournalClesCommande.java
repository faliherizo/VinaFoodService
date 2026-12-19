package ca.vinaitsolution.vinafoodservice.synchronisation.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Purge des clés d'idempotence d'un tenant devenues inutiles au-delà de sa fenêtre hors ligne (VF-40, ADR 0168). */
public record PurgerJournalClesCommande(LocataireId locataire) {

    public PurgerJournalClesCommande {
        Objects.requireNonNull(locataire, "locataire");
    }
}
