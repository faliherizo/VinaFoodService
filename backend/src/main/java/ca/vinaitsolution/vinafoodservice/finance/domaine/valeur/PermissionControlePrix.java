package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

/**
 * Permissions du contrôle des prix facturés (VF-21 ; ADR 0007) : lire le contrôle, les factures et les demandes ; saisir une facture,
 * préparer une demande, consigner la réponse du fournisseur et le règlement ; émettre une demande ; répondre soi-même, comme
 * fournisseur, aux demandes émises à son nom (VF-46 ; ADR 0174). Attribuables par les rôles du tenant, par portée (ADR 0101).
 */
public enum PermissionControlePrix {
    LIRE("finance.controle.lire"),
    SAISIR("finance.controle.saisir"),
    EMETTRE("finance.controle.emettre"),
    REPONDRE("finance.controle.repondre");

    private final String code;

    PermissionControlePrix(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
