package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PopularitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.doublure.PopularitesMenuContrat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/**
 * Popularité prévue vue du menu sur PostgreSQL réel (VF-17) : le port publié de la prévision estime les repas demandés à partir des
 * portions servies de la production et du type de plat des recettes actives (jeu d'essai du coût de revient) ; même contrat que la
 * doublure. Six dîners observés la semaine passée, le sauté (casserole) et le pouding (dessert) offerts ensemble.
 */
class PopularitesMenuAdaptateurTest extends IntegrationPostgres implements PopularitesMenuContrat {

    @Autowired
    private PopularitesMenu popularites;

    @Autowired
    private Horloge horloge;

    private CoutJeuEssai jeu;
    private final UUID diner = UUID.randomUUID();

    @BeforeEach
    void preparerLeJeu() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        LocalDate aujourdhui = horloge.aujourdhui();
        for (int jours = 1; jours <= 6; jours++) {
            servir(aujourdhui.minusDays(jours), jeu.saute, 30 + jours);
            servir(aujourdhui.minusDays(jours), jeu.pouding, 10);
        }
    }

    private void servir(LocalDate jour, UUID recette, int servies) {
        proprietaire().sql("""
                INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee,
                                                   produite, servie, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :s, :jour, :repas, :r, 'Mets', 100, 100, :servie, 'essai', now())
                """).param("t", jeu.locataire).param("s", jeu.site).param("jour", jour).param("repas", diner).param("r", recette)
                .param("servie", servies).update();
    }

    @Override
    public PopularitesMenu popularites() {
        return popularites;
    }

    @Override
    public JeuPopularites jeuPopularites() {
        LocalDate demain = horloge.aujourdhui().plusDays(1);
        return new JeuPopularites(new LocataireId(jeu.locataire), new SiteId(jeu.site),
                new PopularitesMenu.RepasAEstimer(new RepasDuCycle(1, new TypeRepasId(diner)), demain,
                        Set.of(new TypePlatId(jeu.casserole), new TypePlatId(jeu.dessert))),
                new PopularitesMenu.RepasAEstimer(new RepasDuCycle(2, new TypeRepasId(UUID.randomUUID())), demain,
                        Set.of(new TypePlatId(jeu.casserole))));
    }
}
