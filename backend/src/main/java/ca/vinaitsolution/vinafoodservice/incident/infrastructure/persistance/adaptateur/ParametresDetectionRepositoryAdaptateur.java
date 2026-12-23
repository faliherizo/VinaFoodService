package ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.ParametresDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.ParametresDetectionRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RegleDetection;
import ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.depot.ParametresDetectionDepot;
import ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.jpa.ParametresDetectionJpa;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Règles de détection du tenant sur Spring Data JPA (ADR 0009), écrites sur la version lue (ADR 0040) : insertion sur la version 0
 * (sans effet si la ligne existe), sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ParametresDetectionRepositoryAdaptateur implements ParametresDetectionRepository {

    private final ParametresDetectionDepot depot;
    private final PorteeLocataire portee;

    public ParametresDetectionRepositoryAdaptateur(ParametresDetectionDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresDetection> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(ligne -> parametres(locataire, ligne));
    }

    @Override
    @Transactional
    public void enregistrer(ParametresDetection parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        Revision revision = parametres.revision();
        ParametresDetectionJpa ligne = new ParametresDetectionJpa(parametres.locataire().valeur(),
                regle(parametres.reglages().echecsAuthentification()), regle(parametres.reglages().exports()),
                new ParametresDetectionJpa.Revision(revision.version().numero(), revision.auteur().orElseThrow().sujet(), revision.le()));
        int ecrites = versionLue.equals(VersionAgregat.INITIALE) ? depot.inserer(ligne) : depot.mettreAJour(ligne, versionLue.numero());
        if (ecrites == 0) {
            throw depot.findByLocataireId(parametres.locataire().valeur()).map(lue -> revision(lue.revision()))
                    .orElseGet(() -> new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH)).concurrente();
        }
    }

    private static ParametresDetectionJpa.Regle regle(RegleDetection regle) {
        return new ParametresDetectionJpa.Regle(regle.seuil(), (int) regle.fenetre().toMinutes());
    }

    private static RegleDetection regle(ParametresDetectionJpa.Regle regle) {
        return new RegleDetection(regle.seuil(), Duration.ofMinutes(regle.fenetreMinutes()));
    }

    private static Revision revision(ParametresDetectionJpa.Revision revision) {
        return new Revision(new VersionAgregat(revision.version()), Optional.of(new Acteur(revision.par())), revision.le());
    }

    private static ParametresDetection parametres(LocataireId locataire, ParametresDetectionJpa ligne) {
        return new ParametresDetection(locataire, new ParametresDetection.Reglages(regle(ligne.echecs()), regle(ligne.exports())),
                revision(ligne.revision()));
    }
}
