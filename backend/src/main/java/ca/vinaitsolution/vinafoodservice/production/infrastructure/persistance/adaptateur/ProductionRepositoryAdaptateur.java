package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Production;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot.ProductionDepot;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.mappeur.ProductionPersistanceMappeur;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** Productions du tenant (ADR 0009) : une par repas et par mets, corrigée sur place par une écriture unique. */
@Repository
public class ProductionRepositoryAdaptateur implements ProductionRepository {

    private final ProductionDepot depot;
    private final PorteeLocataire portee;

    public ProductionRepositoryAdaptateur(ProductionDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Production> duJour(LocataireId locataire, SiteId site, LocalDate jour) {
        portee.appliquer(locataire);
        return depot.findFirst1000ByLocataireIdAndSiteIdAndJourOrderByTypeRepasIdAscNomMetsAscIdAsc(locataire.valeur(), site.valeur(),
                jour).stream().map(ProductionPersistanceMappeur::production).toList();
    }

    @Override
    @Transactional
    public void enregistrer(Production production) {
        portee.appliquer(production.locataire());
        depot.enregistrer(ProductionPersistanceMappeur.enregistrement(production));
    }
}
