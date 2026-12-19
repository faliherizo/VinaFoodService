package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ParametresTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ParametresTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.ParametresTraiteurDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.mappeur.TraiteurPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.sql.TraiteurSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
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
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresTraiteurRepositoryAdaptateur(ParametresTraiteurDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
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
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createNativeQuery(estPremiere ? TraiteurSql.INSERTION_PARAMETRES : TraiteurSql.MISE_A_JOUR_PARAMETRES);
        if (!estPremiere) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        Revision revision = parametres.revision();
        int ecrites = ecriture.setParameter("locataire", parametres.locataire().valeur())
                .setParameter("delai", parametres.delai().heures())
                .setParameter("avis", parametres.estAvisCourrielActif()).setParameter("version", revision.version().numero())
                .setParameter("par", revision.auteur().orElseThrow().sujet()).setParameter("le", revision.le()).executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw charger(parametres.locataire()).orElseGet(() -> ParametresTraiteur.parDefaut(parametres.locataire())).revision()
                    .concurrente();
        }
    }
}
