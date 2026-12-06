package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.doublure.ReferencesMenuContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Référentiels vus du menu sur PostgreSQL réel (désignations et catalogues du module referentiel), même contrat que la doublure :
 * un tenant fictif désigne un catalogue de types de repas (une valeur en vigueur, une retirée) et aucun catalogue des familles.
 */
class ReferencesMenuAdaptateurTest extends IntegrationPostgres implements ReferencesMenuContrat {

    @Autowired
    private ReferencesMenu references;

    private JeuReferences jeu;

    @BeforeEach
    void designerLesTypesDeRepas() {
        UUID locataire = UUID.randomUUID();
        UUID catalogue = UUID.randomUUID();
        proprietaire().sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (:t, :c, 'TYPES_REPAS', "
                + "CAST('{\"fr-CA\": \"Types de repas\"}' AS jsonb))").param("t", locataire).param("c", catalogue).update();
        UUID enVigueur = valeur(locataire, catalogue, "DINER", null);
        UUID retiree = valeur(locataire, catalogue, "COLLATION", LocalDate.of(2001, 1, 1));
        proprietaire().sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) VALUES (:t, :r, :c)")
                .param("t", locataire).param("r", ReferencesMenu.ROLE_TYPES_REPAS).param("c", catalogue).update();
        jeu = new JeuReferences(new LocataireId(locataire), enVigueur, retiree);
    }

    private UUID valeur(UUID locataire, UUID catalogue, String code, LocalDate effetAu) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du, "
                + "effet_au) VALUES (:t, :id, :c, :code, CAST('{\"fr-CA\": \"Valeur\"}' AS jsonb), 1, DATE '2000-01-01', CAST(:au AS date))")
                .param("t", locataire).param("id", id).param("c", catalogue).param("code", code).param("au", effetAu).update();
        return id;
    }

    @Override
    public ReferencesMenu references() {
        return references;
    }

    @Override
    public JeuReferences jeuReferences() {
        return jeu;
    }
}
