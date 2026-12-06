package ca.vinaitsolution.vinafoodservice.finance.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Ecriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.RegularisationAchat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SoldeFacture;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Journal financier du tenant (ADR 0160) : écritures en ajout seul, uniques par fait, nature et site. */
public interface JournalRepository {

    /** Inscrit les écritures ; une écriture déjà inscrite pour le même fait, la même nature et le même site est ignorée. */
    void inscrire(LocataireId locataire, List<Ecriture> ecritures);

    /** Sérialise les imputations d'une même commande jusqu'à la fin de la transaction. */
    void verrouillerAchat(LocataireId locataire, CommandeId commande);

    /** Engagé et compte à payer déjà inscrits pour la commande. */
    RegularisationAchat.Inscrit inscritAchat(LocataireId locataire, CommandeId commande);

    /** Montant total des factures saisies pour la commande ; vide si aucune. */
    Optional<BigDecimal> factureAchat(LocataireId locataire, CommandeId commande);

    /** Sérialise les débours d'une même facture jusqu'à la fin de la transaction. */
    void verrouillerFacture(LocataireId locataire, FactureId facture);

    /** L'écriture de même source, même fait, même nature et même site est-elle déjà inscrite (rejeu d'un import, VF-27) ? */
    boolean contient(LocataireId locataire, Ecriture ecriture);

    /** Montant, débours saisis et site de la facture ; vide si elle n'existe pas dans le tenant. */
    Optional<SoldeFacture> solde(LocataireId locataire, FactureId facture);
}
