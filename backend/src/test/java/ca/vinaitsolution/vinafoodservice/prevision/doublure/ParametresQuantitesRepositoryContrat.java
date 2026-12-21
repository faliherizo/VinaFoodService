package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresQuantitesRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategieQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetreQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumQuantites;

import java.util.Optional;

/** Contrat des paramètres des quantités recommandées (VF-18). */
public interface ParametresQuantitesRepositoryContrat extends ReglageVersionneContrat<ParametresQuantites> {

    ParametresQuantitesRepository parametres();

    @Override
    default Optional<ParametresQuantites> charger(LocataireId locataire) {
        return parametres().charger(locataire);
    }

    @Override
    default void enregistrer(ParametresQuantites parametres, VersionAgregat versionLue) {
        parametres().enregistrer(parametres, versionLue);
    }

    @Override
    default ParametresQuantites parDefaut(LocataireId locataire) {
        return ParametresQuantites.parDefaut(locataire);
    }

    @Override
    default void remplacer(ParametresQuantites parametres, int fenetre, Modification modification) {
        parametres.remplacer(new ParametresQuantites.Reglage(CodeStrategieQuantites.CONSOMMATION_OBSERVEE, new FenetreQuantites(fenetre),
                new MinimumQuantites(4), true), modification);
    }

    @Override
    default Object reglage(ParametresQuantites parametres) {
        return parametres.reglage();
    }

    @Override
    default Revision revision(ParametresQuantites parametres) {
        return parametres.revision();
    }
}
