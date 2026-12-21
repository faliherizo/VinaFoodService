package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ImputationsLots;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueConsommationDesignee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueConsommationLots;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.LotRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PartLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RaisonImputation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SoldeLot;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lots d'un site (EF-34 ; ADR 0132, ADR 0185) : création à l'entrée ou sur un stock présent, consommation par une sortie — lots
 * désignés d'abord, puis la politique configurée (premier périmé, premier sorti) —, passage au congélateur, réception et retour d'un
 * transfert. Appelé sous le verrou du site, comme le journal.
 */
public class RegistreLots {

    private final LotRepository lots;
    private final PolitiqueConsommationLots politique;
    private final GenerateurIdentifiant identifiants;

    public RegistreLots(LotRepository lots, PolitiqueConsommationLots politique, GenerateurIdentifiant identifiants) {
        this.lots = lots;
        this.politique = politique;
        this.identifiants = identifiants;
    }

    public LotId nouvelIdentifiant() {
        return new LotId(identifiants.nouveau());
    }

    /** Ajoute le lot et sa quantité initiale, rattachée au mouvement d'entrée s'il y en a un. */
    public void creer(Lot lot, BigDecimal quantite, Optional<MouvementId> mouvement) {
        lots.ajouter(lot);
        lots.imputer(new ImputationsLots(lot.creation(), List.of(new ImputationLot(lot.id(), quantite, RaisonImputation.CREATION, mouvement))));
    }

    /** Une sortie de {@code quantite} (positive) consomme les lots de la denrée ; le reste sort du stock hors lot. */
    public List<ImputationLot> consommer(Ecriture ecriture, DenreeId denree, BigDecimal quantite, MouvementId mouvement) {
        return consommer(ecriture, new Sortie(denree, quantite, mouvement), List.of());
    }

    /** Denrée, quantité sortie (positive) et mouvement du journal qui la sort. */
    public record Sortie(DenreeId denree, BigDecimal quantite, MouvementId mouvement) {
    }

    /**
     * Une sortie consomme d'abord les lots désignés, puis les autres lots selon la politique configurée (VF-58, ADR 0185) ; le reste
     * sort du stock hors lot. Rend les imputations écrites.
     *
     * @throws ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.LotInsuffisant si un lot désigné manque
     */
    public List<ImputationLot> consommer(Ecriture ecriture, Sortie sortie, List<PartLot> designes) {
        List<SoldeLot> soldes = lots.soldes(ecriture.locataire(), ecriture.site(), sortie.denree());
        List<ImputationLot> imputations = new PolitiqueConsommationDesignee(designes, politique).consommer(sortie.quantite(), soldes,
                sortie.mouvement());
        if (!imputations.isEmpty()) {
            lots.imputer(new ImputationsLots(ecriture, imputations));
        }
        return imputations;
    }

    /**
     * Le site bénéficiaire reçoit, pour chaque lot d'origine, un lot qui en hérite (numéro, péremption, congélation), rattaché au
     * mouvement d'entrée (VF-58, ADR 0185).
     *
     * @throws IllegalArgumentException si un lot d'origine est inconnu du tenant ou d'une autre denrée
     */
    public void recevoir(Ecriture reception, DenreeId denree, List<PartLot> origines, MouvementId mouvement) {
        for (PartLot part : origines) {
            Lot origine = lots.lot(reception.locataire(), part.lot()).filter(lot -> lot.denree().equals(denree))
                    .orElseThrow(() -> new IllegalArgumentException("lot d'origine inconnu pour cette denrée"));
            creer(origine.transferer(nouvelIdentifiant(), reception), part.quantite(), Optional.of(mouvement));
        }
    }

    /**
     * Retour d'un transfert annulé (VF-58, ADR 0185) : chaque lot sorti retrouve sa quantité, rattachée au mouvement du retour.
     *
     * @throws IllegalArgumentException si un lot est inconnu, d'un autre site ou d'une autre denrée
     */
    public void restituer(Ecriture retour, DenreeId denree, List<PartLot> parts, MouvementId mouvement) {
        List<ImputationLot> imputations = new ArrayList<>();
        for (PartLot part : parts) {
            lots.lot(retour.locataire(), part.lot()).filter(lot -> lot.denree().equals(denree) && lot.creation().site().equals(retour.site()))
                    .orElseThrow(() -> new IllegalArgumentException("lot inconnu du site émetteur pour cette denrée"));
            imputations.add(new ImputationLot(part.lot(), part.quantite(), RaisonImputation.MOUVEMENT, Optional.of(mouvement)));
        }
        if (!imputations.isEmpty()) {
            lots.imputer(new ImputationsLots(retour, imputations));
        }
    }

    /** Le lot congelé reçoit la quantité, retirée de son lot d'origine s'il en a un. */
    public void congeler(Lot congele, BigDecimal quantite) {
        lots.ajouter(congele);
        List<ImputationLot> imputations = new ArrayList<>();
        congele.parent().ifPresent(parent -> imputations.add(new ImputationLot(parent, quantite.negate(), RaisonImputation.CONGELATION,
                Optional.empty())));
        imputations.add(new ImputationLot(congele.id(), quantite, RaisonImputation.CONGELATION, Optional.empty()));
        lots.imputer(new ImputationsLots(congele.creation(), imputations));
    }

    public Optional<Lot> lot(LocataireId locataire, LotId lot) {
        return lots.lot(locataire, lot);
    }

    public BigDecimal restant(LocataireId locataire, LotId lot) {
        return lots.restant(locataire, lot);
    }

    /** Stock de la denrée qu'aucun lot ne porte : la position moins les restants de ses lots, jamais négatif. */
    public BigDecimal horsLot(LocataireId locataire, SiteId site, DenreeId denree, BigDecimal position) {
        BigDecimal lote = lots.soldes(locataire, site, denree).stream().map(SoldeLot::restant).reduce(BigDecimal.ZERO, BigDecimal::add);
        return position.subtract(lote).max(BigDecimal.ZERO);
    }
}
