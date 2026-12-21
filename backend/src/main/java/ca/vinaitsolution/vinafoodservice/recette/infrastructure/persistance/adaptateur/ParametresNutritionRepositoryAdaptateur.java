package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.ParametresNutrition;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.ParametresNutritionRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot.ParametresNutritionDepot;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.ParametresNutritionJpa;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Paramètres de nutrition du tenant, écrits sur la version lue (ADR 0040) : insertion sur la version 0 (sans effet si la ligne
 * existe), sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ParametresNutritionRepositoryAdaptateur implements ParametresNutritionRepository {

    private final ParametresNutritionDepot depot;
    private final PorteeLocataire portee;

    public ParametresNutritionRepositoryAdaptateur(ParametresNutritionDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresNutrition> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(ParametresNutritionRepositoryAdaptateur::parametres);
    }

    @Override
    @Transactional
    public void enregistrer(ParametresNutrition parametres, VersionAgregat versionLue) {
        portee.appliquer(parametres.locataire());
        Revision revision = parametres.revision();
        ParametresNutritionJpa ligne = new ParametresNutritionJpa(parametres.locataire().valeur(),
                parametres.uniteMasse().map(UniteId::valeur).orElseThrow(), new ParametresNutritionJpa.Revision(
                revision.version().numero(), revision.auteur().map(Acteur::sujet).orElseThrow(), revision.le()));
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        int ecrites = estPremiere ? depot.inserer(ligne) : depot.mettreAJour(ligne, versionLue.numero());
        if (ecrites == 0) {
            throw concurrente(parametres.locataire());
        }
    }

    private RuntimeException concurrente(LocataireId locataire) {
        return charger(locataire).orElseGet(() -> ParametresNutrition.parDefaut(locataire)).revision().concurrente();
    }

    static ParametresNutrition parametres(ParametresNutritionJpa parametres) {
        return new ParametresNutrition(new LocataireId(parametres.locataireId()), Optional.of(new UniteId(parametres.uniteMasseId())),
                new Revision(new VersionAgregat(parametres.version()), Optional.of(new Acteur(parametres.modifiePar())),
                        parametres.modifieLe()));
    }
}
