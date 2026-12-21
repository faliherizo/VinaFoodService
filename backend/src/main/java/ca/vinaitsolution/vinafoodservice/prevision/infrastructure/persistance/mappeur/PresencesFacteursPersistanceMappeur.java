package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.FacteurPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.PresenceReelle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.DescriptionFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EffetPourcentage;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetreHistorique;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumObservations;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NatureFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NombrePresences;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PeriodeFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PresenceReelleId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeFacteurId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.FacteurJpa;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.ParametresPrevisionJpa;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.PresenceReelleJpa;

import java.util.Optional;

/** Entités JPA ⇄ présences réelles, facteurs et paramètres de prévision (VF-16). */
public final class PresencesFacteursPersistanceMappeur {

    private PresencesFacteursPersistanceMappeur() {
    }

    public static PresenceReelleJpa enregistrement(PresenceReelle presence) {
        PresenceReelle.Repas repas = presence.repas();
        return new PresenceReelleJpa(new PresenceReelleJpa.Cle(presence.id().valeur(), presence.locataire().valeur(), repas.site().valeur(),
                repas.jour(), repas.type().valeur()), new PresenceReelleJpa.Saisie(presence.nombre().valeur(),
                presence.saisie().par().sujet(), presence.saisie().le()));
    }

    public static PresenceReelle presence(PresenceReelleJpa ligne) {
        PresenceReelleJpa.Cle cle = ligne.cle();
        PresenceReelleJpa.Saisie saisie = ligne.saisie();
        return new PresenceReelle(new PresenceReelleId(cle.id()), new LocataireId(cle.locataireId()),
                new PresenceReelle.Repas(new SiteId(cle.siteId()), cle.jour(), new TypeRepasId(cle.typeRepasId())),
                new NombrePresences(saisie.nombre()), new PresenceReelle.Saisie(new Acteur(saisie.par()), saisie.le()));
    }

    public static FacteurJpa enregistrement(FacteurPrevision facteur) {
        PeriodeFacteur periode = facteur.portee().periode();
        return new FacteurJpa(new FacteurJpa.Cle(facteur.id().valeur(), facteur.locataire().valeur(), facteur.site().valeur(),
                facteur.nature().nature().name(), facteur.nature().type().valeur()),
                new FacteurJpa.Contenu(periode.du(), periode.au(), facteur.effet().valeur(), facteur.description().valeur()));
    }

    public static FacteurPrevision facteur(FacteurJpa ligne) {
        FacteurJpa.Cle cle = ligne.cle();
        FacteurJpa.Contenu contenu = ligne.contenu();
        return new FacteurPrevision(new FacteurId(cle.id()), new LocataireId(cle.locataireId()),
                new FacteurPrevision.Portee(new SiteId(cle.siteId()), new PeriodeFacteur(contenu.du(), contenu.au())),
                new FacteurPrevision.Nature(NatureFacteur.depuis(cle.nature()), new TypeFacteurId(cle.typeId())),
                new EffetPourcentage(contenu.effetPourcentage()), new DescriptionFacteur(contenu.description()));
    }

    public static ParametresPrevision parametres(ParametresPrevisionJpa ligne) {
        ParametresPrevisionJpa.Reglage reglage = ligne.reglage();
        ParametresPrevisionJpa.Revision revision = ligne.revision();
        return new ParametresPrevision(new LocataireId(ligne.locataireId()),
                new ParametresPrevision.Reglage(CodeStrategie.depuis(reglage.strategie()), new FenetreHistorique(reglage.fenetreJours()),
                        new MinimumObservations(reglage.minimumObservations())),
                new Revision(new VersionAgregat(revision.version()), Optional.of(new Acteur(revision.par())), revision.le()));
    }

    public static ParametresPrevisionJpa enregistrement(ParametresPrevision parametres) {
        return new ParametresPrevisionJpa(parametres.locataire().valeur(), reglage(parametres), revision(parametres));
    }

    private static ParametresPrevisionJpa.Reglage reglage(ParametresPrevision parametres) {
        ParametresPrevision.Reglage reglage = parametres.reglage();
        return new ParametresPrevisionJpa.Reglage(reglage.strategie().code(), reglage.fenetre().valeur(), reglage.minimum().valeur());
    }

    private static ParametresPrevisionJpa.Revision revision(ParametresPrevision parametres) {
        Revision revision = parametres.revision();
        return new ParametresPrevisionJpa.Revision(revision.version().numero(), revision.auteur().orElseThrow().sujet(), revision.le());
    }
}
