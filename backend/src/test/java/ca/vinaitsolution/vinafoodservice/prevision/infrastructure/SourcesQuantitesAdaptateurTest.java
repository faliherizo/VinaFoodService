package ca.vinaitsolution.vinafoodservice.prevision.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ApprovisionnementJeuEssai;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsConnus;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsOfferts;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SurplusUtilisables;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresQuantitesRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.SourcesQuantitesContrat;
import ca.vinaitsolution.vinafoodservice.production.application.port.SurplusParMetsPublies;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Sources des quantités recommandées sur PostgreSQL réel (VF-18) : le menu approuvé lu par le port publié du menu (adaptateur du
 * module menu), les mets actifs du bottin (jeu d'essai du coût de revient), les surplus du registre de la production (RLS forcée),
 * les paramètres versionnés.
 */
class SourcesQuantitesAdaptateurTest extends IntegrationPostgres implements SourcesQuantitesContrat {

    @Autowired
    private ParametresQuantitesRepository parametres;

    @Autowired
    private MetsOfferts menus;

    @Autowired
    private MetsConnus mets;

    @Autowired
    private SurplusUtilisables surplus;

    @Autowired
    private SurplusParMetsPublies surplusPublies;

    private JeuQuantites jeu;

    @BeforeEach
    void preparerLeJeu() {
        ApprovisionnementJeuEssai appro = new ApprovisionnementJeuEssai(proprietaire()).preparer();
        jeu = new JeuQuantites(new LocataireId(appro.locataire()), new SiteId(appro.cout.site), appro.debut,
                new TypeRepasId(appro.diner), new MetsJeu(new RecetteId(appro.cout.saute), new RecetteId(appro.cout.pouletCreme),
                new TypePlatId(appro.cout.casserole), new RecetteId(appro.cout.pouding), new TypePlatId(appro.cout.dessert),
                new RecetteId(appro.cout.crepes)));
        UUID souper = UUID.randomUUID();
        LocalDate jour = jeu.jour();
        inscrire(new Surplus(jeu.site().valeur(), jour.minusDays(1), jeu.diner().valeur(), appro.cout.saute), 4, jour.plusDays(2));
        inscrire(new Surplus(jeu.site().valeur(), jour.minusDays(2), souper, appro.cout.saute), 3, jour);
        inscrire(new Surplus(jeu.site().valeur(), jour, jeu.diner().valeur(), appro.cout.pouding), 5, jour.plusDays(1));
        inscrire(new Surplus(jeu.site().valeur(), jour.minusDays(3), jeu.diner().valeur(), appro.cout.pouding), 2, jour.minusDays(1));
        inscrire(new Surplus(jeu.site().valeur(), jour.plusDays(1), jeu.diner().valeur(), appro.cout.saute), 9, jour.plusDays(2));
        inscrire(new Surplus(appro.cout.autreSite, jour.minusDays(1), jeu.diner().valeur(), appro.cout.saute), 7, jour.plusDays(1));
    }

    /** Surplus laissé par un repas d'un site. */
    private record Surplus(UUID site, LocalDate jour, UUID repas, UUID recette) {
    }

    private void inscrire(Surplus laisse, int portions, LocalDate limite) {
        proprietaire().sql("""
                INSERT INTO production.surplus (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, portions,
                                                utiliser_au_plus_tard, lieu_id, nom_lieu, saisie_par, saisie_le)
                VALUES (:t, gen_random_uuid(), :s, :jour, :repas, :r, 'Mets', :portions, :limite, gen_random_uuid(), 'Chambre froide',
                        'essai', now())
                """).param("t", jeu.locataire().valeur()).param("s", laisse.site()).param("jour", laisse.jour())
                .param("repas", laisse.repas()).param("r", laisse.recette()).param("portions", portions).param("limite", limite)
                .update();
    }

    @Override
    public ParametresQuantitesRepository parametres() {
        return parametres;
    }

    @Override
    public MetsOfferts menus() {
        return menus;
    }

    @Override
    public MetsConnus mets() {
        return mets;
    }

    @Override
    public SurplusUtilisables surplus() {
        return surplus;
    }

    @Override
    public JeuQuantites jeu() {
        return jeu;
    }

    @Test
    void doitNeRienLireSansMetsDemande() {
        // Arrange
        SurplusUtilisables.Demande demande = new SurplusUtilisables.Demande(jeu.site(), jeu.jour(), jeu.diner(), Set.of());

        // Act
        Map<RecetteId, ?> portions = surplus.portions(jeu.locataire(), demande);

        // Assert
        assertThat(portions).isEmpty();
        assertThat(mets.mets(jeu.locataire(), Set.of())).isEmpty();
    }

    @Test
    void doitRefuserUneDemandeDeSurplusAuDelaDeLaBorne() {
        // Arrange
        Set<UUID> recettes = IntStream.rangeClosed(0, SurplusParMetsPublies.METS_MAX).mapToObj(rang -> UUID.randomUUID())
                .collect(Collectors.toSet());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new SurplusParMetsPublies.Demande(jeu.site().valeur(), jeu.jour(),
                jeu.diner().valeur(), recettes));
    }

    @Test
    void doitRefuserUneDemandeDeSurplusSansMets() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> surplusPublies.utilisables(jeu.locataire(),
                new SurplusParMetsPublies.Demande(jeu.site().valeur(), jeu.jour(), jeu.diner().valeur(), Set.of())));
    }
}
