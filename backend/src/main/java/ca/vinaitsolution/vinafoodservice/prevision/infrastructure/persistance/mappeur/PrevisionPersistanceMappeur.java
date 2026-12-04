package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.CeduleVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Cedule;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Contingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CeduleId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Effectif;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NomContingent;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Rotation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.CeduleJpa;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.ContingentJpa;

/** Entités JPA ⇄ agrégats et vues du module prevision. */
public final class PrevisionPersistanceMappeur {

    private PrevisionPersistanceMappeur() {
    }

    public static ContingentJpa enregistrement(Contingent contingent) {
        return new ContingentJpa(contingent.id().valeur(), contingent.locataire().valeur(), contingent.nom().valeur(),
                contingent.effectif().valeur());
    }

    public static Contingent contingent(ContingentJpa ligne) {
        return new Contingent(new ContingentId(ligne.id()), new LocataireId(ligne.locataireId()), new NomContingent(ligne.nom()),
                new Effectif(ligne.effectif()));
    }

    public static CeduleJpa enregistrement(Cedule cedule) {
        return new CeduleJpa(new CeduleJpa.Identite(cedule.id().valeur(), cedule.locataire().valeur(), cedule.contingent().valeur(),
                cedule.site().valeur()), cedule.rotation().joursPresents(), cedule.rotation().joursAbsents(), cedule.premiereArrivee());
    }

    public static Cedule cedule(CeduleJpa ligne) {
        return new Cedule(new CeduleId(ligne.id()), new LocataireId(ligne.locataireId()),
                new Cedule.Affectation(new ContingentId(ligne.contingentId()), new SiteId(ligne.siteId())),
                new Rotation(ligne.joursPresents(), ligne.joursAbsents()), ligne.premiereArrivee());
    }

    public static CeduleVue vue(CeduleJpa ligne) {
        return new CeduleVue(ligne.id(), ligne.siteId(), ligne.joursPresents(), ligne.joursAbsents(), ligne.premiereArrivee());
    }
}
