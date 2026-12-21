package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ParametresFinanceLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TransfertLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ChargeInterneVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LotStockVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ChargeInterne;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosTransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresFinanceRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Doublure en mémoire des ports d'écriture et de lecture du module finance ; même contrat que PostgreSQL
 * ({@link RegistresFinanceContrat}). Les agrégats sont copiés à l'entrée et à la sortie, comme une base.
 */
public final class FinanceMemoire implements TransfertRepository, NumerosTransfertRepository, ParametresFinanceRepository, TransfertLecture,
        ParametresFinanceLecture {

    private final Map<Cle, TransfertIntersite> transferts = new HashMap<>();
    private final Map<Cle, ChargeInterne> charges = new HashMap<>();
    private final Map<String, Integer> compteurs = new HashMap<>();
    private final Map<LocataireId, ParametresFinance> parametres = new HashMap<>();

    private record Cle(LocataireId locataire, TransfertId transfert) {
    }

    @Override
    public synchronized void ajouter(TransfertIntersite transfert) {
        Cle cle = new Cle(transfert.locataire(), transfert.id());
        if (transferts.containsKey(cle) || transferts.values().stream().anyMatch(inscrit -> inscrit.locataire().equals(transfert.locataire())
                && inscrit.entete().numero().equals(transfert.entete().numero()))) {
            throw new IllegalStateException("transfert déjà inscrit");
        }
        transferts.put(cle, copie(transfert));
    }

    @Override
    public synchronized Optional<TransfertIntersite> charger(LocataireId locataire, TransfertId transfert) {
        return Optional.ofNullable(transferts.get(new Cle(locataire, transfert))).map(FinanceMemoire::copie);
    }

    @Override
    public synchronized void enregistrer(TransfertIntersite transfert, VersionAgregat versionLue, Optional<ChargeInterne> charge) {
        Cle cle = new Cle(transfert.locataire(), transfert.id());
        TransfertIntersite courant = transferts.get(cle);
        if (courant == null || !courant.revision().version().equals(versionLue)) {
            throw Optional.ofNullable(courant).map(TransfertIntersite::revision).orElse(transfert.revision()).concurrente();
        }
        transferts.put(cle, copie(transfert));
        charge.ifPresent(inscrite -> charges.put(cle, inscrite));
    }

    @Override
    public synchronized int prochain(LocataireId locataire, int annee) {
        return compteurs.merge(locataire.valeur() + "/" + annee, 1, Integer::sum);
    }

    @Override
    public synchronized Optional<ParametresFinance> charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire)).map(FinanceMemoire::copie);
    }

    @Override
    public synchronized void enregistrer(ParametresFinance nouveaux, VersionAgregat versionLue) {
        ParametresFinance courants = Optional.ofNullable(parametres.get(nouveaux.locataire()))
                .orElseGet(() -> ParametresFinance.parDefaut(nouveaux.locataire()));
        if (!courants.revision().version().equals(versionLue)) {
            throw courants.revision().concurrente();
        }
        parametres.put(nouveaux.locataire(), copie(nouveaux));
    }

    @Override
    public synchronized Page<TransfertVue> transferts(LocataireId locataire, CriteresTransferts criteres, Pagination pagination) {
        UUID site = criteres.site().valeur();
        Predicate<TransfertIntersite> retenu = switch (criteres.sens()) {
            case ENVOYES -> transfert -> transfert.entete().itineraire().emetteur().valeur().equals(site);
            case RECUS -> transfert -> transfert.entete().itineraire().beneficiaire().valeur().equals(site);
            case A_APPROUVER -> transfert -> transfert.entete().itineraire().emetteur().valeur().equals(site)
                    && transfert.etat() == EtatTransfert.A_APPROUVER;
        };
        List<TransfertVue> tous = transferts.values().stream().filter(transfert -> transfert.locataire().equals(locataire)).filter(retenu)
                .sorted(Comparator.comparing((TransfertIntersite transfert) -> transfert.envoi().le()).reversed()
                        .thenComparing(transfert -> transfert.id().valeur()))
                .map(this::vue).toList();
        List<TransfertVue> page = tous.stream().skip(pagination.decalage()).limit(pagination.taille()).toList();
        return new Page<>(page, pagination.page(), pagination.taille(), tous.size());
    }

    @Override
    public synchronized Optional<TransfertDetailVue> transfert(LocataireId locataire, TransfertId transfert) {
        return Optional.ofNullable(transferts.get(new Cle(locataire, transfert))).map(this::detail);
    }

    @Override
    public synchronized Optional<ParametresFinanceVue> parametres(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire)).map(trouves -> new ParametresFinanceVue(trouves.seuil().montant(),
                trouves.deviseTenue().code(), trouves.revision().version().numero()));
    }

    private TransfertVue vue(TransfertIntersite transfert) {
        Optional<LigneTransfert> premiere = transfert.lignes().stream().findFirst();
        TransfertVue.ResumeContenu contenu = new TransfertVue.ResumeContenu(premiere.map(ligne -> ligne.objet().nom()).orElse(""),
                premiere.map(ligne -> ligne.quantite().valeur()).orElse(BigDecimal.ZERO), premiere.flatMap(ligne -> ligne.objet().uniteId()),
                transfert.lignes().size());
        TransfertIntersite.Entete entete = transfert.entete();
        return new TransfertVue(transfert.id().valeur(), entete.numero().valeur(), new TransfertVue.Description(entete.nature().name(),
                entete.itineraire().emetteur().valeur(), entete.itineraire().beneficiaire().valeur(), entete.typeCharge().valeur(),
                transfert.etat().name(), contenu), new TransfertVue.Montants(transfert.valeur(), charge(transfert).map(ChargeInterne::montant)),
                transfert.envoi().le());
    }

    private TransfertDetailVue detail(TransfertIntersite transfert) {
        TransfertIntersite.Suivi suivi = transfert.suivi();
        TransfertDetailVue.Actes actes = new TransfertDetailVue.Actes(acte(transfert.envoi()), suivi.decision().acte().map(FinanceMemoire::acte),
                suivi.decision().motifRefus().map(Motif::valeur), suivi.reception().map(reception -> acte(reception.acte())),
                suivi.reception().flatMap(TransfertIntersite.Reception::motifEcart).map(Motif::valeur),
                new TransfertDetailVue.Annulation(suivi.annulation().map(annulation -> acte(annulation.acte())),
                        suivi.annulation().map(annulation -> annulation.motif().valeur())));
        List<TransfertDetailVue.LigneTransfertVue> lignes = transfert.lignes().stream().map(ligne -> new TransfertDetailVue.LigneTransfertVue(
                ligne.rang(), ligne.objet().id(), ligne.objet().nom(), ligne.objet().uniteId(),
                new TransfertDetailVue.Quantites(ligne.quantite().valeur(), ligne.quantiteRecue().map(Quantite::valeur)),
                new TransfertDetailVue.Valeurs(ligne.valorisation().coutUnitaire(), ligne.valorisation().valeur()),
                ligne.lots().stream().map(lot -> new LotStockVue(lot.lot(), lot.tracabilite().numero(), lot.tracabilite().peremption(),
                        lot.tracabilite().congeleLe(), lot.quantite().valeur())).toList())).toList();
        return new TransfertDetailVue(vue(transfert), lignes, actes, charge(transfert).map(charge -> new ChargeInterneVue(charge.id().valeur(),
                charge.montant(), charge.imputation().type().valeur(), charge.inscrite().le())), transfert.revision().version().numero());
    }

    private Optional<ChargeInterne> charge(TransfertIntersite transfert) {
        return Optional.ofNullable(charges.get(new Cle(transfert.locataire(), transfert.id())));
    }

    private static TransfertDetailVue.Acte acte(Acte acte) {
        return new TransfertDetailVue.Acte(acte.par().sujet(), acte.le());
    }

    private static TransfertIntersite copie(TransfertIntersite source) {
        return new TransfertIntersite(source.id(), source.locataire(), source.entete(),
                new TransfertIntersite.Contenu(source.envoi(), source.suivi(), source.lignes()));
    }

    private static ParametresFinance copie(ParametresFinance source) {
        return new ParametresFinance(source.locataire(), source.seuil(), source.deviseTenue(), source.revision());
    }
}
