package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LotStockVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.MouvementStockVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PositionStockVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Couche anticorruption vers l'inventaire (port publié {@code inventaire.TransfertsInventaire}, ADR 0134) : positions du site émetteur,
 * puis la sortie et l'entrée d'un transfert de denrées, chacune sous le verrou de son seul site.
 */
public interface StocksTransfert {

    /** Positions des denrées au site ; une denrée sans mouvement est absente. */
    Map<UUID, PositionStockVue> positions(LocataireId locataire, SiteId site, Set<UUID> denrees);

    /** Lots en stock d'une denrée au site, premier périmé d'abord (au plus 100) : ce que l'émetteur peut désigner (VF-58). */
    List<LotStockVue> lots(LocataireId locataire, SiteId site, DenreeId denree);

    /**
     * Sortie au site émetteur, au coût moyen pondéré (ADR 0124), dans l'ordre des lignes : les lots désignés d'abord, puis premier
     * périmé, premier sorti ; chaque mouvement nomme les lots sortis (ADR 0185).
     */
    List<MouvementStockVue> sortir(LocataireId locataire, Jambe jambe);

    /** Entrée au site bénéficiaire au coût unitaire de chaque ligne ; chaque lot d'origine y crée un lot qui en hérite. */
    List<MouvementStockVue> entrer(LocataireId locataire, Jambe jambe);

    /** Retour à l'émetteur d'un transfert annulé, au coût unitaire de la sortie ; chaque lot sorti retrouve sa part (ADR 0185). */
    List<MouvementStockVue> retourner(LocataireId locataire, Jambe jambe);

    /** Site, transfert d'origine, acte (qui, quand) et lignes. */
    record Jambe(SiteId site, TransfertId transfert, Acte acte, List<LigneStock> lignes) {

        public Jambe {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(transfert, "transfert");
            Objects.requireNonNull(acte, "acte");
            lignes = List.copyOf(lignes);
        }
    }

    /** Denrée, quantité positive en unité principale, coût unitaire (pour une entrée ou un retour) et parts de lots. */
    record LigneStock(UUID denreeId, BigDecimal quantite, Optional<BigDecimal> coutUnitaire, List<PartLot> lots) {

        public LigneStock {
            lots = List.copyOf(lots);
        }
    }

    /** Lot et quantité positive. */
    record PartLot(UUID lot, BigDecimal quantite) {
    }
}
