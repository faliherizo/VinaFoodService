package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPrevisionRepository;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot.ParametresPrevisionDepot;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.ParametresPrevisionJpa;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.mappeur.PresencesFacteursPersistanceMappeur;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Paramètres de prévision du tenant, écrits sur la version lue (ADR 0040) : insertion sur la version 0 (sans effet si la ligne
 * existe), sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ParametresPrevisionRepositoryAdaptateur implements ParametresPrevisionRepository {

    private final ParametresPrevisionDepot depot;
    private final PorteeLocataire portee;

    public ParametresPrevisionRepositoryAdaptateur(ParametresPrevisionDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresPrevision> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(PresencesFacteursPersistanceMappeur::parametres);
    }

    @Override
    @Transactional
    public void enregistrer(ParametresPrevision parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        ParametresPrevisionJpa ligne = PresencesFacteursPersistanceMappeur.enregistrement(parametres);
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        int ecrites = estPremiere ? depot.inserer(ligne) : depot.mettreAJour(ligne, versionLue.numero());
        if (ecrites == 0) {
            throw concurrente(parametres.locataire());
        }
    }

    private RuntimeException concurrente(LocataireId locataire) {
        return charger(locataire).orElseGet(() -> ParametresPrevision.parDefaut(locataire)).revision().concurrente();
    }
}
