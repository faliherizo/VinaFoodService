package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;

import java.util.List;

/**
 * Références de l'écran du contrôle des prix : périmètre de l'utilisateur, fournisseurs qui ont des factures, sites de la portée,
 * semaine en cours, paramètres de contrôle et devise de tenue du tenant, proposée à la saisie d'une facture (ADR 0209).
 */
public record ReferencesControleVue(PerimetreControle.Nature perimetre, List<FournisseurFactureVue> fournisseurs, List<SiteFinanceVue> sites,
                                    String semaineCourante, ParametresControleVue parametres,
                                    String deviseTenue) {

    public ReferencesControleVue {
        fournisseurs = List.copyOf(fournisseurs);
        sites = List.copyOf(sites);
    }
}
