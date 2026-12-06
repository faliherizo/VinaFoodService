package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPopulariteRepository;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot.ParametresPopulariteDepot;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.ParametresPopulariteJpa;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.mappeur.PopularitePersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.sql.PrevisionSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Paramètres de la popularité du tenant, écrits sur la version lue (ADR 0040) : insertion sur la version 0 (sans effet si la ligne
 * existe), sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ParametresPopulariteRepositoryAdaptateur implements ParametresPopulariteRepository {

    private final ParametresPopulariteDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresPopulariteRepositoryAdaptateur(ParametresPopulariteDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresPopularite> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(PopularitePersistanceMappeur::parametres);
    }

    @Override
    @Transactional
    public void enregistrer(ParametresPopularite parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createNativeQuery(estPremiere ? PrevisionSql.INSERTION_PARAMETRES_POPULARITE
                : PrevisionSql.MISE_A_JOUR_PARAMETRES_POPULARITE);
        if (!estPremiere) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        ParametresPopulariteJpa.Reglage reglage = PopularitePersistanceMappeur.reglage(parametres);
        ParametresPopulariteJpa.Revision revision = PopularitePersistanceMappeur.revision(parametres);
        int ecrites = ecriture.setParameter("locataire", parametres.locataire().valeur()).setParameter("strategie", reglage.strategie())
                .setParameter("fenetre", reglage.fenetreJours()).setParameter("saison", reglage.ecartSaisonJours())
                .setParameter("minimum", reglage.minimumObservations()).setParameter("version", revision.version())
                .setParameter("par", revision.par()).setParameter("le", revision.le()).executeUpdate();
        if (ecrites == 0) {
            throw concurrente(parametres.locataire());
        }
    }

    private RuntimeException concurrente(LocataireId locataire) {
        entites.clear();
        return charger(locataire).orElseGet(() -> ParametresPopularite.parDefaut(locataire)).revision().concurrente();
    }
}
