package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategieQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetreQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.ParametresQuantitesJpa;

import java.util.Optional;

/** Entité JPA ⇄ paramètres des quantités recommandées (VF-18). */
public final class QuantitesPersistanceMappeur {

    private QuantitesPersistanceMappeur() {
    }

    public static ParametresQuantites parametres(ParametresQuantitesJpa ligne) {
        ParametresQuantitesJpa.Reglage reglage = ligne.reglage();
        ParametresQuantitesJpa.Revision revision = ligne.revision();
        return new ParametresQuantites(new LocataireId(ligne.locataireId()),
                new ParametresQuantites.Reglage(CodeStrategieQuantites.depuis(reglage.strategie()),
                        new FenetreQuantites(reglage.fenetreJours()), new MinimumQuantites(reglage.minimumObservations()),
                        reglage.deduireSurplus()),
                new Revision(new VersionAgregat(revision.version()), Optional.of(new Acteur(revision.par())), revision.le()));
    }

    public static ParametresQuantitesJpa enregistrement(ParametresQuantites parametres) {
        return new ParametresQuantitesJpa(parametres.locataire().valeur(), reglage(parametres), revision(parametres));
    }

    private static ParametresQuantitesJpa.Reglage reglage(ParametresQuantites parametres) {
        ParametresQuantites.Reglage reglage = parametres.reglage();
        return new ParametresQuantitesJpa.Reglage(reglage.strategie().code(), reglage.fenetre().valeur(), reglage.minimum().valeur(),
                reglage.deduireSurplus());
    }

    private static ParametresQuantitesJpa.Revision revision(ParametresQuantites parametres) {
        Revision revision = parametres.revision();
        return new ParametresQuantitesJpa.Revision(revision.version().numero(), revision.auteur().orElseThrow().sujet(), revision.le());
    }
}
