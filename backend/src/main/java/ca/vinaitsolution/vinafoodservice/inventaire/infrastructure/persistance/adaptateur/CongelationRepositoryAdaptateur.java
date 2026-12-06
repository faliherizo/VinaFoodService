package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Congelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.RetraitCongelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.CongelationRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CongelationId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DureeConservation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DureeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Emplacement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ProduitCongele;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeProduitCongele;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.mappeur.LignesParSiteMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.sql.LotsSql;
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
 * Registre de congélation et retraits dans {@code inventaire.congelation} et {@code inventaire.retrait_congelation} (ADR 0133) :
 * INSERT seulement ; ce qui reste au congélateur se calcule en SQL (lot congelé, ou quantité moins retraits) ; RLS forcée.
 */
@Repository
public class CongelationRepositoryAdaptateur implements CongelationRepository, CongelationsLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public CongelationRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Congelation congelation) {
        Ecriture ecriture = congelation.ecriture();
        portee.appliquer(ecriture.locataire());
        ProduitCongele produit = congelation.produit();
        Congelation.Conservation conservation = congelation.conservation();
        Emplacement emplacement = congelation.emplacement();
        jdbc.sql(LotsSql.AJOUT_CONGELATION).param("locataire", ecriture.locataire().valeur()).param("id", congelation.id().valeur())
                .param("site", ecriture.site().valeur()).param("type", produit.type().name()).param("nom", produit.nom())
                .param("denree", produit.denree().map(DenreeId::valeur).orElse(null))
                .param("lot", produit.lot().map(LotId::valeur).orElse(null))
                .param("surplus", produit.surplus().map(SurplusId::valeur).orElse(null))
                .param("quantite", congelation.quantite().valeur())
                .param("unite", congelation.quantite().unite().map(UniteId::valeur).orElse(null))
                .param("congeleLe", conservation.congeleLe()).param("duree", conservation.duree().valeur())
                .param("dureeCode", conservation.dureeConservation().periode().toString()).param("lieu", emplacement.lieu().valeur())
                .param("nomLieu", emplacement.nomLieu()).param("precision", emplacement.precision().orElse(null))
                .param("limite", congelation.utiliserAuPlusTard()).param("auteur", ecriture.auteur().sujet())
                .param("le", MouvementRepositoryAdaptateur.horodatage(ecriture.le())).update();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Congelation> congelation(LocataireId locataire, CongelationId congelation) {
        portee.appliquer(locataire);
        return jdbc.sql(LotsSql.CONGELATION).param("locataire", locataire.valeur()).param("id", congelation.valeur())
                .query((ligne, rang) -> congelation(locataire, ligne)).optional();
    }

    @Override
    @Transactional
    public void retirer(RetraitCongelation retrait) {
        Ecriture ecriture = retrait.ecriture();
        portee.appliquer(ecriture.locataire());
        jdbc.sql(LotsSql.AJOUT_RETRAIT).param("locataire", ecriture.locataire().valeur()).param("id", retrait.id())
                .param("congelation", retrait.congelation().valeur()).param("quantite", retrait.quantite())
                .param("auteur", ecriture.auteur().sujet()).param("le", MouvementRepositoryAdaptateur.horodatage(ecriture.le())).update();
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal retire(LocataireId locataire, CongelationId congelation) {
        portee.appliquer(locataire);
        return jdbc.sql(LotsSql.RETIRE).param("locataire", locataire.valeur()).param("congelation", congelation.valeur())
                .query(BigDecimal.class).single();
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal congeleDuSurplus(LocataireId locataire, SurplusId surplus) {
        portee.appliquer(locataire);
        return jdbc.sql(LotsSql.CONGELE_DU_SURPLUS).param("locataire", locataire.valeur()).param("surplus", surplus.valeur())
                .query(BigDecimal.class).single();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CongelationLueVue> congelations(LocataireId locataire, SiteId site, boolean seulementAuCongelateur, Pagination pagination) {
        portee.appliquer(locataire);
        long total = jdbc.sql(LotsSql.COMPTE_CONGELATIONS).param("locataire", locataire.valeur()).param("site", site.valeur())
                .param("seulementAuCongelateur", seulementAuCongelateur).query(Long.class).single();
        List<CongelationLueVue> elements = jdbc.sql(LotsSql.CONGELATIONS).param("locataire", locataire.valeur())
                .param("site", site.valeur()).param("seulementAuCongelateur", seulementAuCongelateur)
                .param("taille", pagination.taille()).param("decalage", pagination.decalage())
                .query((ligne, rang) -> vue(ligne)).list();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, les « parSite » (≤ 100) premières inscriptions à échéance")
    public Map<SiteId, List<CongelationLueVue>> congelationsAEcheance(LocataireId locataire, Set<SiteId> sites, LocalDate auPlusTard,
                                                                      int parSite) {
        if (sites.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return LignesParSiteMappeur.regrouper(jdbc.sql(LotsSql.CONGELATIONS_A_ECHEANCE_DES_SITES).param("locataire", locataire.valeur())
                .param("sites", LignesParSiteMappeur.identifiants(sites)).param("horizon", auPlusTard).param("parSite", parSite)
                .query((ligne, rang) -> Map.entry(LignesParSiteMappeur.site(ligne), vue(ligne))).list());
    }

    private static Congelation congelation(LocataireId locataire, ResultSet ligne) throws SQLException {
        Ecriture ecriture = new Ecriture(locataire, new SiteId(ligne.getObject("site_id", UUID.class)), new Acteur(ligne.getString("auteur")),
                ligne.getObject("enregistre_le", OffsetDateTime.class).toInstant());
        TypeProduitCongele type = TypeProduitCongele.valueOf(ligne.getString("type_produit"));
        ProduitCongele produit = new ProduitCongele(type, ligne.getString("nom_produit"), uuid(ligne, "denree_id").map(DenreeId::new),
                uuid(ligne, "lot_id").map(LotId::new), uuid(ligne, "surplus_id").map(SurplusId::new));
        Congelation.Conservation conservation = new Congelation.Conservation(ligne.getObject("congele_le", LocalDate.class),
                new DureeId(ligne.getObject("duree_id", UUID.class)), DureeConservation.lire(ligne.getString("duree_code")).orElseThrow());
        return new Congelation(new CongelationId(ligne.getObject("id", UUID.class)), ecriture, produit,
                new Congelation.Quantite(ligne.getBigDecimal("quantite"), uuid(ligne, "unite_id").map(UniteId::new)), conservation,
                new Emplacement(new LieuId(ligne.getObject("lieu_id", UUID.class)), ligne.getString("nom_lieu"),
                        Optional.ofNullable(ligne.getString("precision_emplacement"))));
    }

    private static CongelationLueVue vue(ResultSet ligne) throws SQLException {
        return new CongelationLueVue(ligne.getObject("id", UUID.class),
                new CongelationLueVue.Produit(TypeProduitCongele.valueOf(ligne.getString("type_produit")), ligne.getString("nom_produit"),
                        uuid(ligne, "denree_id"), uuid(ligne, "lot_id"), Optional.ofNullable(ligne.getString("numero_lot")),
                        uuid(ligne, "surplus_id")),
                new CongelationLueVue.Quantites(ligne.getBigDecimal("quantite"), ligne.getBigDecimal("restante"), uuid(ligne, "unite_id")),
                new CongelationLueVue.Conservation(ligne.getObject("congele_le", LocalDate.class), ligne.getObject("duree_id", UUID.class),
                        ligne.getString("duree_code"), ligne.getObject("utiliser_au_plus_tard", LocalDate.class)),
                new CongelationLueVue.Emplacement(ligne.getObject("lieu_id", UUID.class), ligne.getString("nom_lieu"),
                        Optional.ofNullable(ligne.getString("precision_emplacement"))),
                new CongelationLueVue.Trace(ligne.getString("auteur"), ligne.getObject("enregistre_le", OffsetDateTime.class).toInstant()));
    }

    private static Optional<UUID> uuid(ResultSet ligne, String colonne) throws SQLException {
        return Optional.ofNullable(ligne.getObject(colonne, UUID.class));
    }
}
