package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ParametresProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PerteVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.ParametresProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Perte;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Production;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Surplus;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.CategoriePerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.CausePerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.DureeConservation;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.NatureObjetPerte;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.ObjetPerte;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PerteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.ProductionId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.QuantitesProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Repas;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Saisie;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Valorisation;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa.ParametresProductionJpa;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa.PerteJpa;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa.ProductionJpa;
import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa.SurplusJpa;

import java.math.BigDecimal;
import java.util.Optional;

/** Passage entre les lignes du module production, ses entités du domaine et ses vues. */
public final class ProductionPersistanceMappeur {

    private ProductionPersistanceMappeur() {
    }

    public static ProductionJpa enregistrement(Production production) {
        Production.Mets mets = production.mets();
        QuantitesProduction quantites = production.quantites();
        return new ProductionJpa(new ProductionJpa.Cle(production.id().valeur(), production.locataire().valeur(),
                mets.repas().site().valeur(), mets.repas().jour(), mets.repas().type().valeur(), mets.recette().valeur(), mets.nom()),
                new ProductionJpa.Contenu(quantites.planifiee().valeur(), quantites.produite().map(Quantite::valeur).orElse(null),
                        quantites.servie().map(Quantite::valeur).orElse(null), production.motifEcart().map(Motif::valeur).orElse(null),
                        production.saisie().par().sujet(), production.saisie().le()));
    }

    public static ParametresProductionJpa enregistrement(ParametresProduction parametres) {
        Revision revision = parametres.revision();
        return new ParametresProductionJpa(parametres.locataire().valeur(), new ParametresProductionJpa.Reglage(
                parametres.reglage().seuil().pourcentage(), parametres.reglage().conservation().jours()),
                new ParametresProductionJpa.Revision(revision.version().numero(), revision.auteur().orElseThrow().sujet(), revision.le()));
    }

    public static Production production(ProductionJpa ligne) {
        ProductionJpa.Cle cle = ligne.cle();
        ProductionJpa.Contenu contenu = ligne.contenu();
        return new Production(new ProductionId(cle.id()), new LocataireId(cle.locataireId()),
                new Production.Mets(new Repas(new SiteId(cle.siteId()), cle.jour(), new TypeRepasId(cle.typeRepasId())),
                        new RecetteId(cle.recetteId()), cle.nomMets()),
                new QuantitesProduction(new Quantite(contenu.planifiee()), quantite(contenu.produite()), quantite(contenu.servie())),
                Optional.ofNullable(contenu.motifEcart()).map(Motif::new), new Saisie(new Acteur(contenu.saisiePar()), contenu.saisieLe()));
    }

    public static ProductionVue vue(ProductionJpa ligne) {
        Production production = production(ligne);
        QuantitesProduction quantites = production.quantites();
        return new ProductionVue(production.id().valeur(), production.mets().repas().type().valeur(),
                production.mets().recette().valeur(), production.mets().nom(),
                new ProductionVue.Quantites(quantites.planifiee().valeur(), quantites.produite().map(Quantite::valeur),
                        quantites.servie().map(Quantite::valeur), quantites.ecartPourcentage(), quantites.etat().name()),
                production.motifEcart().map(Motif::valeur), production.saisie().par().sujet(), production.saisie().le());
    }

    public static SurplusJpa surplus(Surplus surplus) {
        Repas repas = surplus.mets().repas();
        Surplus.Conservation conservation = surplus.conservation();
        return new SurplusJpa(new SurplusJpa.Cle(surplus.id().valeur(), surplus.locataire().valeur(), repas.site().valeur(), repas.jour(),
                repas.type().valeur()),
                new SurplusJpa.Contenu(surplus.mets().recette().valeur(), surplus.mets().nom(), surplus.portions().valeur(),
                        conservation.utiliserAuPlusTard(), conservation.lieu().valeur(), conservation.nomLieu(),
                        surplus.production().map(ProductionId::valeur).orElse(null)),
                new SurplusJpa.Saisie(surplus.saisie().par().sujet(), surplus.saisie().le()));
    }

    public static SurplusVue vue(SurplusJpa ligne) {
        SurplusJpa.Cle cle = ligne.cle();
        SurplusJpa.Contenu contenu = ligne.contenu();
        return new SurplusVue(cle.id(), new SurplusVue.Repas(cle.jour(), cle.typeRepasId()),
                new SurplusVue.Mets(contenu.recetteId(), contenu.nomMets(), new Quantite(contenu.portions()).valeur()),
                new SurplusVue.Conservation(contenu.utiliserAuPlusTard(), contenu.lieuId(), contenu.nomLieu()),
                Optional.ofNullable(contenu.productionId()), "AUCUN_PROPOSE", ligne.saisie().le());
    }

    public static PerteJpa perte(Perte perte) {
        Perte.Constat constat = perte.constat();
        Perte.Classement classement = perte.classement();
        Optional<Valorisation> valeur = perte.evaluation().valorisation();
        return new PerteJpa(new PerteJpa.Cle(perte.id().valeur(), perte.locataire().valeur(), constat.site().valeur(), constat.jour(),
                constat.repas().map(TypeRepasId::valeur).orElse(null)),
                new PerteJpa.Objet(constat.objet().nature().name(), constat.objet().id(), constat.objet().nom(),
                        constat.quantite().valeur(), constat.objet().unite().map(UniteId::valeur).orElse(null)),
                new PerteJpa.Classement(classement.categorie().valeur(), classement.cause().valeur(),
                        classement.lieu().map(LieuId::valeur).orElse(null), classement.commentaire().map(Commentaire::valeur).orElse(null)),
                new PerteJpa.Suivi(valeur.map(Valorisation::montant).orElse(null), valeur.map(Valorisation::estPartielle).orElse(false),
                        perte.evaluation().depassementConfirme(),
                        perte.correction().map(Perte.Correction::corrigee).map(PerteId::valeur).orElse(null),
                        perte.correction().map(correction -> correction.motif().valeur()).orElse(null),
                        perte.saisie().par().sujet(), perte.saisie().le()));
    }

    public static Perte perte(PerteJpa ligne) {
        PerteJpa.Cle cle = ligne.cle();
        PerteJpa.Objet objet = ligne.objet();
        PerteJpa.Classement classement = ligne.classement();
        PerteJpa.Suivi suivi = ligne.suivi();
        return new Perte(new PerteId(cle.id()), new LocataireId(cle.locataireId()),
                new Perte.Constat(new SiteId(cle.siteId()), cle.jour(), Optional.ofNullable(cle.typeRepasId()).map(TypeRepasId::new),
                        new ObjetPerte(NatureObjetPerte.valueOf(objet.nature()), objet.id(), objet.nom(),
                                Optional.ofNullable(objet.uniteId()).map(UniteId::new)), new Quantite(objet.quantite())),
                new Perte.Classement(new CategoriePerteId(classement.categorieId()), new CausePerteId(classement.causeId()),
                        Optional.ofNullable(classement.lieuId()).map(LieuId::new), Commentaire.lire(classement.commentaire())),
                new Perte.Evaluation(Optional.ofNullable(suivi.valeur()).map(valeur -> new Valorisation(valeur, suivi.valeurPartielle())),
                        suivi.depassementConfirme()),
                Optional.ofNullable(suivi.corrigeId()).map(corrige -> new Perte.Correction(new PerteId(corrige),
                        new Motif(suivi.motifCorrection()))),
                new Saisie(new Acteur(suivi.saisiePar()), suivi.saisieLe()));
    }

    public static PerteVue vue(PerteJpa ligne) {
        PerteJpa.Cle cle = ligne.cle();
        PerteJpa.Objet objet = ligne.objet();
        PerteJpa.Classement classement = ligne.classement();
        PerteJpa.Suivi suivi = ligne.suivi();
        return new PerteVue(cle.id(),
                new PerteVue.Constat(cle.siteId(), cle.jour(), Optional.ofNullable(cle.typeRepasId()),
                        new PerteVue.Objet(objet.nature(), objet.id(), objet.nom()), new Quantite(objet.quantite()).valeur(),
                        Optional.ofNullable(objet.uniteId())),
                new PerteVue.Classement(classement.categorieId(), classement.causeId(), Optional.ofNullable(classement.lieuId()),
                        Optional.ofNullable(classement.commentaire())),
                new PerteVue.Evaluation(Optional.ofNullable(suivi.valeur()), suivi.valeurPartielle(), suivi.depassementConfirme()),
                Optional.ofNullable(suivi.corrigeId()).map(corrige -> new PerteVue.Correction(corrige, suivi.motifCorrection())),
                suivi.saisieLe());
    }

    public static ParametresProduction parametres(ParametresProductionJpa ligne) {
        ParametresProductionJpa.Reglage reglage = ligne.reglage();
        ParametresProductionJpa.Revision revision = ligne.revision();
        return new ParametresProduction(new LocataireId(ligne.locataireId()),
                new ParametresProduction.Reglage(new SeuilEcart(reglage.seuilEcart()), new DureeConservation(reglage.dureeConservation())),
                new Revision(new VersionAgregat(revision.version()), Optional.of(new Acteur(revision.par())), revision.le()));
    }

    public static ParametresProductionVue vue(ParametresProductionJpa ligne) {
        return new ParametresProductionVue(ligne.reglage().seuilEcart(), ligne.reglage().dureeConservation(), ligne.revision().version());
    }

    private static Optional<Quantite> quantite(BigDecimal valeur) {
        return Optional.ofNullable(valeur).map(Quantite::new);
    }
}
