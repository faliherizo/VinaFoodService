package ca.vinaitsolution.vinafoodservice.inventaire.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.BilanDenreeReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.DernierComptageReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.DernierePriseReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.LignePriseReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.MouvementReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.OrigineReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.ParametresInventaireReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.PositionDenreeReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.PriseEnCoursReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.PriseReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.QuantiteValeurReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.ReferenceInventaireReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.ReferencesInventaireReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.SyntheseSiteReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.api.dto.ValeurSiteReponse;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.BilanDenreeVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LignePriseVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.MouvementLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.MouvementSiteVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ParametresInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionDenreeVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ReferenceInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ReferencesInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.SyntheseSiteVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ValeurSiteVue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** Vues de l'inventaire → réponses de l'API : valeurs au cent, coûts à 4 décimales ; une valeur absente devient {@code null}. */
public final class InventaireMappeur {

    static final int DECIMALES_COUT = 4;

    private InventaireMappeur() {
    }

    public static Pagination pagination(Integer page, Integer taille) {
        return new Pagination(Objects.requireNonNullElse(page, 1), Objects.requireNonNullElse(taille, Pagination.TAILLE_PAR_DEFAUT));
    }

    public static <V, R> PageReponse<R> page(Page<V> page, Function<V, R> conversion) {
        return new PageReponse<>(page.elements().stream().map(conversion).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }

    public static ReferencesInventaireReponse references(ReferencesInventaireVue references) {
        return new ReferencesInventaireReponse(references(references.motifs()), references(references.periodicites()),
                references(references.unites()));
    }

    public static ParametresInventaireReponse parametres(ParametresInventaireVue parametres) {
        return new ParametresInventaireReponse(parametres.seuilEcart(), parametres.comptageAveugle(), parametres.delaiEcheanceJours(),
                parametres.version());
    }

    public static ValeurSiteReponse valeur(ValeurSiteVue valeur) {
        return new ValeurSiteReponse(valeur.siteId(), valeur.code(), valeur.nom(), montant(valeur.valeur()), valeur.nombreDenrees());
    }

    public static SyntheseSiteReponse synthese(SyntheseSiteVue synthese) {
        SyntheseSiteVue.Surveillance surveillance = synthese.surveillance();
        return new SyntheseSiteReponse(synthese.siteId(), montant(synthese.stock().valeur()), synthese.stock().nombreDenrees(),
                surveillance.nombreNegatifs(), surveillance.nombreHorsSeuil(), surveillance.seuilEcart(),
                synthese.dernierePrise().map(prise -> new DernierePriseReponse(prise.id(), prise.periodiciteId(), prise.termineeLe(),
                        montant(prise.ecartValeur()))).orElse(null),
                synthese.priseEnCours().map(prise -> new PriseEnCoursReponse(prise.prise().id(), prise.prise().periodiciteId(),
                        prise.prise().commenceeLe(), prise.commenceePar().orElse(null))).orElse(null));
    }

    public static PositionDenreeReponse position(PositionDenreeVue position) {
        return new PositionDenreeReponse(position.denreeId(), position.code(), position.nom(), position.unitePrincipaleId(),
                position.theorique(), montant(position.valeur()), cout(position.coutUnitaire()),
                position.dernierComptage().map(compte -> new DernierComptageReponse(compte.quantite(), compte.le(), compte.ecart(),
                        compte.ecartPourcentage().orElse(null), compte.estHorsSeuil())).orElse(null),
                position.alerte().map(Enum::name).orElse(null));
    }

    public static MouvementReponse mouvement(MouvementSiteVue vue) {
        MouvementLuVue mouvement = vue.mouvement();
        return new MouvementReponse(mouvement.id(), mouvement.nature().name(), mouvement.denreeId(), vue.nomDenree().orElse(null),
                mouvement.quantite(), mouvement.uniteId(), cout(mouvement.coutUnitaire()), montant(mouvement.valeur()),
                mouvement.motifId().orElse(null), mouvement.commentaire().orElse(null),
                mouvement.origine().map(origine -> new OrigineReponse(origine.type().name(), origine.id())).orElse(null),
                vue.auteur().orElse(null), mouvement.survenuLe());
    }

    public static BilanDenreeReponse bilan(BilanDenreeVue bilan) {
        return new BilanDenreeReponse(bilan.denreeId(), bilan.code(), bilan.nom(), bilan.unitePrincipaleId(), totaux(bilan.entrees()),
                totaux(bilan.utilisations()), totaux(bilan.corrections()));
    }

    public static PriseReponse prise(PriseVue vue) {
        PriseLueVue prise = vue.prise();
        PriseLueVue.Decompte decompte = prise.decompte();
        return new PriseReponse(prise.id(), prise.siteId(), prise.periodiciteId(), prise.etat().name(), prise.commenceeLe(),
                vue.commenceePar().orElse(null), prise.termineeLe().orElse(null), decompte.comptees(), decompte.aCompter(),
                decompte.aConfirmer(), vue.parametres().comptageAveugle(), vue.parametres().seuilEcart());
    }

    public static LignePriseReponse ligne(LignePriseVue ligne) {
        return new LignePriseReponse(ligne.denreeId(), ligne.code(), ligne.nom(), ligne.unitePrincipaleId(), ligne.unites(),
                ligne.quantite().orElse(null), ligne.aConfirmer(), ligne.revele().map(LignePriseVue.Revele::theorique).orElse(null),
                ligne.revele().flatMap(LignePriseVue.Revele::ecart).orElse(null),
                ligne.revele().flatMap(LignePriseVue.Revele::ecartPourcentage).orElse(null));
    }

    static BigDecimal montant(BigDecimal valeur) {
        return valeur.setScale(2, RoundingMode.HALF_UP);
    }

    static BigDecimal cout(BigDecimal valeur) {
        return valeur.setScale(DECIMALES_COUT, RoundingMode.HALF_UP);
    }

    private static QuantiteValeurReponse totaux(BilanDenreeVue.Totaux totaux) {
        return new QuantiteValeurReponse(totaux.quantite(), montant(totaux.valeur()));
    }

    public static List<ReferenceInventaireReponse> references(List<ReferenceInventaireVue> valeurs) {
        return valeurs.stream().map(valeur -> new ReferenceInventaireReponse(valeur.id(), valeur.code(), valeur.libelles(),
                valeur.estEnVigueur())).toList();
    }
}
