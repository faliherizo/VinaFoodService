package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.Contrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.LignePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ParametresTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ErreurLigne;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.NumeroContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PeriodeContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SourcePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Tolerance;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Listes de prix, contrats et paramètres d'essai (valeurs fictives). */
public final class TarificationFabrique {

    public static final Acteur AUTEUR = new Acteur("auteur-essai");
    public static final Instant INSTANT = Instant.parse("2026-12-01T14:00:00Z");
    public static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 1);
    public static final String PRIX_INVALIDE = "tarification.ligne.prix-invalide";

    private TarificationFabrique() {
    }

    public static LocataireId locataire() {
        return new LocataireId(UUID.randomUUID());
    }

    public static FournisseurId fournisseur() {
        return new FournisseurId(UUID.randomUUID());
    }

    public static SiteId site() {
        return new SiteId(UUID.randomUUID());
    }

    public static Montant montant(String valeur) {
        return new Montant(new BigDecimal(valeur));
    }

    /** Article actif d'un fournisseur, d'identifiants neufs, sous ce code produit. */
    public static ArticleRetenu article(String codeProduit) {
        return new ArticleRetenu(new ArticleId(UUID.randomUUID()), new DenreeId(UUID.randomUUID()), codeProduit, "Poitrine de poulet",
                "Caisse de 4 × 4,5 kg");
    }

    /** En-tête d'une liste chargée depuis un fichier par l'auteur d'essai, en vigueur aujourd'hui. */
    public static ListePrix.Entete entete(LocataireId locataire) {
        return new ListePrix.Entete(new ListePrixId(UUID.randomUUID()), locataire,
                new ListePrix.Provenance(fournisseur(), AUJOURDHUI, SourcePrix.FICHIER), new ListePrix.Chargement(AUTEUR, INSTANT));
    }

    /** Ligne reconnue sans prix antérieur : appliquée. */
    public static LignePrix appliquee(int numero, String code, String prix) {
        return LignePrix.controlee(numero, new LignePrix.Saisie(code, prix), new LignePrix.Controle(article(code), montant(prix),
                Optional.empty(), Optional.empty()), SeuilVariation.PAR_DEFAUT);
    }

    /** Ligne reconnue dont le prix passe de 10 à 12,73 (+27,3 %) : en quarantaine au seuil par défaut. */
    public static LignePrix enQuarantaine(int numero, String code) {
        return LignePrix.controlee(numero, new LignePrix.Saisie(code, "12,73"), new LignePrix.Controle(article(code),
                montant("12.73"), Optional.of(montant("10")), Optional.empty()), SeuilVariation.PAR_DEFAUT);
    }

    /** Ligne non reconnue : code inconnu et prix illisible ; une erreur porte sa colonne, l'autre la ligne entière. */
    public static LignePrix erronee(int numero) {
        return LignePrix.erronee(numero, new LignePrix.Saisie("INCONNU-" + numero, "abc"), List.of(
                new ErreurLigne(Optional.of("prix"), PRIX_INVALIDE), new ErreurLigne(Optional.empty(), "integration.ligne.colonnes")));
    }

    public static ListePrix liste(LocataireId locataire, LignePrix... lignes) {
        return ListePrix.charger(entete(locataire), List.of(lignes));
    }

    /** Numéro de contrat aléatoire : unique par construction, la suite PostgreSQL n'y bute pas. */
    public static String numeroUnique() {
        return "CA-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    public static Contrat.Entete enteteContrat(LocataireId locataire, String numero) {
        return new Contrat.Entete(new ContratId(UUID.randomUUID()), locataire, fournisseur(), new Contrat.Conditions(
                new NumeroContrat(numero), new PeriodeContrat(AUJOURDHUI, AUJOURDHUI.plusYears(1))));
    }

    /** Contrat neuf, à la version 0, desservant deux sites. */
    public static Contrat contrat(LocataireId locataire, String numero) {
        return Contrat.creer(enteteContrat(locataire, numero), Set.of(site(), site()), AUTEUR, INSTANT);
    }

    public static Contrat contrat(LocataireId locataire) {
        return contrat(locataire, numeroUnique());
    }

    public static Contrat.PrixConvenu prixConvenu(String code, String prix) {
        return new Contrat.PrixConvenu(article(code), montant(prix), new Tolerance(new BigDecimal("2.5")));
    }

    /** Paramètres enregistrés une première fois avec ce seuil (version 1). */
    public static ParametresTarification parametres(LocataireId locataire, int seuil) {
        return ParametresTarification.parDefaut(locataire).remplacer(new SeuilVariation(seuil), surVersion(0));
    }

    public static Modification surVersion(ListePrix liste) {
        return surVersion(liste.revision().version().numero());
    }

    public static Modification surVersion(Contrat contrat) {
        return surVersion(contrat.revision().version().numero());
    }

    public static Modification surVersion(ParametresTarification parametres) {
        return surVersion(parametres.revision().version().numero());
    }

    /** Modification de l'auteur d'essai, une minute après l'instant d'essai, préparée sur cette version. */
    public static Modification surVersion(long version) {
        return new Modification(new VersionAgregat(version), AUTEUR, INSTANT.plusSeconds(60));
    }
}
