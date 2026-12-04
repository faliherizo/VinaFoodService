package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ParametresTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ParametresTarificationRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.ParametresTarificationDepot;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa.ParametresTarificationJpa;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.sql.TarificationSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Paramètres de tarification du tenant, écrits sur la version lue (ADR 0040) : insertion sur la version 0 (sans effet si la ligne
 * existe), sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ParametresTarificationRepositoryAdaptateur implements ParametresTarificationRepository {

    private final ParametresTarificationDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresTarificationRepositoryAdaptateur(ParametresTarificationDepot depot, EntityManager entites,
                                                      PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresTarification> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(ParametresTarificationRepositoryAdaptateur::parametres);
    }

    @Override
    @Transactional
    public void enregistrer(ParametresTarification parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createNativeQuery(estPremiere ? TarificationSql.INSERTION_PARAMETRES
                : TarificationSql.MISE_A_JOUR_PARAMETRES);
        if (!estPremiere) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        Revision revision = parametres.revision();
        int ecrites = ecriture.setParameter("locataire", parametres.locataire().valeur())
                .setParameter("seuil", parametres.seuil().pourcentage()).setParameter("version", revision.version().numero())
                .setParameter("par", revision.auteur().map(Acteur::sujet).orElseThrow()).setParameter("le", revision.le())
                .executeUpdate();
        if (ecrites == 0) {
            throw concurrente(parametres.locataire());
        }
    }

    private RuntimeException concurrente(LocataireId locataire) {
        entites.clear();
        return charger(locataire).orElseGet(() -> ParametresTarification.parDefaut(locataire)).revision().concurrente();
    }

    static ParametresTarification parametres(ParametresTarificationJpa parametres) {
        return new ParametresTarification(new LocataireId(parametres.locataireId()), new SeuilVariation(parametres.seuilVariation()),
                new Revision(new VersionAgregat(parametres.version()), Optional.of(new Acteur(parametres.modifiePar())),
                        parametres.modifieLe()));
    }
}
