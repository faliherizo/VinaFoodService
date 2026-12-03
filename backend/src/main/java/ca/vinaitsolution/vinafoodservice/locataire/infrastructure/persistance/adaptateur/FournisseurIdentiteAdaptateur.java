package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.port.FournisseursIdentite;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.FournisseurIdentiteVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.FournisseurIdentiteLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.OrganisationLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.OrganisationListeeVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.OrganisationVue;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.ReglageFournisseurVue;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.FournisseurIdentite;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.EmetteurDejaUtilise;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.exception.LocataireIntrouvable;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.FournisseurIdentiteRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.enregistrement.FournisseurIdentiteEnregistrement;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur.FournisseurIdentiteMappeur;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.sql.LocataireSql;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Fournisseur d'identité dans la colonne {@code fournisseur_identite} du registre des tenants, en portée plateforme (ADR 0011) :
 * l'émetteur d'un jeton désigne le tenant avant que celui-ci soit connu (ADR 0036). Aucune autre donnée de tenant n'est lue.
 */
@Repository
public class FournisseurIdentiteAdaptateur implements FournisseurIdentiteRepository, FournisseurIdentiteLecture, FournisseursIdentite,
        OrganisationLecture {

    private final JdbcClient jdbc;
    private final PorteePlateforme portee;
    private final JsonMapper json;

    public FournisseurIdentiteAdaptateur(JdbcClient jdbc, PorteePlateforme portee, JsonMapper json) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.json = json;
    }

    @Override
    @Transactional
    public void enregistrer(FournisseurIdentite fournisseur) {
        portee.appliquer();
        try {
            int lignes = jdbc.sql(LocataireSql.ENREGISTRER_FOURNISSEUR).param("id", fournisseur.locataire().valeur())
                    .param("fournisseur", json.writeValueAsString(FournisseurIdentiteMappeur.document(fournisseur))).update();
            if (lignes == 0) {
                throw new LocataireIntrouvable();
            }
        } catch (DataAccessException erreur) {
            throw ViolationUnicite.traduire(erreur, EmetteurDejaUtilise::new);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FournisseurIdentite> charger(LocataireId locataire) {
        portee.appliquer();
        return parIdentifiant(locataire).map(document -> FournisseurIdentiteMappeur.domaine(locataire, document));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ReglageFournisseurVue> duLocataire(LocataireId locataire) {
        portee.appliquer();
        return parIdentifiant(locataire).map(document -> new ReglageFournisseurVue(
                FournisseurIdentiteMappeur.vue(locataire, document), document.estActif(), document.estVisibleAuChoix()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FournisseurIdentiteVue> actifDuLocataire(LocataireId locataire) {
        portee.appliquer();
        return parIdentifiant(locataire).filter(FournisseurIdentiteEnregistrement::estActif)
                .map(document -> FournisseurIdentiteMappeur.vue(locataire, document));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FournisseurIdentiteVue> actifParEmetteur(String emetteur) {
        portee.appliquer();
        return jdbc.sql(LocataireSql.FOURNISSEUR_PAR_EMETTEUR).param("emetteur", emetteur)
                .query((ligne, rang) -> FournisseurIdentiteMappeur.vue(new LocataireId(ligne.getObject("locataire_id", UUID.class)),
                        document(ligne.getString("fournisseur")))).optional();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrganisationVue> parCode(CodeLocataire code) {
        portee.appliquer();
        return jdbc.sql(LocataireSql.ORGANISATION_PAR_CODE).param("code", code.valeur())
                .query((ligne, rang) -> FournisseurIdentiteMappeur.organisation(ligne.getString("code"), ligne.getString("nom"),
                        document(ligne.getString("fournisseur")))).optional();
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<OrganisationListeeVue> visibles() {
        portee.appliquer();
        return jdbc.sql(LocataireSql.ORGANISATIONS_VISIBLES).param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> new OrganisationListeeVue(ligne.getString("code"), ligne.getString("nom"))).list();
    }

    private Optional<FournisseurIdentiteEnregistrement> parIdentifiant(LocataireId locataire) {
        return jdbc.sql(LocataireSql.FOURNISSEUR).param("id", locataire.valeur()).query(String.class).optional().map(this::document);
    }

    private FournisseurIdentiteEnregistrement document(String texte) {
        return json.readValue(texte, FournisseurIdentiteEnregistrement.class);
    }
}
