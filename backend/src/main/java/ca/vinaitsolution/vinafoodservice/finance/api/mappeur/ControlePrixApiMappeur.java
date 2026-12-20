package ca.vinaitsolution.vinafoodservice.finance.api.mappeur;

import ca.vinaitsolution.vinafoodservice.finance.api.dto.CommandeAFacturerReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ControleHebdomadaireReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.DemandeAjustementDetailReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.DemandeAjustementReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.FactureFournisseurDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.LigneControleeReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ParametresControleReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ReferencesControleReponse;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirFactureCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeAFacturerVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CommandeFactureeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ControleSemaineVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LigneControleeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresControleVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferencesControleVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FacteursEcart;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Traductions entre les DTO du contrôle des prix facturés et les commandes et vues de l'application (VF-21). */
public final class ControlePrixApiMappeur {

    private ControlePrixApiMappeur() {
    }

    public static SaisirFactureCommande.Entete entete(FactureFournisseurDemande demande) {
        return new SaisirFactureCommande.Entete(Optional.ofNullable(demande.numero()), Optional.ofNullable(demande.dateFacture()),
                Optional.ofNullable(demande.commandeNumero()), Optional.ofNullable(demande.devise()));
    }

    /** Une ligne nulle garde son rang : elle est signalée comme invalide plutôt qu'omise en silence. */
    public static List<SaisirFactureCommande.Ligne> lignes(FactureFournisseurDemande demande) {
        return Optional.ofNullable(demande.lignes()).orElseGet(List::of).stream()
                .map(ligne -> Optional.ofNullable(ligne).orElseGet(() -> new FactureFournisseurDemande.LigneFactureDemande(null, null, null)))
                .map(ligne -> new SaisirFactureCommande.Ligne(Optional.ofNullable(ligne.denreeId()),
                        Optional.ofNullable(ligne.quantiteFacturee()), Optional.ofNullable(ligne.prixFacture())))
                .toList();
    }

    public static ParametresControleReponse parametres(ParametresControleVue vue) {
        return new ParametresControleReponse(vue.tolerancePourcentage(), vue.toleranceMontant(), vue.seuilDoubleControle().orElse(null),
                vue.reponseDemandes(), vue.version());
    }

    public static ReferencesControleReponse references(ReferencesControleVue vue) {
        ParametresControleVue parametres = vue.parametres();
        return new ReferencesControleReponse(vue.perimetre().name(),
                vue.fournisseurs().stream().map(f -> new ReferencesControleReponse.FournisseurControleReponse(f.id(), f.nom())).toList(),
                vue.sites().stream().map(s -> new ReferencesControleReponse.SiteControleReponse(s.id(), s.code(), s.nom())).toList(),
                vue.semaineCourante(), new ReferencesControleReponse.ParametresReferenceControleReponse(parametres.tolerancePourcentage(),
                parametres.toleranceMontant(), parametres.seuilDoubleControle().orElse(null), Devise.CAD.code(), parametres.version()));
    }

    public static ControleHebdomadaireReponse controle(ControleSemaineVue vue) {
        ControleSemaineVue.Indicateurs indicateurs = vue.indicateurs();
        return new ControleHebdomadaireReponse(vue.semaine().code(), vue.semaine().du(), vue.semaine().au(),
                new ControleHebdomadaireReponse.IndicateursControleReponse(indicateurs.facturesControlees(), indicateurs.lignesEnEcart(),
                        indicateurs.montantEnEcart()), FinanceApiMappeur.page(vue.lignes(), ControlePrixApiMappeur::ligne));
    }

    static LigneControleeReponse ligne(LigneControleeVue vue) {
        LigneControleeVue.Facture facture = vue.facture();
        LigneControleeVue.Controle controle = vue.controle();
        Optional<FacteursEcart> facteurs = controle.facteurs();
        return new LigneControleeReponse(facture.id(), facture.numero(), facture.fournisseur().id(), facture.fournisseur().nom(),
                facture.site().id(), facture.site().nom(), facture.date(), facture.commandeNumero(), facture.devise(),
                facture.receptionAttestee(), facture.livreeLe().orElse(null), vue.article().denreeId(), vue.article().designation(),
                vue.article().quantiteFacturee(), vue.article().prixFacture(),
                facteurs.map(f -> f.quantites().recue()).orElse(null), facteurs.map(f -> f.prix().convenu()).orElse(null),
                facteurs.map(f -> f.prix().source().name()).orElse(null), controle.tolerances().pourcentage(),
                controle.tolerances().montant(), facteurs.map(FacteursEcart::ecartPrix).orElse(BigDecimal.ZERO),
                facteurs.map(FacteursEcart::ecartQuantite).orElse(BigDecimal.ZERO), controle.ecart(), controle.statut().name(),
                controle.suite().map(Enum::name).orElse(null), vue.demande().map(d -> new LigneControleeReponse.DemandeEnCoursReponse(d.id(),
                d.numero(), d.nature().name(), d.etat().name())).orElse(null), BudgetsApiMappeur.conversion(facture.conversion()),
                vue.article().prixOrigine().orElse(null));
    }

    public static CommandeAFacturerReponse commande(CommandeAFacturerVue vue) {
        CommandeFactureeVue commande = vue.commande();
        return new CommandeAFacturerReponse(commande.id(), commande.numero(), commande.fournisseurId(), vue.fournisseurNom(),
                commande.siteId(), vue.siteNom(), commande.estAttestee(),
                commande.livraison().map(CommandeFactureeVue.Livraison::livreeLe).orElse(null),
                commande.articles().stream().map(article -> new CommandeAFacturerReponse.ArticleAFacturerReponse(article.denreeId(),
                        article.designation(), article.produit().codeProduit(), article.produit().format(), article.quantiteCommandee(),
                        article.quantiteRecue().orElse(null), article.prixCommande())).toList());
    }

    public static DemandeAjustementReponse demande(DemandeVue vue) {
        return new DemandeAjustementReponse(vue.id(), vue.numero(), vue.nature().name(), vue.etat().name(),
                vue.destinataire().fournisseurId(), vue.destinataire().fournisseurNom(), vue.destinataire().siteId(), vue.facture().id(),
                vue.facture().numero(), vue.montant().valeur(), vue.montant().devise(),
                new DemandeAjustementReponse.ActeAjustementReponse(vue.preparation().par(), vue.preparation().le()), vue.version());
    }

    public static DemandeAjustementDetailReponse detail(DemandeDetailVue vue) {
        DemandeAjustementReponse demande = demande(vue.demande());
        DemandeDetailVue.Actes actes = vue.actes();
        return new DemandeAjustementDetailReponse(demande, vue.motif(), vue.lignes().stream().map(ControlePrixApiMappeur::ligne).toList(),
                new DemandeAjustementDetailReponse.ActesAjustementReponse(demande.preparee(),
                        actes.emission().map(ControlePrixApiMappeur::acte).orElse(null),
                        actes.reponse().map(r -> new DemandeAjustementDetailReponse.ReponseAjustementReponse(r.acte().par(), r.acte().le(),
                                r.estAcceptee(), r.motifRefus().orElse(null), r.canal())).orElse(null),
                        actes.reglement().map(ControlePrixApiMappeur::acte).orElse(null)));
    }

    private static DemandeAjustementDetailReponse.LigneAjustementReponse ligne(DemandeDetailVue.Ligne ligne) {
        FacteursEcart facteurs = ligne.facteurs();
        return new DemandeAjustementDetailReponse.LigneAjustementReponse(ligne.denreeId(), ligne.designation(), ligne.montant(),
                new DemandeAjustementDetailReponse.FacteursAjustementReponse(facteurs.prix().convenu(), facteurs.prix().facture(),
                        facteurs.quantites().facturee(), facteurs.quantites().recue(), facteurs.prix().source().name(),
                        facteurs.ecartPrix(), facteurs.ecartQuantite()));
    }

    private static DemandeAjustementReponse.ActeAjustementReponse acte(DemandeDetailVue.Acte acte) {
        return new DemandeAjustementReponse.ActeAjustementReponse(acte.par(), acte.le());
    }

    /** Liste de denrées d'une préparation : une valeur nulle est écartée ici et la liste vide est refusée par le domaine. */
    public static List<UUID> denrees(List<UUID> denrees) {
        return Optional.ofNullable(denrees).orElseGet(List::of).stream().filter(Objects::nonNull).toList();
    }
}
