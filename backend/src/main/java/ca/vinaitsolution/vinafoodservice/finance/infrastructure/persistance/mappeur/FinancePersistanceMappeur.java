package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ChargeInterneVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LotStockVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Itineraire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LotTransfere;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ObjetTransfere;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilApprobation;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TypeChargeInterneId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.ChargeInterneJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.LigneTransfertJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.LotTransfertJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.ParametresFinanceJpa;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.TransfertJpa;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Traductions entre les lignes JPA et l'agrégat ou les vues du module finance. */
public final class FinancePersistanceMappeur {

    private FinancePersistanceMappeur() {
    }

    public static TransfertIntersite transfert(TransfertJpa ligne, List<LigneTransfertJpa> lignes, List<LotTransfertJpa> lots) {
        TransfertIntersite.Entete entete = new TransfertIntersite.Entete(new NumeroTransfert(ligne.numero()),
                NatureTransfert.valueOf(ligne.nature()), new Itineraire(new SiteId(ligne.siteEmetteurId()),
                new SiteId(ligne.siteBeneficiaireId())), new TypeChargeInterneId(ligne.typeChargeId()));
        TransfertIntersite.Suivi suivi = new TransfertIntersite.Suivi(EtatTransfert.valueOf(ligne.etat()),
                new Revision(new VersionAgregat(ligne.version()), Optional.of(new Acteur(ligne.modifiePar())), ligne.modifieLe()),
                Optional.ofNullable(ligne.expedieLe()), decision(ligne), reception(ligne), annulation(ligne));
        Map<Integer, List<LotTransfertJpa>> parLigne = lots.stream().collect(Collectors.groupingBy(LotTransfertJpa::rang));
        return new TransfertIntersite(new TransfertId(ligne.id()), new LocataireId(ligne.locataireId()), entete,
                new TransfertIntersite.Contenu(new Acte(new Acteur(ligne.envoyePar()), ligne.envoyeLe()), suivi,
                        lignes.stream().map(lue -> ligne(lue, parLigne.getOrDefault(lue.rang(), List.of()))).toList()));
    }

    private static Optional<TransfertIntersite.Annulation> annulation(TransfertJpa ligne) {
        return acte(ligne.annulePar(), ligne.annuleLe()).map(acte -> new TransfertIntersite.Annulation(acte,
                new Motif(ligne.motifAnnulation())));
    }

    private static TransfertIntersite.Decision decision(TransfertJpa ligne) {
        return new TransfertIntersite.Decision(acte(ligne.decidePar(), ligne.decideLe()),
                Optional.ofNullable(ligne.motifRefus()).map(Motif::new));
    }

    private static Optional<TransfertIntersite.Reception> reception(TransfertJpa ligne) {
        return acte(ligne.recuPar(), ligne.recuLe()).map(acte -> new TransfertIntersite.Reception(acte,
                Optional.ofNullable(ligne.motifEcart()).map(Motif::new)));
    }

    private static Optional<Acte> acte(String par, Instant le) {
        return Optional.ofNullable(par).map(sujet -> new Acte(new Acteur(sujet), le));
    }

    private static LigneTransfert ligne(LigneTransfertJpa ligne, List<LotTransfertJpa> lots) {
        return new LigneTransfert(ligne.rang(), new ObjetTransfere(ligne.objetId(), ligne.objetNom(), Optional.ofNullable(ligne.uniteId())),
                new Quantite(ligne.quantite()), new Valorisation(ligne.coutUnitaire(), ligne.valeur()),
                Optional.ofNullable(ligne.quantiteRecue()).map(Quantite::new), lots.stream().map(lot -> new LotTransfere(lot.lotId(),
                new LotTransfere.Tracabilite(Optional.ofNullable(lot.numero()), Optional.ofNullable(lot.peremption()),
                        Optional.ofNullable(lot.congeleLe())), new Quantite(lot.quantite()))).toList());
    }

    /** Vue listée : contenu résumé par la première ligne, charge interne inscrite le cas échéant. */
    public static TransfertVue vue(TransfertJpa ligne, List<LigneTransfertJpa> lignes, Optional<ChargeInterneJpa> charge) {
        Optional<LigneTransfertJpa> premiere = lignes.stream().findFirst();
        TransfertVue.ResumeContenu contenu = new TransfertVue.ResumeContenu(premiere.map(LigneTransfertJpa::objetNom).orElse(""),
                premiere.map(LigneTransfertJpa::quantite).orElse(BigDecimal.ZERO), premiere.map(LigneTransfertJpa::uniteId),
                lignes.size());
        BigDecimal valeur = lignes.stream().map(LigneTransfertJpa::valeur).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        return new TransfertVue(ligne.id(), ligne.numero(), new TransfertVue.Description(ligne.nature(), ligne.siteEmetteurId(),
                ligne.siteBeneficiaireId(), ligne.typeChargeId(), ligne.etat(), contenu),
                new TransfertVue.Montants(valeur, charge.map(ChargeInterneJpa::montant)), ligne.envoyeLe());
    }

    /** Lignes et parts de lots d'un transfert lu. */
    public record LignesLues(List<LigneTransfertJpa> lignes, List<LotTransfertJpa> lots) {
    }

    public static TransfertDetailVue detail(TransfertJpa ligne, LignesLues lues, Optional<ChargeInterneJpa> charge) {
        TransfertDetailVue.Actes actes = new TransfertDetailVue.Actes(new TransfertDetailVue.Acte(ligne.envoyePar(), ligne.envoyeLe()),
                acteVue(ligne.decidePar(), ligne.decideLe()), Optional.ofNullable(ligne.motifRefus()), acteVue(ligne.recuPar(), ligne.recuLe()),
                Optional.ofNullable(ligne.motifEcart()), new TransfertDetailVue.Annulation(acteVue(ligne.annulePar(), ligne.annuleLe()),
                Optional.ofNullable(ligne.motifAnnulation())));
        Map<Integer, List<LotTransfertJpa>> parLigne = lues.lots().stream().collect(Collectors.groupingBy(LotTransfertJpa::rang));
        List<LigneTransfertJpa> lignes = lues.lignes();
        return new TransfertDetailVue(vue(ligne, lignes, charge), lignes.stream()
                .map(lue -> ligneVue(lue, parLigne.getOrDefault(lue.rang(), List.of()))).toList(), actes,
                charge.map(trouvee -> new ChargeInterneVue(trouvee.id(), trouvee.montant(), trouvee.typeChargeId(), trouvee.inscriteLe())),
                ligne.version());
    }

    private static Optional<TransfertDetailVue.Acte> acteVue(String par, Instant le) {
        return Optional.ofNullable(par).map(sujet -> new TransfertDetailVue.Acte(sujet, le));
    }

    private static TransfertDetailVue.LigneTransfertVue ligneVue(LigneTransfertJpa ligne, List<LotTransfertJpa> lots) {
        return new TransfertDetailVue.LigneTransfertVue(ligne.rang(), ligne.objetId(), ligne.objetNom(), Optional.ofNullable(ligne.uniteId()),
                new TransfertDetailVue.Quantites(ligne.quantite(), Optional.ofNullable(ligne.quantiteRecue())),
                new TransfertDetailVue.Valeurs(ligne.coutUnitaire(), ligne.valeur()), lots.stream().map(lot -> new LotStockVue(lot.lotId(),
                Optional.ofNullable(lot.numero()), Optional.ofNullable(lot.peremption()), Optional.ofNullable(lot.congeleLe()),
                lot.quantite())).toList());
    }

    public static ParametresFinance parametres(ParametresFinanceJpa ligne) {
        return new ParametresFinance(new LocataireId(ligne.locataireId()), new SeuilApprobation(Optional.ofNullable(ligne.seuilApprobation())),
                new Devise(ligne.deviseTenue()), new Revision(new VersionAgregat(ligne.version()), Optional.of(new Acteur(ligne.modifiePar())), ligne.modifieLe()));
    }

    public static ParametresFinanceVue parametresVue(ParametresFinanceJpa ligne) {
        return new ParametresFinanceVue(Optional.ofNullable(ligne.seuilApprobation()), ligne.deviseTenue(), ligne.version());
    }
}
