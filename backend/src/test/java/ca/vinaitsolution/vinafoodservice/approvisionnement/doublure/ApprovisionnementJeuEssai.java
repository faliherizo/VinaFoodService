package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * Jeu d'essai des commandes sur PostgreSQL réel : le bottin, les fournisseurs et les prix du coût de revient, plus un type de repas
 * désigné pour la prévision, un contingent de 20 travailleurs toujours présents au site et un cycle de 7 jours approuvé à partir de
 * demain, dont chaque dîner sert le sauté et le poulet à la crème. Chaque jour compte donc 10 portions de chaque recette : 3 kg de
 * poulet, 0,8 l de lait et 0,06 kg de farine.
 */
public final class ApprovisionnementJeuEssai {

    public static final int PRESENCES = 20;

    public final CoutJeuEssai cout;
    public final LocalDate debut = LocalDate.now(ZoneOffset.UTC).plusDays(1);
    public final UUID diner = UUID.randomUUID();
    public final UUID cycle = UUID.randomUUID();
    private final JdbcClient base;

    public ApprovisionnementJeuEssai(JdbcClient proprietaire) {
        this.base = proprietaire;
        this.cout = new CoutJeuEssai(proprietaire);
    }

    /** Écrit tout le jeu ; rend ce jeu pour chaîner. */
    public ApprovisionnementJeuEssai preparer() {
        cout.preparer();
        typeDeRepas();
        presences();
        cycle();
        return this;
    }

    public UUID locataire() {
        return cout.locataire;
    }

    private void typeDeRepas() {
        UUID catalogue = UUID.randomUUID();
        base.sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (:t, :c, 'TYPES_REPAS', "
                + "CAST('{\"fr-CA\": \"Types de repas\"}' AS jsonb))").param("t", cout.locataire).param("c", catalogue).update();
        base.sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du) "
                        + "VALUES (:t, :id, :c, 'DINER', CAST('{\"fr-CA\": \"Dîner\"}' AS jsonb), 1, DATE '2000-01-01')")
                .param("t", cout.locataire).param("id", diner).param("c", catalogue).update();
        base.sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) VALUES (:t, 'prevision.types-repas', :c)")
                .param("t", cout.locataire).param("c", catalogue).update();
    }

    private void presences() {
        UUID contingent = UUID.randomUUID();
        base.sql("INSERT INTO prevision.contingent (locataire_id, id, nom, effectif) VALUES (:t, :id, 'Équipe A', :effectif)")
                .param("t", cout.locataire).param("id", contingent).param("effectif", PRESENCES).update();
        base.sql("""
                INSERT INTO prevision.cedule (locataire_id, id, contingent_id, site_id, jours_presents, jours_absents, premiere_arrivee)
                VALUES (:t, :id, :c, :s, 60, 0, :arrivee)
                """).param("t", cout.locataire).param("id", UUID.randomUUID()).param("c", contingent).param("s", cout.site)
                .param("arrivee", debut.minusDays(10)).update();
    }

    private void cycle() {
        base.sql("""
                INSERT INTO menu.cycle_menus (locataire_id, id, site_id, nom, duree_jours, debut, etat, version, modifie_par, modifie_le,
                                              soumis_par, soumis_le, decide_par, decide_le)
                VALUES (:t, :id, :s, 'Cycle approuvé', 7, :debut, 'APPROUVE', 2, 'essai', now(), 'essai', now(), 'autre', now())
                """).param("t", cout.locataire).param("id", cycle).param("s", cout.site).param("debut", debut).update();
        for (int jour = 1; jour <= 7; jour++) {
            base.sql("""
                    INSERT INTO menu.repas_cycle (locataire_id, cycle_id, jour, type_repas_id, choix)
                    VALUES (:t, :c, :jour, :type, CAST(:choix AS uuid[]))
                    """).param("t", cout.locataire).param("c", cycle).param("jour", jour).param("type", diner)
                    .param("choix", "{" + cout.saute + "," + cout.pouletCreme + "}").update();
        }
    }
}
