package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.DonneesExclues;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.DonneeExclueVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.doublure.DonneesExcluesContrat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.TraitementsAnomaliesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TraitementAnomalie;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Données exclues publiées par le pilotage (VF-39), lues du dernier traitement de chaque anomalie sur PostgreSQL réel. */
class DonneesExcluesAdaptateurTest extends IntegrationPostgres implements DonneesExcluesContrat {

    private static final Instant LE = Instant.parse("2026-12-05T15:00:00Z");

    @Autowired
    private DonneesExclues exclusions;
    @Autowired
    private TraitementsAnomaliesRepository traitements;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId autre = new LocataireId(UUID.randomUUID());

    @Override
    public DonneesExclues exclusions() {
        return exclusions;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }

    @Override
    public LocataireId autreLocataire() {
        return autre;
    }

    @Override
    public void exclure(LocataireId tenant, DonneeExclueVue donnee) {
        traiter(tenant, new TraitementAnomalie.Cible(cle(donnee.nature().name(), donnee), donnee.site()), EtatAnomalie.EXCLUE, LE);
    }

    private static String cle(String nature, DonneeExclueVue donnee) {
        return "SAISIE_INCOHERENTE:" + nature + ":" + donnee.site() + "|" + donnee.jour() + "|" + donnee.typeRepas() + ":2026-12-05T15:00:00Z";
    }

    private void traiter(LocataireId tenant, TraitementAnomalie.Cible cible, EtatAnomalie decision, Instant le) {
        traitements.ajouter(tenant, new TraitementAnomalie(UUID.randomUUID(), cible, decision,
                decision.exigeMotif() ? Optional.of("Saisie erronée") : Optional.empty(), new Acteur("conseillere"), le));
    }

    @Test
    void doitRetenirLaDerniereDecisionEtIgnorerLesAutresNatures() {
        // Arrange
        UUID site = UUID.randomUUID();
        DonneeExclueVue reintegree = new DonneeExclueVue(DonneeExclueVue.Nature.PRESENCE, site, JOUR, UUID.randomUUID());
        DonneeExclueVue exclue = new DonneeExclueVue(DonneeExclueVue.Nature.PRODUCTION, site, JOUR, UUID.randomUUID());
        traiter(locataire, new TraitementAnomalie.Cible(cle("PRESENCE", reintegree), site), EtatAnomalie.EXCLUE, LE);
        traiter(locataire, new TraitementAnomalie.Cible(cle("PRESENCE", reintegree), site), EtatAnomalie.JUSTIFIEE, LE.plusSeconds(60));
        traiter(locataire, new TraitementAnomalie.Cible(cle("PRODUCTION", exclue), site), EtatAnomalie.PRISE_EN_CHARGE, LE);
        traiter(locataire, new TraitementAnomalie.Cible(cle("PRODUCTION", exclue), site), EtatAnomalie.EXCLUE, LE.plusSeconds(60));
        traiter(locataire, new TraitementAnomalie.Cible(cle("COMPTE", exclue), site), EtatAnomalie.EXCLUE, LE);

        // Act
        List<DonneeExclueVue> lues = exclusions.exclues(locataire, new DonneesExclues.Demande(Set.of(site), JOUR, JOUR));

        // Assert
        assertThat(lues).containsExactly(exclue);
    }

    @Test
    void doitRefuserUneLectureTropVaste() {
        // Arrange
        UUID site = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO pilotage.traitement_anomalie (locataire_id, id, cle, site_id, decision, motif, traite_par, traite_le)
                SELECT :t, gen_random_uuid(), 'ECART_HORS_NORME:PRESENCE:' || :site || '|2026-12-03|' || gen_random_uuid() || ':' || n,
                       :site, 'EXCLUE', 'Saisie erronée', 'essai', now()
                FROM generate_series(0, :max) AS n
                """).param("t", locataire.valeur()).param("site", site).param("max", DonneesExclues.EXCLUSIONS_MAX).update();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> exclusions.exclues(locataire, new DonneesExclues.Demande(Set.of(site), JOUR,
                JOUR)));
    }
}
