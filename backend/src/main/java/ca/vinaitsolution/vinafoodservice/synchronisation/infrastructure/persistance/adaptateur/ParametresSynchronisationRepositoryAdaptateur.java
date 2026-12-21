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
import jakarta.persistence.EntityManager;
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
    private final PorteeLocataire portee;

    public ParametresSynchronisationRepositoryAdaptateur(ParametresSynchronisationDepot depot, EntityManager entites,
                                                         PorteeLocataire portee) {
        this.depot = depot;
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
        Revision revision = parametres.revision();
        ParametresSynchronisationJpa ligne = new ParametresSynchronisationJpa(parametres.locataire().valeur(), parametres.duree().heures(),
                new ParametresSynchronisationJpa.Revision(revision.version().numero(), revision.auteur().orElseThrow().sujet(), revision.le()));
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        int ecrites = estPremiere ? depot.inserer(ligne) : depot.mettreAJour(ligne, versionLue.numero());
        if (ecrites == 0) {
            throw charger(parametres.locataire()).orElseGet(() -> ParametresSynchronisation.parDefaut(parametres.locataire()))
                    .revision().concurrente();
        }
    }

    private static ParametresSynchronisation parametres(LocataireId locataire, ParametresSynchronisationJpa ligne) {
        return new ParametresSynchronisation(locataire, new DureeHorsLigne(ligne.dureeHorsLigneHeures()), new Revision(
                new VersionAgregat(ligne.version()), ligne.modifiePar().map(Acteur::new), ligne.modifieLe()));
    }
}
