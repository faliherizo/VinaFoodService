package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImporterPaiementComptableCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirDeboursCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Ecriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.DeboursDepasseSolde;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.FactureIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.JournalRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EcritureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SaisieDebours;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SoldeFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;

import java.util.List;
import java.util.Optional;

/**
 * Importe un paiement du système comptable (VF-27, I8, EF-51) en débours de la facture qu'il règle, retrouvée par fournisseur et numéro,
 * pour tout le tenant. Le fait du paiement rend le débours unique : un paiement rejoué n'inscrit rien ; un débours ne dépasse jamais le
 * solde à payer. Les débours d'une même facture sont sérialisés.
 *
 * @see SaisirDeboursGestionnaire
 */
public class ImporterPaiementComptableGestionnaire {

    private final FactureRepository factures;
    private final JournalRepository journal;
    private final Services services;

    /** Horloge, identifiants et unité de travail. */
    public record Services(Horloge horloge, GenerateurIdentifiant identifiants, UniteDeTravailFinance unite) {
    }

    public ImporterPaiementComptableGestionnaire(FactureRepository factures, JournalRepository journal, Services services) {
        this.factures = factures;
        this.journal = journal;
        this.services = services;
    }

    /** @return vrai si le débours a été inscrit, faux s'il l'était déjà */
    public boolean traiter(ImporterPaiementComptableCommande commande) {
        ImporterPaiementComptableCommande.Reglement reglement = commande.reglement();
        NumeroFacture numero = new NumeroFacture(reglement.numeroFacture().orElse(null));
        FactureId facture = factures.numero(commande.locataire(), new FournisseurId(reglement.fournisseur()), numero)
                .orElseThrow(FactureIntrouvable::new);
        SaisirDeboursCommande.Saisie brute = commande.saisie();
        SaisieDebours saisie = SaisieDebours.lire(new SaisieDebours.Brute(brute.date(), brute.montant(), brute.reference(),
                services.horloge().aujourdhui()));
        Acte acte = new Acte(commande.auteur(), services.horloge().maintenant());
        EcritureId id = new EcritureId(services.identifiants().nouveau());
        return services.unite().executer(() -> {
            journal.verrouillerFacture(commande.locataire(), facture);
            SoldeFacture solde = journal.solde(commande.locataire(), facture).orElseThrow(FactureIntrouvable::new);
            Ecriture debours = new Ecriture(id, commande.locataire(), new Ecriture.Imputation(solde.site(), saisie.date()),
                    new Ecriture.Mouvement(NatureEcriture.DEBOURS, saisie.montant(), solde.devise()),
                    new Ecriture.Origine(SourceEcriture.DEBOURS, reglement.fait(), saisie.reference().orElse(solde.numero()),
                            new Ecriture.Rattachement(Optional.empty(), Optional.of(facture))), acte);
            if (journal.contient(commande.locataire(), debours)) {
                return false;
            }
            if (saisie.montant().compareTo(solde.solde()) > 0) {
                throw new DeboursDepasseSolde();
            }
            journal.inscrire(commande.locataire(), List.of(debours));
            return true;
        });
    }
}
