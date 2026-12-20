package ca.vinaitsolution.vinafoodservice.finance.api.mappeur;

import ca.vinaitsolution.vinafoodservice.finance.api.dto.BudgetDetailReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.BudgetReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.CompteAPayerReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ConversionDeviseReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ConsommationBudgetReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.EcritureBudgetReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.FacteursPrevisionnelReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ImputationEnRepriseReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.IndicateursBudgetReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ParametresBudgetReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.PeriodeConsommationReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.PrestataireBudgetReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.PrevisionnelHebdomadaireReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ReferencesBudgetsReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.RevisionBudgetReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.SeuilsBudgetReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.SemainePrevisionnelleReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.SiteBudgetReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.PartPrestataireReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.SiteConsommationReponse;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CompteAPayerVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConversionVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConsommationVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.EcritureVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ImputationEnEchecVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresBudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrestataireSiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrevisionnelHebdomadaireVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FraicheurComptableFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferencesBudgetsVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.CalculPrevisionnel;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.ConsommationBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Cumuls;

import java.util.Optional;
import java.util.UUID;

/** Traductions des vues des budgets (VF-22) vers les DTO de l'API ; l'absence devient {@code null} dans le JSON. */
public final class BudgetsApiMappeur {

    private static final String SAISI = "SAISI";
    private static final String CALCULE = "CALCULE";

    private BudgetsApiMappeur() {
    }

    public static ReferencesBudgetsReponse references(ReferencesBudgetsVue vue) {
        ReferencesBudgetsVue.Calendrier calendrier = vue.calendrier();
        return new ReferencesBudgetsReponse(calendrier.exerciceCourant(), calendrier.aujourdhui(), calendrier.semaineCourante(),
                vue.porteeLimitee(), vue.sites().stream().map(BudgetsApiMappeur::site).toList(),
                vue.prestataires().stream().map(prestataire -> new PrestataireBudgetReponse(prestataire.prestataireId(),
                        prestataire.nom())).toList(), vue.frequences(), parametres(vue.etat().parametres()),
                vue.etat().derniereEcriture().orElse(null), donneesComptables(vue.etat().comptables()));
    }

    static ReferencesBudgetsReponse.DonneesComptablesBudgetsReponse donneesComptables(FraicheurComptableFinanceVue vue) {
        return new ReferencesBudgetsReponse.DonneesComptablesBudgetsReponse(vue.connecteurActif(), vue.dernierChargement().orElse(null),
                vue.dernierEchec().orElse(null), vue.enRetard());
    }

    public static ParametresBudgetReponse parametres(ParametresBudgetVue vue) {
        return new ParametresBudgetReponse(vue.seuils().avertissement(), vue.seuils().critique(), vue.version());
    }

    public static ConsommationBudgetReponse consommation(ConsommationVue vue) {
        ConsommationVue.Mesure mesure = vue.mesure();
        return new ConsommationBudgetReponse(mesure.exercice().annee(), mesure.exercice().du(), mesure.exercice().au(), mesure.aujourdhui(),
                mesure.partEcoulee(), mesure.devise(), mesure.frequence().name(),
                new SeuilsBudgetReponse(mesure.seuils().avertissement(), mesure.seuils().critique()), indicateurs(vue.indicateurs()),
                vue.sites().stream().map(BudgetsApiMappeur::site).toList(), vue.periodes().stream().map(periode ->
                        new PeriodeConsommationReponse(periode.periode().code(), periode.periode().du(), periode.periode().au(),
                                periode.budget(), periode.realise(), periode.engage())).toList());
    }

    public static PrevisionnelHebdomadaireReponse previsionnel(PrevisionnelHebdomadaireVue vue) {
        return new PrevisionnelHebdomadaireReponse(vue.du(), vue.au(), vue.siteId().orElse(null), vue.estModifiable(),
                vue.semaines().stream().map(BudgetsApiMappeur::semaine).toList());
    }

    public static BudgetReponse budget(BudgetVue vue) {
        BudgetVue.Lieu lieu = vue.lieu();
        return new BudgetReponse(vue.id(), lieu.siteId(), lieu.siteNom(), lieu.prestataireId(), lieu.prestataireNom(), vue.exercice(),
                lieu.periode().du(), lieu.periode().au(), vue.etat(), vue.revisions().courante(), vue.revisions().approuvee().orElse(null), vue.montantAnnuel(), vue.devise(),
                vue.version());
    }

    public static BudgetDetailReponse detail(BudgetDetailVue vue) {
        return new BudgetDetailReponse(budget(vue.budget()), vue.montants(), vue.montantsApprouves().orElse(null),
                vue.revisions().stream().map(revision -> new RevisionBudgetReponse(revision.numero(), revision.montantAnnuel(),
                        revision.saisiePar(), revision.saisieLe(), revision.approuveePar().orElse(null),
                        revision.approuveeLe().orElse(null))).toList());
    }

    public static EcritureBudgetReponse ecriture(EcritureVue vue) {
        return new EcritureBudgetReponse(vue.id(), vue.lieu().siteId(), vue.lieu().siteNom(), vue.date(), vue.montant().nature(),
                vue.montant().valeur(), vue.montant().devise(), vue.origine().source(), vue.origine().reference(), vue.inscriteLe(),
                conversion(vue.conversion()));
    }

    public static CompteAPayerReponse compteAPayer(CompteAPayerVue vue) {
        return new CompteAPayerReponse(vue.factureId(), vue.piece().numero(), vue.piece().date(), vue.piece().fournisseurNom(),
                vue.lieu().siteId(), vue.lieu().siteNom(), vue.montant(), vue.debourse(), vue.solde(), vue.devise(),
                conversion(vue.conversion()));
    }

    static ConversionDeviseReponse conversion(Optional<ConversionVue> conversion) {
        return conversion.map(vue -> new ConversionDeviseReponse(vue.devise(), vue.montant(), vue.taux(), vue.dateEffet())).orElse(null);
    }

    private static SiteBudgetReponse site(ReferencesBudgetsVue.SiteReferenceVue site) {
        return new SiteBudgetReponse(site.id(), site.code(), site.nom(), prestataireId(site),
                site.prestataire().map(PrestataireSiteFinanceVue::nom).orElse(null));
    }

    private static SiteConsommationReponse site(ConsommationVue.SiteConsommationVue vue) {
        ReferencesBudgetsVue.SiteReferenceVue site = vue.site();
        ConsommationBudget.Consommation consommation = vue.consommation();
        Cumuls cumuls = consommation.cumuls();
        return new SiteConsommationReponse(site.id(), site.code(), site.nom(), prestataireId(site),
                site.prestataire().map(PrestataireSiteFinanceVue::nom).orElse(null), vue.budgetId().orElse(null),
                vue.etat().map(Enum::name).orElse(null), consommation.budgetAnnuel(), consommation.budgetAuJour(), cumuls.realise(),
                cumuls.engage(), cumuls.aPayer(), cumuls.debours(), consommation.disponible(), consommation.ecart().orElse(null),
                consommation.statut().name(), vue.parts().budgets().stream().map(BudgetsApiMappeur::part).toList(),
                vue.parts().nonAttribue().realise(), vue.parts().nonAttribue().engage());
    }

    private static PartPrestataireReponse part(ConsommationVue.PartPrestataireVue vue) {
        ConsommationBudget.Consommation consommation = vue.consommation();
        return new PartPrestataireReponse(vue.budgetId(), vue.prestataire().prestataireId(), vue.prestataire().nom(), vue.periode().du(),
                vue.periode().au(), vue.etat().name(), consommation.budgetAnnuel(), consommation.budgetAuJour(),
                consommation.cumuls().realise(), consommation.cumuls().engage(), consommation.disponible(),
                consommation.ecart().orElse(null), consommation.statut().name());
    }

    private static UUID prestataireId(ReferencesBudgetsVue.SiteReferenceVue site) {
        return site.prestataire().map(PrestataireSiteFinanceVue::prestataireId).orElse(null);
    }

    private static IndicateursBudgetReponse indicateurs(ConsommationBudget.Consommation consommation) {
        Cumuls cumuls = consommation.cumuls();
        return new IndicateursBudgetReponse(consommation.budgetAnnuel(), consommation.budgetAuJour(), cumuls.realise(), cumuls.engage(),
                cumuls.aPayer(), cumuls.debours(), consommation.disponible(), consommation.ecart().orElse(null),
                consommation.statut().name());
    }

    private static SemainePrevisionnelleReponse semaine(PrevisionnelHebdomadaireVue.SemainePrevisionnelleVue vue) {
        CalculPrevisionnel.Facteurs facteurs = vue.facteurs();
        return new SemainePrevisionnelleReponse(vue.semaine().toString(), vue.semaine().du(), vue.semaine().au(),
                vue.montants().previsionnel(), vue.montants().calcule(), vue.saisi().orElse(null),
                vue.saisi().isPresent() ? SAISI : CALCULE, vue.montants().realise(), new FacteursPrevisionnelReponse(
                facteurs.presences(), facteurs.repasSansMenu(), facteurs.repasSansPrevision(), facteurs.recettesNonChiffrees(),
                facteurs.coutsPartiels()));
    }

    public static ImputationEnRepriseReponse imputation(ImputationEnEchecVue vue) {
        ImputationEnEchecVue.Suivi suivi = vue.suivi();
        return new ImputationEnRepriseReponse(vue.id(), vue.fait().genre(), vue.fait().source(), vue.fait().id(),
                vue.fait().reference().orElse(null), suivi.etat(), suivi.essais(), suivi.prochainEssai().orElse(null), suivi.dernierCode(),
                suivi.consigneeLe(), suivi.repriseLe().orElse(null));
    }
}
