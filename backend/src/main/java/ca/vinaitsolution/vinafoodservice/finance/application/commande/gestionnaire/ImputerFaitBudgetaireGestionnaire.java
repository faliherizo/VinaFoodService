package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImputerAchatCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImputerFaitBudgetaireCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.InscrireEcrituresCommande;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;

import java.util.Objects;

/**
 * Impute un fait au budget (VF-22, VF-41 ; ADR 0160, 0169) : un fait d'achat par le recalcul des cibles de sa commande, des écritures
 * directes par leur inscription. Idempotent dans les deux cas : la file de reprise peut le rejouer sans rien inscrire deux fois.
 */
public class ImputerFaitBudgetaireGestionnaire {

    private final ImputerAchatGestionnaire achats;
    private final InscrireEcrituresGestionnaire ecritures;

    public ImputerFaitBudgetaireGestionnaire(ImputerAchatGestionnaire achats, InscrireEcrituresGestionnaire ecritures) {
        this.achats = Objects.requireNonNull(achats, "achats");
        this.ecritures = Objects.requireNonNull(ecritures, "ecritures");
    }

    public void traiter(ImputerFaitBudgetaireCommande commande) {
        switch (commande.fait()) {
            case FaitBudgetaire.Achat achat -> achats.traiter(new ImputerAchatCommande(commande.locataire(), achat.commande(),
                    new ImputerAchatCommande.Fait(achat.source(), achat.fait(), achat.piece().map(piece ->
                            new ImputerAchatCommande.Piece(piece.numero(), piece.date())))));
            case FaitBudgetaire.Ecritures directes -> ecritures.traiter(new InscrireEcrituresCommande(commande.locataire(),
                    new InscrireEcrituresCommande.Fait(directes.source(), directes.fait(), directes.reference().libelle(),
                            directes.reference().date(), directes.reference().devise()),
                    directes.lignes().stream().map(ligne -> new InscrireEcrituresCommande.Ligne(ligne.site(), ligne.nature(),
                            ligne.montant())).toList()));
        }
    }
}
