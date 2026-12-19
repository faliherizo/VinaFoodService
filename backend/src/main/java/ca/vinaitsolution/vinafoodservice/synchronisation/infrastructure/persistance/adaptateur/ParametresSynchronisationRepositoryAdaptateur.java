package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.entite.ParametresSynchronisation;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.ParametresSynchronisationRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.depot.ParametresSynchronisationDepot;
import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.jpa.ParametresSynchronisationJpa;
import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.sql.SynchronisationSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Paramètres de la synchronisation du tenant, écrits sur la version lue (ADR 0040) : insertion sur la version 0 (sans effet si la
 * ligne existe), sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ParametresSynchronisationRepositoryAdaptateur implements ParametresSynchronisationRepository {

    private final ParametresSynchronisationDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresSynchronisationRepositoryAdaptateur(ParametresSynchronisationDepot depot, EntityManager entites,
                                                         PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresSynchronisation> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(ligne -> parametres(locataire, ligne));
    }

    @Override
    @Transactional
    public void enregistrer(ParametresSynchronisation parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createNativeQuery(estPremiere ? SynchronisationSql.INSERTION_PARAMETRES
                : SynchronisationSql.MISE_A_JOUR_PARAMETRES);
        if (!estPremiere) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        Revision revision = parametres.revision();
        int ecrites = ecriture.setParameter("locataire", parametres.locataire().valeur())
                .setParameter("duree", parametres.duree().heures()).setParameter("version", revision.version().numero())
                .setParameter("par", revision.auteur().orElseThrow().sujet()).setParameter("le", revision.le()).executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw charger(parametres.locataire()).orElseGet(() -> ParametresSynchronisation.parDefaut(parametres.locataire()))
                    .revision().concurrente();
        }
    }

    private static ParametresSynchronisation parametres(LocataireId locataire, ParametresSynchronisationJpa ligne) {
        return new ParametresSynchronisation(locataire, new DureeHorsLigne(ligne.dureeHorsLigneHeures()), new Revision(
                new VersionAgregat(ligne.version()), ligne.modifiePar().map(Acteur::new), ligne.modifieLe()));
    }
}
