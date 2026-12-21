package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ArticleProposeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.BesoinVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutEstimeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeResumeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.EtapeDemandeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ParametresTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ParametresTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.ArticlePropose;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CourrielAvis;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CoutEstime;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DelaiMinimal;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.EtatDemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Etape;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Moment;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.NatureArticle;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TexteBorne;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TypeTraiteurId;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.ArticleProposeJpa;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.DemandeTraiteurJpa;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.EtapeDemandeJpa;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.ParametresTraiteurJpa;

import java.util.List;
import java.util.Optional;

/** Passage des lignes du service de traiteur aux agrégats et aux vues, et des agrégats aux lignes. */
public final class TraiteurPersistanceMappeur {

    private TraiteurPersistanceMappeur() {
    }

    /** Ligne de la demande à écrire, à sa prochaine version. */
    public static DemandeTraiteurJpa jpa(DemandeTraiteur demande) {
        DemandeTraiteur.Identite identite = demande.identite();
        Besoin besoin = demande.besoin();
        Optional<CoutEstime> cout = demande.acceptation().map(DemandeTraiteur.Acceptation::cout);
        return new DemandeTraiteurJpa(new DemandeTraiteurJpa.Cle(identite.id().valeur(), identite.locataire().valeur(),
                identite.site().valeur(), identite.demandeur().sujet()),
                new DemandeTraiteurJpa.Besoin(besoin.type().valeur(), besoin.moment().jour(), besoin.moment().heure(), besoin.personnes(),
                        besoin.lieu().valeur(), besoin.restrictions().map(TexteBorne::valeur).orElse(null),
                        besoin.remarques().map(TexteBorne::valeur).orElse(null)),
                new DemandeTraiteurJpa.Suivi(demande.etat().name(), demande.message().map(TexteBorne::valeur).orElse(null),
                        cout.map(CoutEstime::montant).orElse(null), cout.map(CoutEstime::estPartiel).orElse(null),
                        demande.versionSuivante().numero(), demande.etapes().getFirst().le(),
                        demande.avis().map(CourrielAvis::valeur).orElse(null)));
    }

    public static EtapeDemandeJpa jpa(EtapeDemandeJpa.Cle cle, DemandeId demande, int rang, Etape etape) {
        return new EtapeDemandeJpa(cle, demande.valeur(), new EtapeDemandeJpa.Contenu(rang, etape.etat().name(), etape.par().sujet(),
                etape.le(), etape.message().map(TexteBorne::valeur).orElse(null)));
    }

    public static ArticleProposeJpa jpa(ArticleProposeJpa.Cle cle, DemandeId demande, int rang, ArticlePropose article) {
        return new ArticleProposeJpa(cle, demande.valeur(), new ArticleProposeJpa.Contenu(rang, article.nature().name(),
                article.objetId(), article.nom(), article.quantite(), article.uniteId().orElse(null)));
    }

    public static ParametresTraiteurJpa jpa(ParametresTraiteur parametres) {
        Revision revision = parametres.revision();
        return new ParametresTraiteurJpa(parametres.locataire().valeur(), new ParametresTraiteurJpa.Contenu(parametres.delai().heures(),
                parametres.estAvisCourrielActif(), revision.version().numero(), revision.auteur().orElseThrow().sujet(), revision.le()));
    }

    /** Agrégat reconstitué de sa ligne, de son journal et de sa proposition (vide avant l'acceptation). */
    public static DemandeTraiteur demande(DemandeTraiteurJpa ligne, List<EtapeDemandeJpa> etapes, List<ArticleProposeJpa> articles) {
        DemandeTraiteurJpa.Cle cle = ligne.cle();
        DemandeTraiteurJpa.Suivi suivi = ligne.suivi();
        Optional<DemandeTraiteur.Acceptation> acceptation = articles.isEmpty() ? Optional.empty()
                : Optional.of(new DemandeTraiteur.Acceptation(new Proposition(articles.stream().map(TraiteurPersistanceMappeur::article)
                .toList()), new CoutEstime(suivi.coutEstime(), Boolean.TRUE.equals(suivi.coutPartiel()))));
        return new DemandeTraiteur(new DemandeTraiteur.Identite(new DemandeId(cle.id()), new LocataireId(cle.locataireId()),
                new SiteId(cle.siteId()), new Acteur(cle.demandeur())), besoin(ligne.besoin()),
                new DemandeTraiteur.Etat(EtatDemandeTraiteur.valueOf(suivi.etat()), acceptation,
                        Optional.ofNullable(suivi.courrielAvis()).map(CourrielAvis::new), etapes.stream()
                        .map(TraiteurPersistanceMappeur::etape).toList(), new VersionAgregat(suivi.version())));
    }

    public static DemandeResumeVue resume(DemandeTraiteurJpa ligne) {
        DemandeTraiteurJpa.Cle cle = ligne.cle();
        DemandeTraiteurJpa.Besoin besoin = ligne.besoin();
        DemandeTraiteurJpa.Suivi suivi = ligne.suivi();
        return new DemandeResumeVue(cle.id(), cle.siteId(), new BesoinVue(besoin.typeTraiteurId(), besoin.jour(), besoin.heure(),
                besoin.personnes(), besoin.lieu(), Optional.ofNullable(besoin.restrictions()), Optional.ofNullable(besoin.remarques())),
                suivi.etat(), Optional.ofNullable(suivi.message()), new DemandeResumeVue.Depot(cle.demandeur(), suivi.demandeeLe()),
                Optional.ofNullable(suivi.courrielAvis()));
    }

    public static DemandeDetailVue detail(DemandeTraiteurJpa ligne, List<EtapeDemandeJpa> etapes, List<ArticleProposeJpa> articles) {
        DemandeTraiteurJpa.Suivi suivi = ligne.suivi();
        Optional<CoutEstimeVue> cout = Optional.ofNullable(suivi.coutEstime())
                .map(montant -> new CoutEstimeVue(Optional.of(montant), Boolean.TRUE.equals(suivi.coutPartiel())));
        return new DemandeDetailVue(resume(ligne), articles.stream().map(article -> {
            ArticleProposeJpa.Contenu contenu = article.contenu();
            return new ArticleProposeVue(contenu.nature(), contenu.objetId(), contenu.nom(), contenu.quantite(),
                    Optional.ofNullable(contenu.uniteId()));
        }).toList(), cout, etapes.stream().map(etape -> {
            EtapeDemandeJpa.Contenu contenu = etape.contenu();
            return new EtapeDemandeVue(contenu.etat(), contenu.le(), Optional.ofNullable(contenu.message()));
        }).toList());
    }

    public static ParametresTraiteur parametres(LocataireId locataire, ParametresTraiteurJpa ligne) {
        ParametresTraiteurJpa.Contenu contenu = ligne.contenu();
        return new ParametresTraiteur(locataire, new ParametresTraiteur.Reglages(new DelaiMinimal(contenu.delaiMinimalHeures()),
                contenu.avisCourrielResident()), new Revision(new VersionAgregat(contenu.version()), Optional.of(new Acteur(contenu.par())), contenu.le()));
    }

    public static ParametresTraiteurVue vue(ParametresTraiteurJpa ligne) {
        ParametresTraiteurJpa.Contenu contenu = ligne.contenu();
        return new ParametresTraiteurVue(contenu.delaiMinimalHeures(), contenu.avisCourrielResident(), contenu.version());
    }

    private static Besoin besoin(DemandeTraiteurJpa.Besoin ligne) {
        return new Besoin(new TypeTraiteurId(ligne.typeTraiteurId()), new Moment(ligne.jour(), ligne.heure()), ligne.personnes(),
                new TexteBorne(ligne.lieu()), Optional.ofNullable(ligne.restrictions()).map(TexteBorne::new),
                Optional.ofNullable(ligne.remarques()).map(TexteBorne::new));
    }

    private static Etape etape(EtapeDemandeJpa ligne) {
        EtapeDemandeJpa.Contenu contenu = ligne.contenu();
        return new Etape(EtatDemandeTraiteur.valueOf(contenu.etat()), new Acteur(contenu.par()), contenu.le(),
                Optional.ofNullable(contenu.message()).map(TexteBorne::new));
    }

    private static ArticlePropose article(ArticleProposeJpa ligne) {
        ArticleProposeJpa.Contenu contenu = ligne.contenu();
        return new ArticlePropose(NatureArticle.valueOf(contenu.nature()), contenu.objetId(), contenu.nom(), contenu.quantite(),
                Optional.ofNullable(contenu.uniteId()));
    }
}
