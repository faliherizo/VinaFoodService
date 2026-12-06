package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetImporteVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureImporteeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementImporteVue;

/**
 * Port publié par le module integration et implémenté par la finance (VF-27, EF-56) : chaque ligne reçue du système comptable, ses codes
 * déjà traduits, est remise aux commandes de la finance (mêmes contrôles qu'une saisie), dans sa propre transaction. Integration n'écrit
 * jamais dans les tables de la finance.
 * <p>
 * Contrat : vrai si la ligne a été importée, faux si elle l'était déjà (rejeu idempotent) ; une ligne refusée lève une
 * {@link ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier} dont le code devient le motif de quarantaine.
 */
public interface CibleComptable {

    /** Budget d'un site et d'un exercice : saisi, ou révisé s'il diffère de la révision courante ; à approuver dans la finance. */
    boolean importerBudget(LocataireId locataire, BudgetImporteVue budget);

    /** Facture fournisseur rattachée à sa commande ; unique par fournisseur et numéro. */
    boolean importerFacture(LocataireId locataire, FactureImporteeVue facture);

    /** Paiement d'une facture, inscrit en débours ; unique par fait. */
    boolean importerPaiement(LocataireId locataire, PaiementImporteVue paiement);
}
