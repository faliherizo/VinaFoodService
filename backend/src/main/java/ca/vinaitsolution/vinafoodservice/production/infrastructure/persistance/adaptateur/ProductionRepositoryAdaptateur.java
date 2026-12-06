package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Production;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot.ProductionDepot;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.mappeur.ProductionPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.sql.ProductionSql;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** Productions du tenant (ADR 0009) : une par repas et par mets, corrigée sur place par une écriture native unique. */
@Repository
public class ProductionRepositoryAdaptateur implements ProductionRepository {

    private final ProductionDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ProductionRepositoryAdaptateur(ProductionDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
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
        Production.Mets mets = production.mets();
        entites.createNativeQuery(ProductionSql.ENREGISTREMENT_PRODUCTION).setParameter("locataire", production.locataire().valeur())
                .setParameter("id", production.id().valeur()).setParameter("site", mets.repas().site().valeur())
                .setParameter("jour", mets.repas().jour()).setParameter("type", mets.repas().type().valeur())
                .setParameter("recette", mets.recette().valeur()).setParameter("nom", mets.nom())
                .setParameter("planifiee", production.quantites().planifiee().valeur())
                .setParameter("produite", production.quantites().produite().map(Quantite::valeur).orElse(null))
                .setParameter("servie", production.quantites().servie().map(Quantite::valeur).orElse(null))
                .setParameter("motif", production.motifEcart().map(Motif::valeur).orElse(null))
                .setParameter("par", production.saisie().par().sujet()).setParameter("le", production.saisie().le())
                .executeUpdate();
        entites.clear();
    }
}
