package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPopulariteRepository;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot.ParametresPopulariteDepot;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.ParametresPopulariteJpa;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.mappeur.PopularitePersistanceMappeur;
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
    private final PorteeLocataire portee;

    public ParametresPopulariteRepositoryAdaptateur(ParametresPopulariteDepot depot, PorteeLocataire portee) {
        this.depot = depot;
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
        ParametresPopulariteJpa ligne = PopularitePersistanceMappeur.enregistrement(parametres);
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        int ecrites = estPremiere ? depot.inserer(ligne) : depot.mettreAJour(ligne, versionLue.numero());
        if (ecrites == 0) {
            throw concurrente(parametres.locataire());
        }
    }

    private RuntimeException concurrente(LocataireId locataire) {
        return charger(locataire).orElseGet(() -> ParametresPopularite.parDefaut(locataire)).revision().concurrente();
    }
}
