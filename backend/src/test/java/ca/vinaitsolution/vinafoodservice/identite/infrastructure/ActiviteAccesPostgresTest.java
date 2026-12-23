package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ExportDonnees;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ActiviteAcces;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.ActiviteAccesConsignee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ActiviteAccesContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Source de la détection d'accès anormaux sur PostgreSQL réel (ADR 0196) : contrat de l'activité lue au journal des accès sous la
 * portée du tenant, publication des seules activités surveillées d'un sujet connu, routes d'export relevées par leur annotation.
 */
@RecordApplicationEvents
class ActiviteAccesPostgresTest extends IntegrationPostgres implements ActiviteAccesContrat {

    @Autowired
    private ActiviteAcces activite;

    @Autowired
    private JournalAcces journal;

    @Autowired
    private ApplicationEvents evenements;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping routes;

    @Override
    public ActiviteAcces activite() {
        return activite;
    }

    /** Posée par le propriétaire pour fixer l'horodatage : l'adaptateur du journal prend celui de l'horloge. */
    @Override
    public void consigner(LocataireId locataire, EvenementAcces.Nature nature, Optional<String> sujet, Instant horodatage) {
        proprietaire().sql("INSERT INTO identite.journal_acces (locataire_id, id, horodatage, nature, sujet) VALUES (:t, :id, :h, :n, :s)")
                .param("t", locataire.valeur()).param("id", UUID.randomUUID()).param("h", Timestamp.from(horodatage))
                .param("n", nature.name()).param("s", sujet.orElse(null)).update();
    }

    @Test
    void doitPublierLesSeulesActivitesSurveilleesDUnSujetConnu() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Optional<SujetUtilisateur> connu = Optional.of(new SujetUtilisateur("jtremblay"));
        List<EvenementAcces> entrees = List.of(
                new EvenementAcces(locataire, EvenementAcces.Nature.CONNEXION_REFUSEE, connu, Optional.empty(), Optional.empty(), "x"),
                new EvenementAcces(locataire, EvenementAcces.Nature.CONNEXION_REFUSEE, Optional.empty(), Optional.empty(), Optional.empty(),
                        "identifiant inconnu"),
                new EvenementAcces(locataire, EvenementAcces.Nature.CONNEXION_REUSSIE, connu, Optional.empty(), Optional.empty(), "x"),
                new EvenementAcces(locataire, EvenementAcces.Nature.EXPORT_DONNEES, connu, Optional.empty(), Optional.empty(), "x"));

        // Act
        entrees.forEach(journal::consigner);

        // Assert
        assertThat(evenements.stream(ActiviteAccesConsignee.class)).containsExactly(
                new ActiviteAccesConsignee(locataire, "jtremblay", ActiviteAccesConsignee.Genre.ECHEC_AUTHENTIFICATION),
                new ActiviteAccesConsignee(locataire, "jtremblay", ActiviteAccesConsignee.Genre.EXPORT));
    }

    @Test
    void doitAnnoterChaqueRouteDExportDeDonneesDuTenant() {
        // Act
        List<String> annotees = routes.getHandlerMethods().values().stream().map(HandlerMethod::getMethod)
                .filter(methode -> methode.isAnnotationPresent(ExportDonnees.class))
                .map(methode -> methode.getAnnotation(ExportDonnees.class).value()).toList();

        // Assert
        assertThat(annotees).containsExactlyInAnyOrder("audit.journal-configuration", "audit.dossier-preuves", "portabilite.export-complet",
                "finance.controle-prix-csv", "pilotage.rapport-couts-csv", "pilotage.rapport-couts-pdf");
    }
}
