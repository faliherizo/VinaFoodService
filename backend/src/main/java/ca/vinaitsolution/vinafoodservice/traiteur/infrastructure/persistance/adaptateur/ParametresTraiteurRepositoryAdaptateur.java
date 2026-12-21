package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ParametresTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ParametresTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.ParametresTraiteurDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.ParametresTraiteurJpa;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.mappeur.TraiteurPersistanceMappeur;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Paramètres du service de traiteur, écrits sur la version lue (ADR 0040) : insertion sur la version 0 (sans effet si la ligne
 * existe), sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ParametresTraiteurRepositoryAdaptateur implements ParametresTraiteurRepository {

    private final ParametresTraiteurDepot depot;
    private final PorteeLocataire portee;

    public ParametresTraiteurRepositoryAdaptateur(ParametresTraiteurDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresTraiteur> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(ligne -> TraiteurPersistanceMappeur.parametres(locataire, ligne));
    }

    @Override
    @Transactional
    public void enregistrer(ParametresTraiteur parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        ParametresTraiteurJpa nouveaux = TraiteurPersistanceMappeur.jpa(parametres);
        int ecrites = versionLue.equals(VersionAgregat.INITIALE) ? depot.inserer(nouveaux) : depot.mettreAJour(nouveaux, versionLue.numero());
        if (ecrites == 0) {
            throw charger(parametres.locataire()).orElseGet(() -> ParametresTraiteur.parDefaut(parametres.locataire())).revision()
                    .concurrente();
        }
    }
}
