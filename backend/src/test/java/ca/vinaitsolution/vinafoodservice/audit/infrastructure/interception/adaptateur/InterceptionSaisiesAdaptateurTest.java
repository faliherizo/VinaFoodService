package ca.vinaitsolution.vinafoodservice.audit.infrastructure.interception.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire.TracerSaisieGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresSaisies;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TraceSaisie;
import ca.vinaitsolution.vinafoodservice.audit.doublure.TracesSaisiesMemoire;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.SaisieTracee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.SortedMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Traçage d'une saisie opérationnelle (VF-31, EF-62, ADR 0156) : après l'exécution réussie de la commande, une trace en ajout seul
 * porte la nature, l'objet fait des chemins désignés, le site, le jour, la valeur, le contenu sans texte libre, l'auteur et l'instant ;
 * une commande en échec ne laisse aucune trace.
 */
class InterceptionSaisiesAdaptateurTest {

    private static final Instant LE = Instant.parse("2026-12-05T15:00:00Z");
    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final UUID CAMP = UUID.randomUUID();

    private final TracesSaisiesMemoire journal = new TracesSaisiesMemoire();
    private final InterceptionSaisiesAdaptateur aspect = aspect();

    /** Commande saisie : tenant, saisie, auteur facultatif, motif libre. */
    record Commande(LocataireId locataire, Saisie saisie, Acteur auteur, String motif) {
    }

    /** Saisie : site, jour, repas, nombre — en texte pour éprouver les valeurs mal formées. */
    record Saisie(String siteId, String jour, String repas, String nombre) {
    }

    @SaisieTracee(nature = "prevision.presence-reelle", objet = {"saisie.siteId", "saisie.jour", "saisie.repas"}, site = "saisie.siteId",
            jour = "saisie.jour", valeur = "saisie.nombre")
    void complete() {
        // Méthode porteuse de l'annotation éprouvée.
    }

    @SaisieTracee(nature = "inventaire.compte", objet = {"saisie.repas", "absent"})
    void sansSite() {
        // Méthode porteuse de l'annotation éprouvée.
    }

    private InterceptionSaisiesAdaptateur aspect() {
        TransactionTemplate immediate = new TransactionTemplate() {
            @Override
            public <T> T execute(TransactionCallback<T> action) {
                return action.doInTransaction(null);
            }
        };
        StaticListableBeanFactory fabrique = new StaticListableBeanFactory();
        fabrique.addBean("tracer", new TracerSaisieGestionnaire(journal));
        return new InterceptionSaisiesAdaptateur(immediate, fabrique.getBeanProvider(TracerSaisieGestionnaire.class),
                () -> new Acteur("session"), new InterceptionSaisiesAdaptateur.Outils(JsonMapper.builder().build(), UUID::randomUUID,
                new HorlogeReglable(LE)));
    }

    private static SaisieTracee annotation(String methode) throws NoSuchMethodException {
        return InterceptionSaisiesAdaptateurTest.class.getDeclaredMethod(methode).getAnnotation(SaisieTracee.class);
    }

    private static ProceedingJoinPoint point(Object commande, Optional<RuntimeException> echec) {
        return (ProceedingJoinPoint) Proxy.newProxyInstance(ProceedingJoinPoint.class.getClassLoader(),
                new Class<?>[] {ProceedingJoinPoint.class}, (proxy, methode, arguments) -> {
                    if (methode.getName().equals("getArgs")) {
                        return new Object[] {commande};
                    }
                    if (echec.isPresent()) {
                        throw echec.get();
                    }
                    return "fait";
                });
    }

    private List<TraceSaisie> traces() {
        return journal.lister(LOCATAIRE, new CriteresSaisies(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty()), new Pagination(1, 10)).elements();
    }

    @Test
    void doitTracerLaSaisieReussieSansSonTexteLibre() throws Exception {
        // Arrange
        Commande commande = new Commande(LOCATAIRE, new Saisie(CAMP.toString(), "2026-12-03", "diner", "152.5"), new Acteur("chef"),
                "Équipe de forage arrivée");

        // Act
        Object resultat = aspect.tracer(point(commande, Optional.empty()), annotation("complete"));

        // Assert
        assertThat(resultat).isEqualTo("fait");
        assertThat(traces()).singleElement().satisfies(trace -> {
            assertThat(trace.nature()).isEqualTo("prevision.presence-reelle");
            assertThat(trace.repere()).isEqualTo(new TraceSaisie.Repere(CAMP + "|2026-12-03|diner", Optional.of(CAMP),
                    Optional.of(LocalDate.of(2026, 12, 3))));
            assertThat(trace.valeur()).contains(new BigDecimal("152.5"));
            assertThat(trace.contenu()).containsEntry("saisie.nombre", "152.5").doesNotContainKey("motif");
            assertThat(trace.signature()).isEqualTo(new TraceSaisie.Signature(new Acteur("chef"), LE));
        });
    }

    @Test
    void doitLaisserVidesLesChampsMalFormesEtPrendreLAuteurDeLaSession() throws Exception {
        // Arrange
        Commande commande = new Commande(LOCATAIRE, new Saisie("camp", "hier", "diner", "beaucoup"), null, null);

        // Act
        aspect.tracer(point(commande, Optional.empty()), annotation("complete"));

        // Assert
        assertThat(traces()).singleElement().satisfies(trace -> {
            assertThat(trace.repere().site()).isEmpty();
            assertThat(trace.repere().jour()).isEmpty();
            assertThat(trace.valeur()).isEmpty();
            assertThat(trace.signature().auteur()).isEqualTo(new Acteur("session"));
        });
    }

    @Test
    void doitMarquerLesCheminsAbsentsDeLObjetSansSiteNiJour() throws Exception {
        // Arrange
        Commande commande = new Commande(LOCATAIRE, new Saisie(null, null, "farine", null), new Acteur("chef"), null);

        // Act
        aspect.tracer(point(commande, Optional.empty()), annotation("sansSite"));

        // Assert
        assertThat(traces()).singleElement().satisfies(trace -> {
            assertThat(trace.repere().objet()).isEqualTo("farine|-");
            assertThat(trace.repere().site()).isEmpty();
            assertThat(trace.valeur()).isEmpty();
        });
    }

    @Test
    void doitNeRienTracerDUneSaisieEnEchec() throws Exception {
        // Arrange
        SaisieTracee tracee = annotation("complete");
        Commande commande = new Commande(LOCATAIRE, new Saisie(CAMP.toString(), "2026-12-03", "diner", "1"), new Acteur("chef"), null);

        // Act
        Throwable refus = catchThrowable(() -> aspect.tracer(point(commande, Optional.of(new IllegalStateException("refus"))), tracee));

        // Assert
        assertThat(refus).isInstanceOf(IllegalStateException.class);
        assertThat(traces()).isEmpty();
    }

    @Test
    void doitRetirerDuContenuLesMotifsEtLesCommentaires() {
        // Arrange
        JsonNode commande = JsonMapper.builder().build().readTree("{\"nombre\": 3, \"motif\": \"m\", \"commentaire\": \"c\"}");

        // Act
        SortedMap<String, String> contenu = InterceptionSaisiesAdaptateur.contenu(commande);

        // Assert
        assertThat(contenu).containsOnlyKeys("nombre");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"saisie\": {\"siteId\": null}}", "{\"saisie\": {\"siteId\": {\"autre\": 1}}}", "{\"saisie\": {}}"})
    void doitTenirPourVideUnChampNulUnObjetSansValeurOuUnCheminAbsent(String json) {
        // Arrange
        JsonNode commande = JsonMapper.builder().build().readTree(json);

        // Act
        Optional<String> texte = InterceptionSaisiesAdaptateur.texte(commande, "saisie.siteId");

        // Assert
        assertThat(texte).isEmpty();
    }

    @Test
    void doitLireLeChampValeurDUnObjetValeur() {
        // Arrange
        JsonNode commande = JsonMapper.builder().build().readTree("{\"saisie\": {\"siteId\": {\"valeur\": \"s\"}}}");

        // Act
        Optional<String> texte = InterceptionSaisiesAdaptateur.texte(commande, "saisie.siteId");

        // Assert
        assertThat(texte).contains("s");
    }
}
