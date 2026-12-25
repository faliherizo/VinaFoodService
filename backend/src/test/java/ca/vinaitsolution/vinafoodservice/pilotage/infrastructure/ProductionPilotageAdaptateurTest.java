package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ProductionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteObjetVue;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.ProductionPilotageContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Le contrat de la production vue du pilotage sur PostgreSQL : agrégats en base, RLS, pertes corrigées écartées (VF-24). */
class ProductionPilotageAdaptateurTest extends IntegrationPostgres implements ProductionPilotageContrat {

    @Autowired
    private ProductionPilotage production;

    private final JdbcClient base = proprietaire();

    @Override
    public ProductionPilotage production() {
        return production;
    }

    @Override
    public LocataireId tenant(Set<UUID> sites) {
        return new LocataireId(UUID.randomUUID());
    }

    @Override
    public void servir(LocataireId locataire, Servi servi) {
        base.sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee, produite,
                                                   servie, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :site, :jour, :type, :recette, :nom, :portions, :portions, :portions, 'essai', now())
                """).param("t", locataire.valeur()).param("site", servi.site()).param("jour", servi.jour())
                .param("type", servi.typeRepas()).param("recette", servi.recette()).param("nom", servi.nom())
                .param("portions", servi.portions()).update();
    }

    @Override
    public void perdre(LocataireId locataire, Perdu perdu) {
        inserer(locataire, perdu, UUID.randomUUID(), Optional.empty());
    }

    @Test
    void doitEcarterUnePerteCorrigeeEtLesProductionsSansServi() {
        // Arrange
        LocataireId locataire = tenant(Set.of());
        UUID site = UUID.randomUUID();
        UUID mets = UUID.randomUUID();
        UUID corrigee = UUID.randomUUID();
        inserer(locataire, new Perdu(site, JOUR, Optional.empty(), mets, new Perdu.Detail(true, "Pouding", new BigDecimal("9"),
                Optional.of(new BigDecimal("18")), false), Perdu.COMMUN), corrigee, Optional.empty());
        inserer(locataire, new Perdu(site, JOUR, Optional.empty(), mets, new Perdu.Detail(true, "Pouding", new BigDecimal("2"),
                Optional.of(new BigDecimal("4")), false), Perdu.COMMUN), UUID.randomUUID(), Optional.of(corrigee));
        base.sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee,
                                                   saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :site, :jour, gen_random_uuid(), gen_random_uuid(), 'Prévu', 10, 'essai', now())
                """).param("t", locataire.valeur()).param("site", site).param("jour", JOUR).update();

        // Act
        List<PerteObjetVue> pertes = production.pertes(locataire, new CriteresFenetre(Set.of(site), OCTOBRE));

        // Assert
        assertThat(pertes).singleElement().satisfies(perte -> {
            assertThat(perte.pertes().valeur()).hasValueSatisfying(valeur -> assertThat(valeur).isEqualByComparingTo("4"));
            assertThat(perte.pertes().portions()).isEqualByComparingTo("2");
        });
        assertThat(production.servis(locataire, new CriteresFenetre(Set.of(site), OCTOBRE))).isEmpty();
    }

    @Test
    void doitClasserUnePerteCorrigeeSousLaCauseDeSaCorrection() {
        // Arrange
        LocataireId locataire = tenant(Set.of());
        UUID site = UUID.randomUUID();
        UUID mets = UUID.randomUUID();
        UUID corrigee = UUID.randomUUID();
        Perdu.Classement surproduction = new Perdu.Classement(Perdu.COMMUN.categorie(), UUID.randomUUID());
        inserer(locataire, new Perdu(site, JOUR, Optional.empty(), mets, pouding("5", "10"), Perdu.COMMUN), corrigee, Optional.empty());
        inserer(locataire, new Perdu(site, JOUR, Optional.empty(), mets, pouding("3", "6"), surproduction), UUID.randomUUID(),
                Optional.of(corrigee));

        // Act
        List<PerteObjetVue> pertes = production.pertes(locataire, new CriteresFenetre(Set.of(site), OCTOBRE));

        // Assert
        assertThat(pertes).singleElement().satisfies(perte -> {
            assertThat(perte.classement()).isEqualTo(new PerteObjetVue.Classement(surproduction.categorie(), surproduction.cause()));
            assertThat(perte.pertes().portions()).isEqualByComparingTo("3");
        });
    }

    private static Perdu.Detail pouding(String portions, String valeur) {
        return new Perdu.Detail(true, "Pouding", new BigDecimal(portions), Optional.of(new BigDecimal(valeur)), false);
    }

    private void inserer(LocataireId locataire, Perdu perdu, UUID id, Optional<UUID> corrige) {
        base.sql("""
                INSERT INTO production.perte (locataire_id, id, site_id, jour, type_repas_id, objet_nature, objet_id, objet_nom, quantite,
                                              unite_id, categorie_id, cause_id, valeur, valeur_partielle, depassement_confirme, corrige_id,
                                              motif_correction, saisie_par, saisie_le)
                VALUES (:t, :id, :site, :jour, :type, :nature, :objet, :nom, :quantite, :unite, :categorie, :cause,
                        :valeur, :partielle, false, :corrige, :motif, 'essai', now())
                """).param("t", locataire.valeur()).param("id", id).param("site", perdu.site()).param("jour", perdu.jour())
                .param("type", perdu.typeRepas().orElse(null)).param("nature", perdu.detail().estUnMets() ? "METS" : "DENREE")
                .param("objet", perdu.objet()).param("nom", perdu.detail().nom()).param("quantite", perdu.detail().quantite())
                .param("unite", perdu.detail().estUnMets() ? null : UUID.randomUUID())
                .param("categorie", perdu.classement().categorie()).param("cause", perdu.classement().cause())
                .param("valeur", perdu.detail().valeur().orElse(null)).param("partielle", perdu.detail().estPartielle())
                .param("corrige", corrige.orElse(null)).param("motif", corrige.map(cle -> "Recompte").orElse(null)).update();
    }
}
