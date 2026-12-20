package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ImputationsLots;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.LotRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SoldeLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.mappeur.LignesParSiteMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.sql.LotsSql;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Lots et imputations dans {@code inventaire.lot} et {@code inventaire.imputation_lot} (ADR 0132) : INSERT seulement — le rôle
 * applicatif n'a ni UPDATE ni DELETE —, quantités restantes en SQL agrégé, RLS forcée (le tenant est posé à chaque transaction).
 */
@Repository
public class LotRepositoryAdaptateur implements LotRepository, LotsLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public LotRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Lot lot) {
        Ecriture creation = lot.creation();
        portee.appliquer(creation.locataire());
        CaracteristiquesLot caracteristiques = lot.caracteristiques();
        jdbc.sql(LotsSql.AJOUT_LOT).param("locataire", creation.locataire().valeur()).param("id", lot.id().valeur())
                .param("site", creation.site().valeur()).param("denree", lot.denree().valeur()).param("unite", lot.unite().valeur())
                .param("numero", caracteristiques.numero().orElse(null)).param("peremption", caracteristiques.peremption().orElse(null))
                .param("lieu", caracteristiques.lieu().map(LieuId::valeur).orElse(null)).param("congeleLe", lot.congeleLe().orElse(null))
                .param("parent", lot.parent().map(LotId::valeur).orElse(null)).param("par", creation.auteur().sujet())
                .param("le", MouvementRepositoryAdaptateur.horodatage(creation.le())).update();
    }

    @Override
    @Transactional
    public void imputer(ImputationsLots imputations) {
        Ecriture ecriture = imputations.ecriture();
        portee.appliquer(ecriture.locataire());
        for (ImputationLot imputation : imputations.imputations()) {
            try {
                jdbc.sql(LotsSql.AJOUT_IMPUTATION).param("locataire", ecriture.locataire().valeur()).param("lot", imputation.lot().valeur())
                        .param("quantite", imputation.quantite()).param("raison", imputation.raison().name())
                        .param("mouvement", imputation.mouvement().map(MouvementId::valeur).orElse(null))
                        .param("auteur", ecriture.auteur().sujet()).param("le", MouvementRepositoryAdaptateur.horodatage(ecriture.le()))
                        .update();
            } catch (DataIntegrityViolationException lotInconnu) {
                throw new IllegalArgumentException("lot inconnu du tenant : " + imputation.lot().valeur(), lotInconnu);
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Lot> lot(LocataireId locataire, LotId lot) {
        portee.appliquer(locataire);
        return jdbc.sql(LotsSql.LOT).param("locataire", locataire.valeur()).param("id", lot.valeur())
                .query((ligne, rang) -> lot(locataire, ligne)).optional();
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal restant(LocataireId locataire, LotId lot) {
        portee.appliquer(locataire);
        return jdbc.sql(LotsSql.RESTANT).param("locataire", locataire.valeur()).param("lot", lot.valeur()).query(BigDecimal.class).single();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SoldeLot> soldes(LocataireId locataire, SiteId site, DenreeId denree) {
        portee.appliquer(locataire);
        return jdbc.sql(LotsSql.SOLDES).param("locataire", locataire.valeur()).param("site", site.valeur()).param("denree", denree.valeur())
                .query((ligne, rang) -> new SoldeLot(new LotId(ligne.getObject("id", UUID.class)),
                        Optional.ofNullable(ligne.getObject("peremption", LocalDate.class)),
                        ligne.getObject("cree_le", OffsetDateTime.class).toInstant(), ligne.getBigDecimal("restant"))).list();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LotLuVue> lots(LocataireId locataire, SiteId site, CriteresLots criteres, Pagination pagination) {
        portee.appliquer(locataire);
        long total = filtre(jdbc.sql(LotsSql.COMPTE_LOTS), locataire, site, criteres).query(Long.class).single();
        List<LotLuVue> elements = filtre(jdbc.sql(LotsSql.LOTS), locataire, site, criteres).param("taille", pagination.taille())
                .param("decalage", pagination.decalage()).query((ligne, rang) -> lotLu(ligne)).list();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, les « parSite » (≤ 100) premiers lots à échéance")
    public Map<SiteId, List<LotLuVue>> lotsAEcheance(LocataireId locataire, Set<SiteId> sites, LocalDate auPlusTard, int parSite) {
        if (sites.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return LignesParSiteMappeur.regrouper(jdbc.sql(LotsSql.LOTS_A_ECHEANCE_DES_SITES).param("locataire", locataire.valeur())
                .param("sites", LignesParSiteMappeur.identifiants(sites)).param("horizon", auPlusTard).param("parSite", parSite)
                .query((ligne, rang) -> Map.entry(LignesParSiteMappeur.site(ligne), lotLu(ligne))).list());
    }

    private static LotLuVue lotLu(ResultSet ligne) throws SQLException {
        return new LotLuVue(ligne.getObject("id", UUID.class), ligne.getObject("denree_id", UUID.class),
                ligne.getObject("unite_id", UUID.class), Optional.ofNullable(ligne.getString("numero")),
                Optional.ofNullable(ligne.getObject("peremption", LocalDate.class)), Optional.ofNullable(ligne.getObject("lieu_id", UUID.class)),
                Optional.ofNullable(ligne.getObject("congele_le", LocalDate.class)), ligne.getBigDecimal("restant"),
                ligne.getObject("cree_le", OffsetDateTime.class).toInstant());
    }

    private static JdbcClient.StatementSpec filtre(JdbcClient.StatementSpec requete, LocataireId locataire, SiteId site,
                                                   CriteresLots criteres) {
        return requete.param("locataire", locataire.valeur()).param("site", site.valeur())
                .param("denree", criteres.denree().map(DenreeId::valeur).orElse(null))
                .param("horizon", criteres.peremptionAuPlusTard().orElse(null)).param("numero", criteres.numero().orElse(null));
    }

    private static Lot lot(LocataireId locataire, ResultSet ligne) throws SQLException {
        Ecriture creation = new Ecriture(locataire, new SiteId(ligne.getObject("site_id", UUID.class)), new Acteur(ligne.getString("cree_par")),
                ligne.getObject("cree_le", OffsetDateTime.class).toInstant());
        CaracteristiquesLot caracteristiques = new CaracteristiquesLot(Optional.ofNullable(ligne.getObject("peremption", LocalDate.class)),
                Optional.ofNullable(ligne.getString("numero")), Optional.ofNullable(ligne.getObject("lieu_id", UUID.class)).map(LieuId::new));
        return new Lot(new LotId(ligne.getObject("id", UUID.class)), creation, new DenreeId(ligne.getObject("denree_id", UUID.class)),
                new UniteId(ligne.getObject("unite_id", UUID.class)), caracteristiques,
                Optional.ofNullable(ligne.getObject("congele_le", LocalDate.class)),
                Optional.ofNullable(ligne.getObject("parent_id", UUID.class)).map(LotId::new));
    }
}
