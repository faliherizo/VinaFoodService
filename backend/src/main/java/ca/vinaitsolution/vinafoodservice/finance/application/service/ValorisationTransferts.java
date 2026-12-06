package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CoutsTransfert;
import ca.vinaitsolution.vinafoodservice.finance.application.port.StocksTransfert;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CoutMetsVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.MouvementStockVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PositionStockVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Valeur d'un transfert (ADR 0134, 0135) : des denrées valent le coût moyen pondéré de l'émetteur — estimé sur la position lue, puis
 * figé par la sortie d'inventaire sous le verrou du site ; des mets valent leur coût de revient par portion à l'émetteur, au jour de
 * l'expédition (un coût partiel ou absent est refusé : une charge interne n'est jamais sous-évaluée en silence). L'entrée au
 * bénéficiaire porte le coût unitaire de l'expédition.
 */
public class ValorisationTransferts {

    public static final String STOCK_INSUFFISANT = "finance.transfert.stock-insuffisant";
    public static final String COUT_INDISPONIBLE = "finance.transfert.cout-indisponible";

    private final StocksTransfert stocks;
    private final CoutsTransfert couts;
    private final Horloge horloge;

    public ValorisationTransferts(StocksTransfert stocks, CoutsTransfert couts, Horloge horloge) {
        this.stocks = stocks;
        this.couts = couts;
        this.horloge = horloge;
    }

    /**
     * Valorisation estimée de chaque ligne, dans l'ordre, pour décider de l'approbation.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur {@code lignes[i].quantite} (stock
     *                                                                                    insuffisant) ou {@code lignes[i].objetId}
     */
    public List<Valorisation> estimer(LocataireId locataire, EnvoiVerifie envoi) {
        SiteId emetteur = envoi.itineraire().emetteur();
        if (!envoi.nature().toucheLInventaire()) {
            return mets(locataire, emetteur, envoi.lignes());
        }
        Map<UUID, PositionStockVue> positions = stocks.positions(locataire, emetteur, identifiants(envoi.lignes()));
        ErreursValidation erreurs = new ErreursValidation();
        List<Valorisation> estimees = new ArrayList<>();
        for (int rang = 0; rang < envoi.lignes().size(); rang++) {
            EnvoiVerifie.LigneVerifiee ligne = envoi.lignes().get(rang);
            BigDecimal quantite = ligne.quantite().valeur();
            Optional<PositionStockVue> position = Optional.ofNullable(positions.get(ligne.objet().id()))
                    .filter(trouvee -> trouvee.quantite().compareTo(quantite) >= 0);
            if (position.isEmpty()) {
                erreurs.ajouter("lignes[" + rang + "].quantite", STOCK_INSUFFISANT);
            }
            estimees.add(Valorisation.de(quantite, position.map(PositionStockVue::coutMoyen).orElse(BigDecimal.ZERO)));
        }
        erreurs.verifier();
        return List.copyOf(estimees);
    }

    /**
     * Expédie : sortie de l'inventaire de l'émetteur (denrées) ou coût de revient du jour (mets) ; valorisations dans l'ordre des
     * lignes.
     */
    public List<Valorisation> expedier(TransfertIntersite transfert, Acte acte) {
        List<EnvoiVerifie.LigneVerifiee> lignes = transfert.lignes().stream()
                .map(ligne -> new EnvoiVerifie.LigneVerifiee(ligne.objet(), ligne.quantite())).toList();
        SiteId emetteur = transfert.entete().itineraire().emetteur();
        if (transfert.entete().nature() != NatureTransfert.DENREES) {
            return mets(transfert.locataire(), emetteur, lignes);
        }
        List<StocksTransfert.LigneStock> sorties = lignes.stream().map(ligne -> new StocksTransfert.LigneStock(ligne.objet().id(),
                ligne.quantite().valeur(), Optional.empty())).toList();
        Map<UUID, MouvementStockVue> ecrits = stocks.sortir(transfert.locataire(),
                new StocksTransfert.Jambe(emetteur, transfert.id(), acte, sorties)).stream()
                .collect(Collectors.toMap(MouvementStockVue::denreeId, Function.identity()));
        return lignes.stream().map(ligne -> ecrits.get(ligne.objet().id()))
                .map(ecrit -> new Valorisation(ecrit.coutUnitaire(), ecrit.valeur())).toList();
    }

    /** Entrée au bénéficiaire des denrées reçues (quantité non nulle), au coût unitaire de l'expédition ; rien pour des mets. */
    public void entrer(TransfertIntersite transfert, Acte acte) {
        if (!transfert.entete().nature().toucheLInventaire()) {
            return;
        }
        List<StocksTransfert.LigneStock> entrees = transfert.lignes().stream()
                .filter(ligne -> ligne.quantiteRecue().filter(recue -> recue.valeur().signum() > 0).isPresent())
                .map(ValorisationTransferts::entree).toList();
        if (!entrees.isEmpty()) {
            stocks.entrer(transfert.locataire(), new StocksTransfert.Jambe(transfert.entete().itineraire().beneficiaire(), transfert.id(),
                    acte, entrees));
        }
    }

    private static StocksTransfert.LigneStock entree(LigneTransfert ligne) {
        return new StocksTransfert.LigneStock(ligne.objet().id(), ligne.quantiteRecue().orElseThrow().valeur(),
                Optional.of(ligne.valorisation().coutUnitaire()));
    }

    private List<Valorisation> mets(LocataireId locataire, SiteId emetteur, List<EnvoiVerifie.LigneVerifiee> lignes) {
        Map<UUID, CoutMetsVue> connus = couts.coutsParPortion(locataire, emetteur, horloge.aujourdhui(), identifiants(lignes));
        ErreursValidation erreurs = new ErreursValidation();
        List<Valorisation> valorisees = new ArrayList<>();
        for (int rang = 0; rang < lignes.size(); rang++) {
            EnvoiVerifie.LigneVerifiee ligne = lignes.get(rang);
            Optional<CoutMetsVue> cout = Optional.ofNullable(connus.get(ligne.objet().id())).filter(trouve -> !trouve.estPartiel());
            if (cout.isEmpty()) {
                erreurs.ajouter("lignes[" + rang + "].objetId", COUT_INDISPONIBLE);
            }
            valorisees.add(Valorisation.de(ligne.quantite().valeur(), cout.map(CoutMetsVue::coutParPortion).orElse(BigDecimal.ZERO)));
        }
        erreurs.verifier();
        return List.copyOf(valorisees);
    }

    private static Set<UUID> identifiants(List<EnvoiVerifie.LigneVerifiee> lignes) {
        return lignes.stream().map(ligne -> ligne.objet().id()).collect(Collectors.toSet());
    }
}
