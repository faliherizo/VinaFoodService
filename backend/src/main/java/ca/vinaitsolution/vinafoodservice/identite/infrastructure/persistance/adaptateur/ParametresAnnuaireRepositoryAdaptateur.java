package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.ParametresAnnuaireDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur.AnnuairePersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.sql.AnnuaireSql;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Annuaire de l'organisme, écrit sur la version lue (verrou optimiste commun, ADR 0040), dans la portée du tenant. */
@Repository
public class ParametresAnnuaireRepositoryAdaptateur implements ParametresAnnuaireRepository {

    private final ParametresAnnuaireDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresAnnuaireRepositoryAdaptateur(ParametresAnnuaireDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public ParametresAnnuaire charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(AnnuairePersistanceMappeur::parametres)
                .orElseGet(() -> ParametresAnnuaire.initiaux(locataire));
    }

    /** Crée d'abord la ligne vide (version 0), puis l'écrit sur la version lue ; 0 ligne ⇒ la révision courante nomme son auteur. */
    @Override
    @Transactional
    public void enregistrer(ParametresAnnuaire parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        depot.initialiser(parametres.locataire().valeur());
        ParametresAnnuaire.Configuration configuration = parametres.configuration().orElseThrow();
        Revision revision = parametres.revision();
        int modifiees = entites.createNativeQuery(AnnuaireSql.CONFIGURATION)
                .setParameter("actif", parametres.estActif()).setParameter("url", configuration.url().texte())
                .setParameter("base", configuration.recherche().basePersonnes().valeur())
                .setParameter("attribut", configuration.recherche().attributIdentifiant().valeur())
                .setParameter("groupes", configuration.recherche().baseGroupes().valeur())
                .setParameter("service", configuration.compteService().valeur()).setParameter("ac", configuration.autorite().pem())
                .setParameter("version", revision.version().numero()).setParameter("auteur", revision.auteur().map(Acteur::sujet).orElse(null))
                .setParameter("le", revision.le()).setParameter("locataire", parametres.locataire().valeur())
                .setParameter("versionLue", versionLue.numero()).executeUpdate();
        if (modifiees == 0) {
            entites.clear();
            throw charger(parametres.locataire()).revision().concurrente();
        }
    }
}
