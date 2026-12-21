package ca.vinaitsolution.vinafoodservice.finance.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FiltreFactures;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FiltrePeriodeFactures;

import java.util.List;
import java.util.Optional;

/** Factures fournisseur du tenant, en ajout seul (ADR 0147). */
public interface FactureRepository {

    /**
     * Ajoute une facture et ses lignes.
     *
     * @throws ca.vinaitsolution.vinafoodservice.finance.domaine.exception.NumeroFactureDejaSaisi si ce fournisseur a déjà une facture
     *                                                                                              de ce numéro
     */
    void ajouter(FactureFournisseur facture);

    Optional<FactureFournisseur> charger(LocataireId locataire, FactureId facture);

    /** Facture de ce numéro chez ce fournisseur (un paiement reçu du système comptable la désigne ainsi, VF-27). */
    Optional<FactureId> numero(LocataireId locataire, FournisseurId fournisseur, NumeroFacture numero);

    /** Factures datées dans la semaine du filtre, par date, fournisseur et numéro ; au plus {@code filtre.limite()}. */
    List<FactureFournisseur> deLaSemaine(LocataireId locataire, FiltreFactures filtre);

    /** Factures datées dans la période du filtre, à ses sites, par date, fournisseur et numéro ; au plus {@code filtre.limite()}. */
    List<FactureFournisseur> dansLaPeriode(LocataireId locataire, FiltrePeriodeFactures filtre);
}
