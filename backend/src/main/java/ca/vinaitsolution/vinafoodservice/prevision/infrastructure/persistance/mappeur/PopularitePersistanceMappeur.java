package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategiePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EcartSaison;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetrePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.ParametresPopulariteJpa;

import java.util.Optional;

/** Entité JPA ⇄ paramètres de la popularité (VF-17). */
public final class PopularitePersistanceMappeur {

    private PopularitePersistanceMappeur() {
    }

    public static ParametresPopularite parametres(ParametresPopulariteJpa ligne) {
        ParametresPopulariteJpa.Reglage reglage = ligne.reglage();
        ParametresPopulariteJpa.Revision revision = ligne.revision();
        return new ParametresPopularite(new LocataireId(ligne.locataireId()),
                new ParametresPopularite.Reglage(CodeStrategiePopularite.depuis(reglage.strategie()),
                        new FenetrePopularite(reglage.fenetreJours()), new EcartSaison(reglage.ecartSaisonJours()),
                        new MinimumPopularite(reglage.minimumObservations())),
                new Revision(new VersionAgregat(revision.version()), Optional.of(new Acteur(revision.par())), revision.le()));
    }

    public static ParametresPopulariteJpa enregistrement(ParametresPopularite parametres) {
        return new ParametresPopulariteJpa(parametres.locataire().valeur(), reglage(parametres), revision(parametres));
    }

    private static ParametresPopulariteJpa.Reglage reglage(ParametresPopularite parametres) {
        ParametresPopularite.Reglage reglage = parametres.reglage();
        return new ParametresPopulariteJpa.Reglage(reglage.strategie().code(), reglage.fenetre().valeur(), reglage.saison().valeur(),
                reglage.minimum().valeur());
    }

    private static ParametresPopulariteJpa.Revision revision(ParametresPopularite parametres) {
        Revision revision = parametres.revision();
        return new ParametresPopulariteJpa.Revision(revision.version().numero(), revision.auteur().orElseThrow().sujet(), revision.le());
    }
}
