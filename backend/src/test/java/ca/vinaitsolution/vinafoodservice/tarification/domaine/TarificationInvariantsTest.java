package ca.vinaitsolution.vinafoodservice.tarification.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.Contrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.LignePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ParametresTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ContratIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.LigneNonEnQuarantaine;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.LignePrixIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ListePrixIntrouvable;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.NumeroContratDejaUtilise;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.PlafondPrixConvenusAtteint;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.PrixDejaConvenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ErreurLigne;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Examen;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.LigneSaisie;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PeriodeContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SourcePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.StatutLigne;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Invariants de structure de la tarification : aucune valeur requise n'est nulle ; chaque refus porte son code stable et son statut. */
class TarificationInvariantsTest {

    private static final UUID ID = UUID.randomUUID();
    private static final LocataireId LOCATAIRE = new LocataireId(ID);
    private static final ArticleRetenu ARTICLE = TarificationFabrique.article("DN-1");
    private static final Revision REVISION = Revision.initiale(TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT);
    private static final LignePrix.Saisie SAISIE = new LignePrix.Saisie("DN-1", "1");

    @ParameterizedTest(name = "{0}")
    @MethodSource("valeursNulles")
    void doitRefuserUneValeurRequiseNulle(String champ, ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction).withMessage(champ);
    }

    static Stream<Arguments> valeursNulles() {
        return Stream.of(valeursNullesDesReferences(), valeursNullesDesLignes(), valeursNullesDesListes(), valeursNullesDesContrats())
                .flatMap(arguments -> arguments);
    }

    private static Stream<Arguments> valeursNullesDesReferences() {
        return Stream.of(cas("valeur", () -> new ArticleId(null)), cas("valeur", () -> new ContratId(null)),
                cas("valeur", () -> new DenreeId(null)), cas("valeur", () -> new FournisseurId(null)),
                cas("valeur", () -> new ListePrixId(null)), cas("valeur", () -> new SiteId(null)),
                cas("article", () -> new ArticleRetenu(null, ARTICLE.denree(), "c", "d", "f")),
                cas("denree", () -> new ArticleRetenu(ARTICLE.article(), null, "c", "d", "f")),
                cas("codeProduit", () -> new ArticleRetenu(ARTICLE.article(), ARTICLE.denree(), null, "d", "f")),
                cas("designation", () -> new ArticleRetenu(ARTICLE.article(), ARTICLE.denree(), "c", null, "f")),
                cas("format", () -> new ArticleRetenu(ARTICLE.article(), ARTICLE.denree(), "c", "d", null)),
                cas("debut", () -> new PeriodeContrat(null, LocalDate.EPOCH)),
                cas("fin", () -> new PeriodeContrat(LocalDate.EPOCH, null)));
    }

    private static Stream<Arguments> valeursNullesDesLignes() {
        return Stream.of(cas("colonne", () -> new ErreurLigne(null, "c")), cas("code", () -> new ErreurLigne(Optional.empty(), null)),
                cas("auteur", () -> new Examen(null, Instant.EPOCH, Optional.empty())),
                cas("le", () -> new Examen(TarificationFabrique.AUTEUR, null, Optional.empty())),
                cas("motif", () -> new Examen(TarificationFabrique.AUTEUR, Instant.EPOCH, null)),
                cas("codeProduit", () -> new LigneSaisie(1, null, "1", Optional.empty())),
                cas("prix", () -> new LigneSaisie(1, "c", null, Optional.empty())),
                cas("erreurLecture", () -> new LigneSaisie(1, "c", "1", null)),
                cas("article", () -> new LignePrix.Controle(null, TarificationFabrique.montant("1"), Optional.empty(), Optional.empty())),
                cas("prix", () -> new LignePrix.Controle(ARTICLE, null, Optional.empty(), Optional.empty())),
                cas("ancien", () -> new LignePrix.Controle(ARTICLE, TarificationFabrique.montant("1"), null, Optional.empty())),
                cas("variation", () -> new LignePrix.Controle(ARTICLE, TarificationFabrique.montant("1"), Optional.empty(), null)),
                cas("saisie", () -> new LignePrix(1, null, Optional.empty(), StatutLigne.EN_ERREUR, List.of(), Optional.empty())),
                cas("controle", () -> new LignePrix(1, SAISIE, null, StatutLigne.EN_ERREUR, List.of(), Optional.empty())),
                cas("statut", () -> new LignePrix(1, SAISIE, Optional.empty(), null, List.of(), Optional.empty())),
                cas("examen", () -> new LignePrix(1, SAISIE, Optional.empty(), StatutLigne.EN_ERREUR, List.of(), null)));
    }

    private static Stream<Arguments> valeursNullesDesListes() {
        ListePrix.Entete entete = TarificationFabrique.entete(LOCATAIRE);
        return Stream.of(cas("id", () -> new ListePrix.Entete(null, LOCATAIRE, entete.provenance(), entete.chargement())),
                cas("locataire", () -> new ListePrix.Entete(entete.id(), null, entete.provenance(), entete.chargement())),
                cas("provenance", () -> new ListePrix.Entete(entete.id(), LOCATAIRE, null, entete.chargement())),
                cas("chargement", () -> new ListePrix.Entete(entete.id(), LOCATAIRE, entete.provenance(), null)),
                cas("fournisseur", () -> new ListePrix.Provenance(null, LocalDate.EPOCH, SourcePrix.API)),
                cas("enVigueurLe", () -> new ListePrix.Provenance(new FournisseurId(ID), null, SourcePrix.API)),
                cas("source", () -> new ListePrix.Provenance(new FournisseurId(ID), LocalDate.EPOCH, null)),
                cas("auteur", () -> new ListePrix.Chargement(null, Instant.EPOCH)),
                cas("le", () -> new ListePrix.Chargement(TarificationFabrique.AUTEUR, null)),
                cas("entete", () -> new ListePrix(null, 0, List.of(), REVISION)),
                cas("revision", () -> new ListePrix(entete, 0, List.of(), null)),
                cas("locataire", () -> new ParametresTarification(null, SeuilVariation.PAR_DEFAUT, REVISION)),
                cas("seuil", () -> new ParametresTarification(LOCATAIRE, null, REVISION)),
                cas("revision", () -> new ParametresTarification(LOCATAIRE, SeuilVariation.PAR_DEFAUT, null)));
    }

    private static Stream<Arguments> valeursNullesDesContrats() {
        Contrat.Entete entete = TarificationFabrique.enteteContrat(LOCATAIRE, "CA-1");
        Contrat.Conditions conditions = entete.conditions();
        Contrat.PrixConvenu prix = TarificationFabrique.prixConvenu("DN-1", "1");
        return Stream.of(cas("id", () -> new Contrat.Entete(null, LOCATAIRE, entete.fournisseur(), conditions)),
                cas("locataire", () -> new Contrat.Entete(entete.id(), null, entete.fournisseur(), conditions)),
                cas("fournisseur", () -> new Contrat.Entete(entete.id(), LOCATAIRE, null, conditions)),
                cas("conditions", () -> new Contrat.Entete(entete.id(), LOCATAIRE, entete.fournisseur(), null)),
                cas("numero", () -> new Contrat.Conditions(null, conditions.periode())),
                cas("periode", () -> new Contrat.Conditions(conditions.numero(), null)),
                cas("article", () -> new Contrat.PrixConvenu(null, prix.prix(), prix.tolerance())),
                cas("prix", () -> new Contrat.PrixConvenu(ARTICLE, null, prix.tolerance())),
                cas("tolerance", () -> new Contrat.PrixConvenu(ARTICLE, prix.prix(), null)),
                cas("entete", () -> new Contrat(null, Set.of(), List.of(), REVISION)),
                cas("revision", () -> new Contrat(entete, Set.of(), List.of(), null)));
    }

    private static Arguments cas(String champ, ThrowingCallable construction) {
        return Arguments.of(champ, construction);
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("refus")
    void doitPorterLeCodeEtLeStatutDuRefus(Supplier<ExceptionMetier> refus, String code, Class<?> statut) {
        // Act
        ExceptionMetier exception = refus.get();

        // Assert
        assertThat(exception).isInstanceOf(statut).extracting(ExceptionMetier::code, Throwable::getMessage).containsExactly(code, code);
    }

    static Stream<Arguments> refus() {
        return Stream.of(refus(ContratIntrouvable::new, "tarification.contrat.introuvable", RessourceIntrouvable.class),
                refus(ListePrixIntrouvable::new, "tarification.liste.introuvable", RessourceIntrouvable.class),
                refus(LignePrixIntrouvable::new, "tarification.ligne.introuvable", RessourceIntrouvable.class),
                refus(LigneNonEnQuarantaine::new, "tarification.ligne.non-en-quarantaine", ConflitMetier.class),
                refus(NumeroContratDejaUtilise::new, "tarification.contrat.numero-deja-utilise", ConflitMetier.class),
                refus(PlafondPrixConvenusAtteint::new, "tarification.contrat.plafond-atteint", ConflitMetier.class),
                refus(PrixDejaConvenu::new, "tarification.prix-convenu.deja-convenu", ConflitMetier.class),
                refus(TarificationHorsPortee::new, "tarification.portee.refusee", AccesInterdit.class));
    }

    private static Arguments refus(Supplier<ExceptionMetier> refus, String code, Class<?> statut) {
        return Arguments.of(refus, code, statut);
    }
}
