package ca.vinaitsolution.vinafoodservice.finance.infrastructure.integration.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImporterBudgetComptableCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImporterFactureComptableCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImporterPaiementComptableCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirDeboursCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirFactureCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImporterBudgetComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImporterFactureComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.ImporterPaiementComptableGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetImporteVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureImporteeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementImporteVue;

import java.util.Optional;

/**
 * Cible des données comptables reçues (VF-27, I7, I8 ; ADR 0162), publiée au module integration : chaque ligne, ses codes déjà traduits,
 * est remise aux commandes de la finance avec le compte de service {@value #SUJET} pour auteur. Les gestionnaires reçus agissent pour
 * tout le tenant : le compte de service n'a pas de portée d'utilisateur, et l'administrateur qui charge à la demande a déjà été
 * autorisé par integration. Un budget s'importe dans sa propre transaction.
 */
public class CibleComptableFinanceAdaptateur implements CibleComptable {

    static final String SUJET = "connecteur-comptable";
    public static final Acteur COMPTE_DE_SERVICE = new Acteur(SUJET);

    private final Importations importations;
    private final UniteDeTravailFinance unite;

    /** Imports des budgets, des factures et des paiements. */
    public record Importations(ImporterBudgetComptableGestionnaire budgets, ImporterFactureComptableGestionnaire factures,
                               ImporterPaiementComptableGestionnaire paiements) {
    }

    public CibleComptableFinanceAdaptateur(Importations importations, UniteDeTravailFinance unite) {
        this.importations = importations;
        this.unite = unite;
    }

    @Override
    public boolean importerBudget(LocataireId locataire, BudgetImporteVue budget) {
        ImporterBudgetComptableCommande commande = new ImporterBudgetComptableCommande(locataire, budget.site(), budget.exercice(),
                budget.montants().stream().map(Optional::ofNullable).toList(), Optional.ofNullable(budget.devise()), COMPTE_DE_SERVICE);
        return unite.executer(() -> importations.budgets().traiter(commande));
    }

    @Override
    public boolean importerFacture(LocataireId locataire, FactureImporteeVue facture) {
        FactureImporteeVue.PieceFactureImportee piece = facture.piece();
        SaisirFactureCommande saisie = new SaisirFactureCommande(locataire, new SaisirFactureCommande.Entete(
                Optional.ofNullable(piece.numero()), Optional.ofNullable(piece.date()), Optional.ofNullable(piece.commande()),
                Optional.ofNullable(piece.devise())), facture.articles().stream().map(article -> new SaisirFactureCommande.Ligne(
                Optional.of(article.denree()), Optional.ofNullable(article.quantite()), Optional.ofNullable(article.prix()))).toList(),
                COMPTE_DE_SERVICE);
        return importations.factures().traiter(new ImporterFactureComptableCommande(facture.fournisseur(), saisie));
    }

    @Override
    public boolean importerPaiement(LocataireId locataire, PaiementImporteVue paiement) {
        return importations.paiements().traiter(new ImporterPaiementComptableCommande(locataire,
                new ImporterPaiementComptableCommande.Reglement(paiement.fait(), paiement.fournisseur(),
                        Optional.ofNullable(paiement.numeroFacture())), new SaisirDeboursCommande.Saisie(Optional.ofNullable(paiement.date()),
                Optional.ofNullable(paiement.montant()), Optional.ofNullable(paiement.reference())), COMPTE_DE_SERVICE));
    }
}
