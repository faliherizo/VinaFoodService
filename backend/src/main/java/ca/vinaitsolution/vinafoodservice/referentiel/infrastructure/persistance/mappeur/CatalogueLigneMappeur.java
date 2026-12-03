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
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Lignes SQL ⇄ agrégats et vues des catalogues ; les libellés JSONB passent par Jackson. */
@Component
public class CatalogueLigneMappeur {

    private static final TypeReference<Map<String, String>> LIBELLES = new TypeReference<>() {
    };

    private final JsonMapper json;

    public CatalogueLigneMappeur(JsonMapper json) {
        this.json = json;
    }

    public String libelles(Libelles libelles) {
        return json.writeValueAsString(libelles.parLangue());
    }

    public Catalogue catalogue(ResultSet ligne) throws SQLException {
        return new Catalogue(new CatalogueId(uuid(ligne, "id")), new LocataireId(uuid(ligne, "locataire_id")),
                new CodeCatalogue(ligne.getString("code")), new Libelles(libellesDe(ligne)), revision(ligne));
    }

    public CatalogueVue catalogueVue(ResultSet ligne) throws SQLException {
        return new CatalogueVue(uuid(ligne, "id"), ligne.getString("code"), libellesDe(ligne), ligne.getLong("version"));
    }

    /** Version, auteur (absent avant le suivi des versions) et instant de la version courante (ADR 0040). */
    private static Revision revision(ResultSet ligne) throws SQLException {
        return new Revision(new VersionAgregat(ligne.getLong("version")),
                Optional.ofNullable(ligne.getString("modifie_par")).map(Acteur::new),
                ligne.getObject("modifie_le", OffsetDateTime.class).toInstant());
    }

    public ValeurCatalogue valeur(ResultSet ligne) throws SQLException {
        return new ValeurCatalogue(new ValeurCatalogue.Identite(new ValeurCatalogueId(uuid(ligne, "id")),
                new LocataireId(uuid(ligne, "locataire_id")), new CatalogueId(uuid(ligne, "catalogue_id")),
                new CodeValeur(ligne.getString("code"))),
                new ValeurCatalogue.Presentation(new Libelles(libellesDe(ligne)),
                        new OrdreAffichage(ligne.getInt("ordre"))), periode(ligne),
                ligne.getBoolean("est_suspendue") ? Disponibilite.SUSPENDUE : Disponibilite.PROPOSEE);
    }

    public ValeurCatalogueVue valeurVue(ResultSet ligne) throws SQLException {
        return new ValeurCatalogueVue(uuid(ligne, "id"), uuid(ligne, "catalogue_id"), ligne.getString("code"),
                libellesDe(ligne), ligne.getInt("ordre"), date(ligne, "effet_du"),
                Optional.ofNullable(date(ligne, "effet_au")), ligne.getBoolean("est_en_vigueur"),
                ligne.getBoolean("est_suspendue"));
    }

    public Correspondance correspondance(ResultSet ligne) throws SQLException {
        return new Correspondance(new Correspondance.Identite(new CorrespondanceId(uuid(ligne, "id")),
                new LocataireId(uuid(ligne, "locataire_id")), new CatalogueId(uuid(ligne, "catalogue_id"))),
                new Correspondance.Origine(new SystemeSource(ligne.getString("systeme_source")),
                        new CodeSource(ligne.getString("code_source"))),
                new ValeurCatalogueId(uuid(ligne, "valeur_catalogue_id")), periode(ligne));
    }

    public CorrespondanceVue correspondanceVue(ResultSet ligne) throws SQLException {
        return new CorrespondanceVue(uuid(ligne, "id"), uuid(ligne, "catalogue_id"), ligne.getString("systeme_source"),
                ligne.getString("code_source"), uuid(ligne, "valeur_catalogue_id"), ligne.getString("code_valeur"),
                date(ligne, "effet_du"), Optional.ofNullable(date(ligne, "effet_au")),
                ligne.getBoolean("est_en_vigueur"));
    }

    private Map<String, String> libellesDe(ResultSet ligne) throws SQLException {
        return json.readValue(ligne.getString("libelles"), LIBELLES);
    }

    private static PeriodeEffet periode(ResultSet ligne) throws SQLException {
        return new PeriodeEffet(date(ligne, "effet_du"), Optional.ofNullable(date(ligne, "effet_au")));
    }

    private static UUID uuid(ResultSet ligne, String colonne) throws SQLException {
        return ligne.getObject(colonne, UUID.class);
    }

    private static LocalDate date(ResultSet ligne, String colonne) throws SQLException {
        return ligne.getObject(colonne, LocalDate.class);
    }
}
