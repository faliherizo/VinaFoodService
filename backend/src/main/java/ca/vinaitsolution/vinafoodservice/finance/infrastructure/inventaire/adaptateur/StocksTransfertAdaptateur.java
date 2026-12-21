package ca.vinaitsolution.vinafoodservice.finance.infrastructure.inventaire.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.StocksTransfert;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LotStockVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.MouvementStockVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PositionStockVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.TransfertsInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotTransfertVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.MouvementTransfertVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Couche anticorruption vers le port publié {@link TransfertsInventaire} : aucun type de l'inventaire ne traverse la frontière. */
@Component
public class StocksTransfertAdaptateur implements StocksTransfert {

    private final TransfertsInventaire inventaire;

    public StocksTransfertAdaptateur(TransfertsInventaire inventaire) {
        this.inventaire = inventaire;
    }

    @Override
    public Map<UUID, PositionStockVue> positions(LocataireId locataire, SiteId site, Set<UUID> denrees) {
        return inventaire.positions(locataire, site.valeur().toString(), denrees).stream()
                .map(position -> new PositionStockVue(position.denreeId(), position.quantite(), position.coutMoyen()))
                .collect(Collectors.toUnmodifiableMap(PositionStockVue::denreeId, Function.identity()));
    }

    @Override
    public List<LotStockVue> lots(LocataireId locataire, SiteId site, DenreeId denree) {
        return inventaire.lots(locataire, new TransfertsInventaire.LotsDemandes(site.valeur().toString(), denree.valeur())).stream().map(StocksTransfertAdaptateur::lot).toList();
    }

    @Override
    public List<MouvementStockVue> sortir(LocataireId locataire, Jambe jambe) {
        return vues(inventaire.sortir(locataire, jambe(jambe)));
    }

    @Override
    public List<MouvementStockVue> entrer(LocataireId locataire, Jambe jambe) {
        return vues(inventaire.entrer(locataire, jambe(jambe)));
    }

    @Override
    public List<MouvementStockVue> retourner(LocataireId locataire, Jambe jambe) {
        return vues(inventaire.retourner(locataire, jambe(jambe)));
    }

    private static TransfertsInventaire.Jambe jambe(Jambe jambe) {
        return new TransfertsInventaire.Jambe(jambe.site().valeur().toString(), jambe.transfert().valeur(), jambe.acte().par(),
                jambe.acte().le(), jambe.lignes().stream().map(ligne -> new TransfertsInventaire.LigneJambe(ligne.denreeId(),
                ligne.quantite(), ligne.coutUnitaire(), ligne.lots().stream().map(part -> new TransfertsInventaire.LotJambe(part.lot(),
                part.quantite())).toList())).toList());
    }

    private static List<MouvementStockVue> vues(List<MouvementTransfertVue> ecrits) {
        return ecrits.stream().map(ecrit -> new MouvementStockVue(ecrit.denreeId(), ecrit.quantite(), ecrit.coutUnitaire(),
                ecrit.valeur(), ecrit.lots().stream().map(StocksTransfertAdaptateur::lot).toList())).toList();
    }

    private static LotStockVue lot(LotTransfertVue lot) {
        return new LotStockVue(lot.lot(), lot.numero(), lot.peremption(), lot.congeleLe(), lot.quantite());
    }
}
