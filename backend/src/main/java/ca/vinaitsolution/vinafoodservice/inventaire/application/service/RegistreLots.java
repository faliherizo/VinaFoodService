package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ImputationsLots;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueConsommationLots;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.LotRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RaisonImputation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SoldeLot;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lots d'un site (EF-34 ; ADR 0132) : création à l'entrée ou sur un stock présent, consommation par une sortie selon la politique
 * configurée (premier périmé, premier sorti), passage au congélateur. Appelé sous le verrou du site, comme le journal.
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
    public void consommer(Ecriture ecriture, DenreeId denree, BigDecimal quantite, MouvementId mouvement) {
        List<SoldeLot> soldes = lots.soldes(ecriture.locataire(), ecriture.site(), denree);
        if (soldes.isEmpty()) {
            return;
        }
        lots.imputer(new ImputationsLots(ecriture, politique.consommer(quantite, soldes, mouvement)));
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
