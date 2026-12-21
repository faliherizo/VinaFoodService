package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.ParametresAnnuaireDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur.AnnuairePersistanceMappeur;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Annuaire de l'organisme, écrit sur la version lue (verrou optimiste commun, ADR 0040), dans la portée du tenant. */
@Repository
public class ParametresAnnuaireRepositoryAdaptateur implements ParametresAnnuaireRepository {

    private final ParametresAnnuaireDepot depot;
    private final PorteeLocataire portee;

    public ParametresAnnuaireRepositoryAdaptateur(ParametresAnnuaireDepot depot, PorteeLocataire portee) {
        this.depot = depot;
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
        if (depot.configurer(parametres, parametres.configuration().orElseThrow(),
                parametres.revision().auteur().map(Acteur::sujet).orElse(null), versionLue) == 0) {
            throw charger(parametres.locataire()).revision().concurrente();
        }
    }
}
