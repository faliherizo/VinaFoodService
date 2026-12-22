package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CorrespondanceVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CorrespondanceId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Disponibilite;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Libelles;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.OrdreAffichage;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.PeriodeEffet;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.SystemeSource;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.ValeurCatalogueId;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.CatalogueJpa;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.CorrespondanceCodeJpa;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.jpa.ValeurCatalogueJpa;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

/**
 * Entités JPA ⇄ agrégats et vues des catalogues ; les libellés JSON passent par Jackson. « En vigueur » est la règle du domaine
 * ({@link PeriodeEffet#estEnVigueurLe}), non une expression de la requête.
 */
@Component
public class CataloguePersistanceMappeur {

    private static final TypeReference<Map<String, String>> LIBELLES = new TypeReference<>() {
    };

    private final JsonMapper json;

    public CataloguePersistanceMappeur(JsonMapper json) {
        this.json = json;
    }

    public String libelles(Libelles libelles) {
        return json.writeValueAsString(libelles.parLangue());
    }

    public Map<String, String> libellesDe(String texte) {
        return json.readValue(texte, LIBELLES);
    }

    public CatalogueJpa jpa(Catalogue catalogue) {
        Revision revision = catalogue.revision();
        return new CatalogueJpa(new CatalogueJpa.Cle(catalogue.locataire().valeur(), catalogue.id().valeur()), catalogue.code().valeur(),
                libelles(catalogue.libelles()), new CatalogueJpa.Revision(revision.version().numero(),
                revision.auteur().map(Acteur::sujet).orElse(null), revision.le()));
    }

    public Catalogue catalogue(CatalogueJpa jpa) {
        CatalogueJpa.Revision revision = jpa.revision();
        return new Catalogue(new CatalogueId(jpa.cle().id()), new LocataireId(jpa.cle().locataireId()), new CodeCatalogue(jpa.code()),
                new Libelles(libellesDe(jpa.libelles())), new Revision(new VersionAgregat(revision.version()),
                Optional.ofNullable(revision.par()).map(Acteur::new), revision.le()));
    }

    public CatalogueVue catalogueVue(CatalogueJpa jpa) {
        return new CatalogueVue(jpa.cle().id(), jpa.code(), libellesDe(jpa.libelles()), jpa.revision().version());
    }

    public ValeurCatalogueJpa jpa(ValeurCatalogue valeur) {
        return new ValeurCatalogueJpa(new CatalogueJpa.Cle(valeur.locataire().valeur(), valeur.id().valeur()),
                new ValeurCatalogueJpa.Identite(valeur.identite().catalogue().valeur(), valeur.identite().code().valeur()),
                new ValeurCatalogueJpa.Presentation(libelles(valeur.presentation().libelles()), valeur.presentation().ordre().valeur()),
                new ValeurCatalogueJpa.Effet(valeur.periode().effetDu(), valeur.periode().effetAu().orElse(null), valeur.estSuspendue()));
    }

    public ValeurCatalogue valeur(ValeurCatalogueJpa jpa) {
        ValeurCatalogueJpa.Effet effet = jpa.effet();
        return new ValeurCatalogue(new ValeurCatalogue.Identite(new ValeurCatalogueId(jpa.cle().id()),
                new LocataireId(jpa.cle().locataireId()), new CatalogueId(jpa.identite().catalogueId()),
                new CodeValeur(jpa.identite().code())),
                new ValeurCatalogue.Presentation(new Libelles(libellesDe(jpa.presentation().libelles())),
                        new OrdreAffichage(jpa.presentation().ordre())), periode(effet.effetDu(), effet.effetAu()),
                effet.estSuspendue() ? Disponibilite.SUSPENDUE : Disponibilite.PROPOSEE);
    }

    /** En vigueur ce jour : dans sa période d'effet et non suspendue (MT-04 bis, règle 5). */
    public ValeurCatalogueVue valeurVue(ValeurCatalogueJpa jpa, LocalDate jour) {
        ValeurCatalogueJpa.Effet effet = jpa.effet();
        PeriodeEffet periode = periode(effet.effetDu(), effet.effetAu());
        return new ValeurCatalogueVue(jpa.cle().id(), jpa.identite().catalogueId(), jpa.identite().code(),
                libellesDe(jpa.presentation().libelles()), jpa.presentation().ordre(), effet.effetDu(), periode.effetAu(),
                periode.estEnVigueurLe(jour) && !effet.estSuspendue(), effet.estSuspendue());
    }

    public CorrespondanceCodeJpa jpa(Correspondance correspondance) {
        return new CorrespondanceCodeJpa(new CatalogueJpa.Cle(correspondance.locataire().valeur(), correspondance.id().valeur()),
                new CorrespondanceCodeJpa.Origine(correspondance.origine().systeme().valeur(), correspondance.origine().code().valeur()),
                new CorrespondanceCodeJpa.Cible(correspondance.identite().catalogue().valeur(), correspondance.cible().valeur()),
                new CorrespondanceCodeJpa.Periode(correspondance.periode().effetDu(), correspondance.periode().effetAu().orElse(null)));
    }

    public Correspondance correspondance(CorrespondanceCodeJpa jpa) {
        return new Correspondance(new Correspondance.Identite(new CorrespondanceId(jpa.cle().id()), new LocataireId(jpa.cle().locataireId()),
                new CatalogueId(jpa.cible().catalogueId())),
                new Correspondance.Origine(new SystemeSource(jpa.origine().systemeSource()), new CodeSource(jpa.origine().codeSource())),
                new ValeurCatalogueId(jpa.cible().valeurCatalogueId()), periode(jpa.periode().effetDu(), jpa.periode().effetAu()));
    }

    /** Correspondance, code de sa valeur cible, et vigueur ce jour. */
    public CorrespondanceVue correspondanceVue(CorrespondanceCodeJpa jpa, String codeValeur, LocalDate jour) {
        PeriodeEffet periode = periode(jpa.periode().effetDu(), jpa.periode().effetAu());
        return new CorrespondanceVue(jpa.cle().id(), jpa.cible().catalogueId(), jpa.origine().systemeSource(), jpa.origine().codeSource(),
                jpa.cible().valeurCatalogueId(), codeValeur, periode.effetDu(), periode.effetAu(), periode.estEnVigueurLe(jour));
    }

    private static PeriodeEffet periode(LocalDate effetDu, LocalDate effetAu) {
        return new PeriodeEffet(effetDu, Optional.ofNullable(effetAu));
    }
}
