package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.ParametresProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ParametresProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot.ParametresProductionDepot;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.mappeur.ProductionPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.sql.ProductionSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Paramètres de production du tenant, écrits sur la version lue (ADR 0040) : insertion sur la version 0 (sans effet si la ligne
 * existe), sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ParametresProductionRepositoryAdaptateur implements ParametresProductionRepository {

    private final ParametresProductionDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresProductionRepositoryAdaptateur(ParametresProductionDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresProduction> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(ProductionPersistanceMappeur::parametres);
    }

    @Override
    @Transactional
    public void enregistrer(ParametresProduction parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createNativeQuery(estPremiere ? ProductionSql.INSERTION_PARAMETRES : ProductionSql.MISE_A_JOUR_PARAMETRES);
        if (!estPremiere) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        Revision revision = parametres.revision();
        int ecrites = ecriture.setParameter("locataire", parametres.locataire().valeur())
                .setParameter("seuil", parametres.reglage().seuil().pourcentage())
                .setParameter("duree", parametres.reglage().conservation().jours())
                .setParameter("version", revision.version().numero()).setParameter("par", revision.auteur().orElseThrow().sujet())
                .setParameter("le", revision.le()).executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw charger(parametres.locataire()).orElseGet(() -> ParametresProduction.parDefaut(parametres.locataire())).revision()
                    .concurrente();
        }
    }
}
