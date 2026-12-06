package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresQuantitesRepository;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot.ParametresQuantitesDepot;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.ParametresQuantitesJpa;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.mappeur.QuantitesPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.sql.PrevisionSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Paramètres des quantités recommandées du tenant, écrits sur la version lue (ADR 0040) : insertion sur la version 0 (sans effet si
 * la ligne existe), sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ParametresQuantitesRepositoryAdaptateur implements ParametresQuantitesRepository {

    private final ParametresQuantitesDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresQuantitesRepositoryAdaptateur(ParametresQuantitesDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresQuantites> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(QuantitesPersistanceMappeur::parametres);
    }

    @Override
    @Transactional
    public void enregistrer(ParametresQuantites parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createNativeQuery(estPremiere ? PrevisionSql.INSERTION_PARAMETRES_QUANTITES
                : PrevisionSql.MISE_A_JOUR_PARAMETRES_QUANTITES);
        if (!estPremiere) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        ParametresQuantitesJpa.Reglage reglage = QuantitesPersistanceMappeur.reglage(parametres);
        ParametresQuantitesJpa.Revision revision = QuantitesPersistanceMappeur.revision(parametres);
        int ecrites = ecriture.setParameter("locataire", parametres.locataire().valeur()).setParameter("strategie", reglage.strategie())
                .setParameter("fenetre", reglage.fenetreJours()).setParameter("minimum", reglage.minimumObservations())
                .setParameter("deduire", reglage.deduireSurplus()).setParameter("version", revision.version())
                .setParameter("par", revision.par()).setParameter("le", revision.le()).executeUpdate();
        if (ecrites == 0) {
            throw concurrente(parametres.locataire());
        }
    }

    private RuntimeException concurrente(LocataireId locataire) {
        entites.clear();
        return charger(locataire).orElseGet(() -> ParametresQuantites.parDefaut(locataire)).revision().concurrente();
    }
}
