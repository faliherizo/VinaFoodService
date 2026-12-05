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
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.sql.ParametresNutritionSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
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
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresNutritionRepositoryAdaptateur(ParametresNutritionDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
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
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createNativeQuery(estPremiere ? ParametresNutritionSql.INSERTION : ParametresNutritionSql.MISE_A_JOUR);
        if (!estPremiere) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        Revision revision = parametres.revision();
        int ecrites = ecriture.setParameter("locataire", parametres.locataire().valeur())
                .setParameter("unite", parametres.uniteMasse().map(UniteId::valeur).orElseThrow())
                .setParameter("version", revision.version().numero())
                .setParameter("par", revision.auteur().map(Acteur::sujet).orElseThrow()).setParameter("le", revision.le())
                .executeUpdate();
        if (ecrites == 0) {
            throw concurrente(parametres.locataire());
        }
    }

    private RuntimeException concurrente(LocataireId locataire) {
        entites.clear();
        return charger(locataire).orElseGet(() -> ParametresNutrition.parDefaut(locataire)).revision().concurrente();
    }

    static ParametresNutrition parametres(ParametresNutritionJpa parametres) {
        return new ParametresNutrition(new LocataireId(parametres.locataireId()), Optional.of(new UniteId(parametres.uniteMasseId())),
                new Revision(new VersionAgregat(parametres.version()), Optional.of(new Acteur(parametres.modifiePar())),
                        parametres.modifieLe()));
    }
}
