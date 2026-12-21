package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresMouvements;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.BilanLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.MouvementLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.StockSiteVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.MouvementInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.MouvementRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MotifId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.depot.MouvementDepot;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.mappeur.LignesParSiteMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.sql.InventaireSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Journal des mouvements dans {@code inventaire.mouvement} (ADR 0123) : INSERT seulement — le rôle applicatif n'a d'ailleurs ni
 * UPDATE ni DELETE sur la table —, positions et bilans calculés en SQL agrégé, RLS forcée (le tenant est posé à chaque transaction).
 */
@Repository
public class MouvementRepositoryAdaptateur implements MouvementRepository, MouvementsLecture {

    private final JdbcClient jdbc;
    private final MouvementDepot depot;
    private final PorteeLocataire portee;

    public MouvementRepositoryAdaptateur(JdbcClient jdbc, MouvementDepot depot, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(MouvementInventaire mouvement) {
        portee.appliquer(mouvement.ecriture().locataire());
        DemandeMouvement demande = mouvement.demande();
        Optional<Motif> motif = demande.justification().motif();
        Optional<OrigineMouvement> origine = demande.justification().origine();
        jdbc.sql(InventaireSql.AJOUT_MOUVEMENT).param("locataire", mouvement.ecriture().locataire().valeur())
                .param("id", mouvement.id().valeur()).param("site", mouvement.ecriture().site().valeur())
                .param("denree", demande.denree().valeur()).param("nature", demande.nature().name())
                .param("quantite", demande.quantite()).param("unite", demande.unite().valeur())
                .param("cout", mouvement.valorisation().coutUnitaire()).param("valeur", mouvement.valorisation().valeur())
                .param("motif", motif.map(Motif::motif).map(MotifId::valeur).orElse(null))
                .param("commentaire", motif.flatMap(Motif::commentaire).orElse(null))
                .param("origineType", origine.map(OrigineMouvement::type).map(Enum::name).orElse(null))
                .param("origineId", origine.map(OrigineMouvement::id).orElse(null))
                .param("auteur", mouvement.ecriture().auteur().sujet()).param("survenuLe", horodatage(mouvement.ecriture().le()))
                .update();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existe(LocataireId locataire, SiteId site, OrigineMouvement origine, DenreeId denree) {
        portee.appliquer(locataire);
        return jdbc.sql(InventaireSql.EXISTE_ORIGINE).param("locataire", locataire.valeur()).param("site", site.valeur())
                .param("origineType", origine.type().name())
                .param("origineId", origine.id()).param("denree", denree.valeur()).query(Boolean.class).single();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean aUnMouvementHors(LocataireId locataire, SiteId site, TypeOrigine origine) {
        portee.appliquer(locataire);
        return jdbc.sql(InventaireSql.MOUVEMENT_HORS_ORIGINE).param("locataire", locataire.valeur()).param("site", site.valeur())
                .param("origineType", origine.name()).query(Boolean.class).single();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Instant> premierMouvement(LocataireId locataire, SiteId site) {
        portee.appliquer(locataire);
        return depot.premierMouvement(locataire.valeur(), site.valeur());
    }

    @Override
    @Transactional(readOnly = true)
    public Position position(LocataireId locataire, SiteId site, DenreeId denree) {
        portee.appliquer(locataire);
        return jdbc.sql(InventaireSql.POSITION).param("locataire", locataire.valeur()).param("site", site.valeur())
                .param("denree", denree.valeur()).query((ligne, rang) -> position(ligne)).optional().orElse(Position.VIDE);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<DenreeId, Position> positions(LocataireId locataire, SiteId site) {
        portee.appliquer(locataire);
        return jdbc.sql(InventaireSql.POSITIONS_SITE).param("locataire", locataire.valeur()).param("site", site.valeur())
                .query((ligne, rang) -> Map.entry(new DenreeId(ligne.getObject("denree_id", UUID.class)), position(ligne))).list()
                .stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<PositionVue> positionsDuSite(LocataireId locataire, SiteId site) {
        portee.appliquer(locataire);
        return jdbc.sql(InventaireSql.POSITIONS_SITE).param("locataire", locataire.valeur()).param("site", site.valeur())
                .query((ligne, rang) -> positionVue(ligne)).list();
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 6 000 positions (catalogue)")
    public Map<SiteId, List<PositionVue>> positionsDesSites(LocataireId locataire, Set<SiteId> sites) {
        if (sites.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return LignesParSiteMappeur.regrouper(jdbc.sql(InventaireSql.POSITIONS_DES_SITES).param("locataire", locataire.valeur())
                .param("sites", LignesParSiteMappeur.identifiants(sites))
                .query((ligne, rang) -> Map.entry(LignesParSiteMappeur.site(ligne), positionVue(ligne))).list());
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<StockSiteVue> stocks(LocataireId locataire) {
        portee.appliquer(locataire);
        return jdbc.sql(InventaireSql.STOCKS).param("locataire", locataire.valeur())
                .query((ligne, rang) -> new StockSiteVue(ligne.getObject("site_id", UUID.class), ligne.getBigDecimal("valeur"),
                        ligne.getLong("denrees"))).list();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MouvementLuVue> mouvements(LocataireId locataire, SiteId site, CriteresMouvements criteres, Pagination pagination) {
        portee.appliquer(locataire);
        long total = filtre(jdbc.sql(InventaireSql.COMPTE_MOUVEMENTS), locataire, site, criteres).query(Long.class).single();
        List<MouvementLuVue> elements = filtre(jdbc.sql(InventaireSql.MOUVEMENTS), locataire, site, criteres)
                .param("taille", pagination.taille()).param("decalage", pagination.decalage())
                .query((ligne, rang) -> mouvement(ligne)).list();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "période ≤ 366 jours ; ≤ 6 000 denrées × 6 natures × 2 signes")
    public List<BilanLuVue> bilan(LocataireId locataire, SiteId site, CriteresMouvements criteres) {
        portee.appliquer(locataire);
        return filtre(jdbc.sql(InventaireSql.BILAN), locataire, site, criteres)
                .query((ligne, rang) -> new BilanLuVue(ligne.getObject("denree_id", UUID.class), NatureMouvement.valueOf(ligne.getString("nature")),
                        ligne.getInt("signe"), ligne.getBigDecimal("quantite"), ligne.getBigDecimal("valeur"))).list();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BigDecimal> valeurDesEcarts(LocataireId locataire, PriseId prise) {
        portee.appliquer(locataire);
        return jdbc.sql(InventaireSql.VALEUR_ECARTS).param("locataire", locataire.valeur()).param("prise", prise.valeur())
                .query((ligne, rang) -> Optional.ofNullable(ligne.getBigDecimal(1))).single();
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<PositionVue> positionsDesDenrees(LocataireId locataire, SiteId site, Set<DenreeId> denrees) {
        if (denrees.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return jdbc.sql(InventaireSql.POSITIONS_DENREES).param("locataire", locataire.valeur()).param("site", site.valeur())
                .param("denrees", denrees.stream().map(DenreeId::valeur).toList()).query((ligne, rang) -> positionVue(ligne)).list();
    }

    private static JdbcClient.StatementSpec filtre(JdbcClient.StatementSpec requete, LocataireId locataire, SiteId site,
                                                   CriteresMouvements criteres) {
        return requete.param("locataire", locataire.valeur()).param("site", site.valeur())
                .param("denree", criteres.denree().map(DenreeId::valeur).orElse(null))
                .param("du", criteres.du().map(MouvementRepositoryAdaptateur::horodatage).orElse(null))
                .param("au", criteres.au().map(MouvementRepositoryAdaptateur::horodatage).orElse(null));
    }

    private static Position position(ResultSet ligne) throws SQLException {
        return new Position(ligne.getBigDecimal("quantite"), ligne.getBigDecimal("valeur"),
                Optional.ofNullable(ligne.getBigDecimal("dernier_cout")));
    }

    private static PositionVue positionVue(ResultSet ligne) throws SQLException {
        return new PositionVue(ligne.getObject("denree_id", UUID.class), ligne.getBigDecimal("quantite"), ligne.getBigDecimal("valeur"));
    }

    private static MouvementLuVue mouvement(ResultSet ligne) throws SQLException {
        String origineType = ligne.getString("origine_type");
        Optional<OrigineMouvement> origine = Optional.ofNullable(origineType)
                .map(type -> new OrigineMouvement(TypeOrigine.valueOf(type), uuid(ligne, "origine_id")));
        return new MouvementLuVue(ligne.getObject("id", UUID.class), NatureMouvement.valueOf(ligne.getString("nature")),
                ligne.getObject("denree_id", UUID.class), ligne.getBigDecimal("quantite"), ligne.getObject("unite_id", UUID.class),
                ligne.getBigDecimal("cout_unitaire"), ligne.getBigDecimal("valeur"), Optional.ofNullable(ligne.getObject("motif_id", UUID.class)),
                Optional.ofNullable(ligne.getString("commentaire")), origine, ligne.getString("auteur"),
                ligne.getObject("survenu_le", OffsetDateTime.class).toInstant());
    }

    private static UUID uuid(ResultSet ligne, String colonne) {
        try {
            return ligne.getObject(colonne, UUID.class);
        } catch (SQLException erreur) {
            throw new IllegalStateException(colonne, erreur);
        }
    }

    static OffsetDateTime horodatage(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
