package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ImputationsLots;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.LotRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SoldeLot;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Lots et imputations en mémoire, en ajout seul comme les tables ; une imputation d'un lot inconnu du tenant est refusée. */
public class LotRepositoryMemoire implements LotRepository {

    private record Cle(LocataireId locataire, LotId lot) {
    }

    private record Imputation(LocataireId locataire, ImputationLot imputation) {
    }

    private final Map<Cle, Lot> lots = new LinkedHashMap<>();
    private final List<Imputation> imputations = new ArrayList<>();

    @Override
    public synchronized void ajouter(Lot lot) {
        lots.put(new Cle(lot.creation().locataire(), lot.id()), lot);
    }

    @Override
    public synchronized void imputer(ImputationsLots ecrites) {
        LocataireId locataire = ecrites.ecriture().locataire();
        for (ImputationLot imputation : ecrites.imputations()) {
            if (!lots.containsKey(new Cle(locataire, imputation.lot()))) {
                throw new IllegalArgumentException("lot inconnu du tenant : " + imputation.lot().valeur());
            }
        }
        ecrites.imputations().forEach(imputation -> imputations.add(new Imputation(locataire, imputation)));
    }

    @Override
    public synchronized Optional<Lot> lot(LocataireId locataire, LotId lot) {
        return Optional.ofNullable(lots.get(new Cle(locataire, lot)));
    }

    @Override
    public synchronized BigDecimal restant(LocataireId locataire, LotId lot) {
        return imputations.stream().filter(ligne -> ligne.locataire().equals(locataire) && ligne.imputation().lot().equals(lot))
                .map(ligne -> ligne.imputation().quantite()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public synchronized List<SoldeLot> soldes(LocataireId locataire, SiteId site, DenreeId denree) {
        return lots.values().stream().filter(lot -> lot.creation().locataire().equals(locataire) && lot.creation().site().equals(site)
                        && lot.denree().equals(denree))
                .map(lot -> new SoldeLot(lot.id(), lot.caracteristiques().peremption(), lot.creation().le(), restant(locataire, lot.id())))
                .filter(solde -> solde.restant().signum() > 0).toList();
    }
}
