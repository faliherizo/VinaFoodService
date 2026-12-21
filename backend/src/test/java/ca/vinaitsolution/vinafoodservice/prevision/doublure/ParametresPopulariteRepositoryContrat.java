package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPopulariteRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategiePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EcartSaison;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetrePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumPopularite;

import java.util.Optional;

/** Contrat des paramètres de la popularité (VF-17). */
public interface ParametresPopulariteRepositoryContrat extends ReglageVersionneContrat<ParametresPopularite> {

    ParametresPopulariteRepository parametres();

    @Override
    default Optional<ParametresPopularite> charger(LocataireId locataire) {
        return parametres().charger(locataire);
    }

    @Override
    default void enregistrer(ParametresPopularite parametres, VersionAgregat versionLue) {
        parametres().enregistrer(parametres, versionLue);
    }

    @Override
    default ParametresPopularite parDefaut(LocataireId locataire) {
        return ParametresPopularite.parDefaut(locataire);
    }

    @Override
    default void remplacer(ParametresPopularite parametres, int fenetre, Modification modification) {
        parametres.remplacer(new ParametresPopularite.Reglage(CodeStrategiePopularite.PARTS_OBSERVEES, new FenetrePopularite(fenetre),
                new EcartSaison(30), new MinimumPopularite(4)), modification);
    }

    @Override
    default Object reglage(ParametresPopularite parametres) {
        return parametres.reglage();
    }

    @Override
    default Revision revision(ParametresPopularite parametres) {
        return parametres.revision();
    }
}
