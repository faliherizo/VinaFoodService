package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** La facture reçue du système comptable nomme un autre fournisseur que celui de la commande qu'elle règle (VF-27). */
public class FournisseurFactureDiscordant extends RegleMetierViolee {

    public static final String CODE = "finance.facture.fournisseur-discordant";

    public FournisseurFactureDiscordant() {
        super(CODE);
    }
}
