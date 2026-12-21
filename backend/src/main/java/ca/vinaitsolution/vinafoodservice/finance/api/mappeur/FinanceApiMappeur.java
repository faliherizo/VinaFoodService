package ca.vinaitsolution.vinafoodservice.finance.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ObjetFinanceReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ReferencesFinanceReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.LotTransfertReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.TransfertDemande;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.TransfertDetailReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.TransfertReponse;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.EnvoyerTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ObjetFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferenceFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferencesFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LotStockVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertVue;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/** Traductions entre les DTO de l'API finance et les commandes, requêtes et vues de l'application. */
public final class FinanceApiMappeur {

    private FinanceApiMappeur() {
    }

    /** Langue d'un fichier rendu : anglais canadien si la requête le demande, français canadien sinon (langue de référence). */
    public static String langue(Locale locale) {
        return Locale.ENGLISH.getLanguage().equals(locale.getLanguage()) ? "en-CA" : "fr-CA";
    }

    public static Pagination pagination(Integer page, Integer taille) {
        return new Pagination(Objects.requireNonNullElse(page, 1), Objects.requireNonNullElse(taille, Pagination.TAILLE_PAR_DEFAUT));
    }

    public static <T, R> PageReponse<R> page(Page<T> page, Function<T, R> conversion) {
        return new PageReponse<>(page.elements().stream().map(conversion).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }

    public static EnvoyerTransfertCommande.Entete entete(TransfertDemande demande) {
        return new EnvoyerTransfertCommande.Entete(Optional.ofNullable(demande.nature()), Optional.ofNullable(demande.siteEmetteurId()),
                Optional.ofNullable(demande.siteBeneficiaireId()), Optional.ofNullable(demande.typeChargeId()));
    }

    public static List<EnvoyerTransfertCommande.Ligne> lignes(TransfertDemande demande) {
        return Optional.ofNullable(demande.lignes()).orElseGet(List::of).stream()
                .filter(Objects::nonNull)
                .map(ligne -> new EnvoyerTransfertCommande.Ligne(Optional.ofNullable(ligne.objetId()), Optional.ofNullable(ligne.quantite()),
                        Optional.ofNullable(ligne.lots()).orElseGet(List::of).stream().filter(Objects::nonNull)
                                .map(lot -> new EnvoyerTransfertCommande.LotDesigne(Optional.ofNullable(lot.lotId()),
                                        Optional.ofNullable(lot.quantite()))).toList()))
                .toList();
    }

    public static LotTransfertReponse lot(LotStockVue lot) {
        return new LotTransfertReponse(lot.lot(), lot.numero().orElse(null), lot.peremption().orElse(null), lot.congeleLe().orElse(null),
                lot.quantite());
    }

    public static TransfertReponse transfert(TransfertVue vue) {
        TransfertVue.Description description = vue.description();
        TransfertVue.ResumeContenu contenu = description.contenu();
        return new TransfertReponse(vue.id(), vue.numero(), description.nature(), description.siteEmetteurId(),
                description.siteBeneficiaireId(), description.typeChargeId(), description.etat(), vue.montants().valeur(),
                vue.montants().chargeInterne().orElse(null), new TransfertReponse.ContenuTransfertReponse(contenu.premierObjet(),
                contenu.premiereQuantite(), contenu.premiereUniteId().orElse(null), contenu.nombreLignes()), vue.envoyeLe());
    }

    public static TransfertDetailReponse detail(TransfertDetailVue vue) {
        TransfertDetailVue.Actes actes = vue.actes();
        return new TransfertDetailReponse(transfert(vue.transfert()), vue.lignes().stream().map(FinanceApiMappeur::ligne).toList(),
                new TransfertDetailReponse.ActesTransfertReponse(acte(actes.envoi()), actes.decision().map(FinanceApiMappeur::acte).orElse(null),
                        actes.motifRefus().orElse(null), actes.reception().map(FinanceApiMappeur::acte).orElse(null),
                        actes.motifEcart().orElse(null), actes.annulation().acte().map(FinanceApiMappeur::acte).orElse(null),
                        actes.annulation().motif().orElse(null)),
                vue.charge().map(charge -> new TransfertDetailReponse.ChargeInterneReponse(charge.id(), charge.montant(),
                        charge.typeChargeId(), charge.inscriteLe())).orElse(null), vue.version());
    }

    private static TransfertDetailReponse.LigneTransfertReponse ligne(TransfertDetailVue.LigneTransfertVue ligne) {
        return new TransfertDetailReponse.LigneTransfertReponse(ligne.rang(), ligne.objetId(), ligne.objetNom(), ligne.uniteId().orElse(null),
                ligne.quantites().envoyee(), ligne.quantites().recue().orElse(null), ligne.valeurs().coutUnitaire(), ligne.valeurs().valeur(),
                ligne.lots().stream().map(FinanceApiMappeur::lot).toList());
    }

    private static TransfertDetailReponse.ActeTransfertReponse acte(TransfertDetailVue.Acte acte) {
        return new TransfertDetailReponse.ActeTransfertReponse(acte.par(), acte.le());
    }

    public static ObjetFinanceReponse objet(ObjetFinanceVue vue) {
        return new ObjetFinanceReponse(vue.id(), vue.nom(), vue.uniteId().orElse(null));
    }

    public static ReferencesFinanceReponse references(ReferencesFinanceVue vue) {
        ReferencesFinanceVue.Sites sites = vue.sites();
        return new ReferencesFinanceReponse(vue.typesCharge().stream().map(FinanceApiMappeur::valeur).toList(),
                vue.unites().stream().map(FinanceApiMappeur::valeur).toList(),
                sites.tous().stream().map(site -> new ReferencesFinanceReponse.SiteTransfertReponse(site.id(), site.code(), site.nom(),
                        site.estActif(), sites.lisibles().contains(site.id()), sites.emetteurs().contains(site.id()))).toList(),
                vue.seuilApprobation().orElse(null), vue.cataloguesManquants());
    }

    private static ReferencesFinanceReponse.ValeurFinanceReponse valeur(ReferenceFinanceVue vue) {
        return new ReferencesFinanceReponse.ValeurFinanceReponse(vue.id(), vue.code(), vue.libelles(), vue.estEnVigueur());
    }
}
