package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.PrisesLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DernierComptageVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LigneLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.LigneComptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.PriseInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseDejaEnCours;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseTerminee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.PriseInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Comptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.EtatPrise;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PeriodiciteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.mappeur.LignesParSiteMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.sql.InventaireSql;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Prises d'inventaire dans {@code inventaire.prise} et {@code inventaire.ligne_comptage}, RLS forcée. Une seule prise en cours par
 * site (index unique partiel) ; une prise terminée et ses lignes sont immuables (déclencheur de la base).
 */
@Repository
public class PriseInventaireRepositoryAdaptateur implements PriseInventaireRepository, PrisesLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public PriseInventaireRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PriseInventaire> charger(LocataireId locataire, PriseId prise) {
        return prise(locataire, prise).map(lue -> {
            Map<DenreeId, LigneComptage> lignes = new LinkedHashMap<>();
            jdbc.sql(InventaireSql.LIGNES).param("locataire", locataire.valeur()).param("prise", prise.valeur())
                    .query((ligne, rang) -> ligneComptage(ligne)).list().forEach(ligne -> lignes.put(ligne.denree(), ligne));
            return new PriseInventaire(locataire, prise, new PriseInventaire.Entete(new SiteId(lue.siteId()),
                    new PeriodiciteId(lue.periodiciteId()), new Acteur(lue.commenceePar()), lue.commenceeLe()), lue.etat(),
                    lue.termineeLe(), lignes);
        });
    }

    @Override
    @Transactional
    public void ajouter(PriseInventaire prise) {
        portee.appliquer(prise.locataire());
        PriseInventaire.Entete entete = prise.entete();
        try {
            jdbc.sql(InventaireSql.AJOUT_PRISE).param("locataire", prise.locataire().valeur()).param("id", prise.id().valeur())
                    .param("site", entete.site().valeur()).param("periodicite", entete.periodicite().valeur())
                    .param("par", entete.commenceePar().sujet()).param("le", MouvementRepositoryAdaptateur.horodatage(entete.commenceeLe()))
                    .update();
        } catch (DuplicateKeyException enCours) {
            throw new PriseDejaEnCours();
        }
        prise.lignes().keySet().forEach(denree -> jdbc.sql(InventaireSql.AJOUT_LIGNE).param("locataire", prise.locataire().valeur())
                .param("prise", prise.id().valeur()).param("denree", denree.valeur()).update());
    }

    @Override
    @Transactional
    public void enregistrerLigne(PriseInventaire prise, DenreeId denree) {
        portee.appliquer(prise.locataire());
        LigneComptage ligne = prise.ligne(denree).orElseThrow();
        Comptage compte = ligne.comptage().orElseThrow();
        Ecart ecart = ligne.ecartConstate().orElseThrow();
        jdbc.sql(InventaireSql.COMPTE_LIGNE).param("locataire", prise.locataire().valeur()).param("prise", prise.id().valeur())
                .param("denree", denree.valeur()).param("quantite", compte.quantite()).param("confirmee", compte.estConfirme())
                .param("par", compte.par().sujet()).param("le", MouvementRepositoryAdaptateur.horodatage(compte.le()))
                .param("theorique", ecart.theorique()).param("ecart", ecart.quantite()).update();
    }

    @Override
    @Transactional
    public void enregistrerTerminaison(PriseInventaire prise) {
        portee.appliquer(prise.locataire());
        boolean estEnCours = jdbc.sql(InventaireSql.PRISE_EN_COURS_VERROUILLEE).param("locataire", prise.locataire().valeur())
                .param("id", prise.id().valeur()).query(UUID.class).optional().isPresent();
        if (!estEnCours) {
            throw new PriseTerminee();
        }
        jdbc.sql(InventaireSql.TERMINER_PRISE).param("locataire", prise.locataire().valeur()).param("id", prise.id().valeur())
                .param("le", MouvementRepositoryAdaptateur.horodatage(prise.termineeLe().orElseThrow())).update();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PriseLueVue> prises(LocataireId locataire, SiteId site, Pagination pagination) {
        portee.appliquer(locataire);
        long total = jdbc.sql(InventaireSql.COMPTE_PRISES).param("locataire", locataire.valeur()).param("site", site.valeur())
                .query(Long.class).single();
        List<PriseLueVue> elements = jdbc.sql(InventaireSql.PRISES_SITE).param("locataire", locataire.valeur()).param("site", site.valeur())
                .param("taille", pagination.taille()).param("decalage", pagination.decalage()).query((ligne, rang) -> prise(ligne)).list();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PriseLueVue> prise(LocataireId locataire, PriseId prise) {
        portee.appliquer(locataire);
        return jdbc.sql(InventaireSql.PRISE).param("locataire", locataire.valeur()).param("id", prise.valeur())
                .query((ligne, rang) -> prise(ligne)).optional();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PriseLueVue> enCours(LocataireId locataire, SiteId site) {
        return priseDuSite(InventaireSql.PRISE_EN_COURS, locataire, site);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PriseLueVue> derniereTerminee(LocataireId locataire, SiteId site) {
        return priseDuSite(InventaireSql.DERNIERE_PRISE_TERMINEE, locataire, site);
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<LigneLueVue> lignes(LocataireId locataire, PriseId prise) {
        portee.appliquer(locataire);
        return jdbc.sql(InventaireSql.LIGNES).param("locataire", locataire.valeur()).param("prise", prise.valeur())
                .query((ligne, rang) -> new LigneLueVue(ligne.getObject("denree_id", UUID.class), Optional.ofNullable(ligne.getBigDecimal("quantite")),
                        ligne.getBoolean("est_confirmee"), Optional.ofNullable(ligne.getBigDecimal("theorique")))).list();
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<DernierComptageVue> derniersComptages(LocataireId locataire, SiteId site) {
        portee.appliquer(locataire);
        return jdbc.sql(InventaireSql.DERNIERS_COMPTAGES).param("locataire", locataire.valeur()).param("site", site.valeur())
                .query((ligne, rang) -> dernierComptage(ligne)).list();
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 6 000 derniers comptes (catalogue)")
    public Map<SiteId, List<DernierComptageVue>> derniersComptagesDesSites(LocataireId locataire, Set<SiteId> sites) {
        if (sites.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return LignesParSiteMappeur.regrouper(jdbc.sql(InventaireSql.DERNIERS_COMPTAGES_DES_SITES).param("locataire", locataire.valeur())
                .param("sites", LignesParSiteMappeur.identifiants(sites))
                .query((ligne, rang) -> Map.entry(LignesParSiteMappeur.site(ligne), dernierComptage(ligne))).list());
    }

    private static DernierComptageVue dernierComptage(ResultSet ligne) throws SQLException {
        return new DernierComptageVue(ligne.getObject("denree_id", UUID.class), ligne.getBigDecimal("quantite"),
                ligne.getObject("terminee_le", OffsetDateTime.class).toInstant(), ligne.getBigDecimal("theorique"));
    }

    private Optional<PriseLueVue> priseDuSite(String requete, LocataireId locataire, SiteId site) {
        portee.appliquer(locataire);
        return jdbc.sql(requete).param("locataire", locataire.valeur()).param("site", site.valeur())
                .query((ligne, rang) -> prise(ligne)).optional();
    }

    private static PriseLueVue prise(ResultSet ligne) throws SQLException {
        return new PriseLueVue(ligne.getObject("id", UUID.class), ligne.getObject("site_id", UUID.class),
                ligne.getObject("periodicite_id", UUID.class), EtatPrise.valueOf(ligne.getString("etat")), ligne.getString("commencee_par"),
                ligne.getObject("commencee_le", OffsetDateTime.class).toInstant(),
                Optional.ofNullable(ligne.getObject("terminee_le", OffsetDateTime.class)).map(OffsetDateTime::toInstant),
                new PriseLueVue.Decompte(ligne.getLong("comptees"), ligne.getLong("a_compter"), ligne.getLong("a_confirmer")));
    }

    private static LigneComptage ligneComptage(ResultSet ligne) throws SQLException {
        DenreeId denree = new DenreeId(ligne.getObject("denree_id", UUID.class));
        Optional<BigDecimal> quantite = Optional.ofNullable(ligne.getBigDecimal("quantite"));
        Optional<Comptage> comptage = quantite.isEmpty() ? Optional.empty() : Optional.of(new Comptage(quantite.get(),
                ligne.getBoolean("est_confirmee"), new Acteur(ligne.getString("comptee_par")),
                ligne.getObject("comptee_le", OffsetDateTime.class).toInstant()));
        Optional<BigDecimal> theorique = Optional.ofNullable(ligne.getBigDecimal("theorique"));
        return new LigneComptage(denree, comptage, comptage.flatMap(compte -> theorique.map(valeur -> new Ecart(compte.quantite(), valeur))));
    }
}
