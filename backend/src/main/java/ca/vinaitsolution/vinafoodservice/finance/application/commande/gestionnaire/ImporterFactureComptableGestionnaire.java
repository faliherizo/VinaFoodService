package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImporterFactureComptableCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirFactureCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CommandesFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.FournisseurFactureDiscordant;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.NumeroFactureDejaSaisi;

/**
 * Importe une facture du système comptable (VF-27, I8, EF-43) par la saisie de la finance, pour tout le tenant : mêmes contrôles qu'à
 * l'écran, et le fournisseur comptable doit être celui de la commande réglée. Une facture déjà saisie sous ce numéro n'est pas reprise.
 * La saisie a sa propre transaction : la facture inscrite publie son événement à sa validation.
 */
public class ImporterFactureComptableGestionnaire {

    private final SaisirFactureGestionnaire saisir;
    private final CommandesFacturation commandes;
    private final UniteDeTravailFinance unite;

    public ImporterFactureComptableGestionnaire(SaisirFactureGestionnaire saisir, CommandesFacturation commandes,
                                                UniteDeTravailFinance unite) {
        this.saisir = saisir;
        this.commandes = commandes;
        this.unite = unite;
    }

    /** @return vrai si la facture a été saisie, faux si elle l'était déjà */
    public boolean traiter(ImporterFactureComptableCommande commande) {
        SaisirFactureCommande saisie = commande.saisie();
        saisie.entete().commandeNumero().flatMap(numero -> commandes.commande(saisie.locataire(), numero))
                .filter(achat -> !achat.fournisseurId().equals(commande.fournisseur())).ifPresent(discordant -> {
                    throw new FournisseurFactureDiscordant();
                });
        try {
            unite.executer(() -> saisir.traiter(saisie));
            return true;
        } catch (NumeroFactureDejaSaisi dejaSaisie) {
            return false;
        }
    }
}
