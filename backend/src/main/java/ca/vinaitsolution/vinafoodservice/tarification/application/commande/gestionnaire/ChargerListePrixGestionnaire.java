package ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.ChargerListePrixCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ArticlesTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.FichiersListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixEnVigueur;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ReferencesTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.SerialisationChargements;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixChargeeVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferenceVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.LignePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ParametresTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ListePrixRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ParametresTarificationRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.service.ControleListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.LigneSaisie;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PerimetreTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SourcePrix;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Charge la liste de prix d'un fournisseur depuis un fichier (VF-03, CA-1 à CA-6) : fournisseur du tenant, date à au plus
 * {@value #ECART_MAXIMAL_JOURS} jours, fichier contrôlé aux frontières ; toutes les erreurs ensemble. Chaque ligne est ensuite
 * contrôlée contre les articles du fournisseur et le prix en vigueur ; la liste, ses lignes et ses prix appliqués s'enregistrent
 * ensemble. Le contrôle et l'ajout se font sous le verrou du couple (tenant, fournisseur) (VF-03c) : un second chargement simultané
 * du même fournisseur se compare aux prix que le premier vient d'appliquer. Le fichier est lu et validé avant le verrou.
 */
public class ChargerListePrixGestionnaire {

    static final long ECART_MAXIMAL_JOURS = 366;
    static final String FOURNISSEUR_INCONNU = "tarification.liste.fournisseur-inconnu";
    static final String DATE_HORS_BORNES = "tarification.liste.date-hors-bornes";

    private final PorteeTarification portee;
    private final Sources sources;
    private final Ecriture ecriture;
    private final SerialisationChargements serialisation;

    /** Fichier, références, articles du catalogue et prix en vigueur. */
    public record Sources(FichiersListePrix fichiers, ReferencesTarification references, ArticlesTarification articles,
                          PrixEnVigueur prix) {
    }

    /** Listes, paramètres du tenant, identifiants et horloge. */
    public record Ecriture(ListePrixRepository listes, ParametresTarificationRepository parametres, GenerateurIdentifiant generateur,
                           Horloge horloge) {
    }

    public ChargerListePrixGestionnaire(PorteeTarification portee, Sources sources, Ecriture ecriture,
                                        SerialisationChargements serialisation) {
        this.portee = portee;
        this.sources = sources;
        this.ecriture = ecriture;
        this.serialisation = serialisation;
    }

    public ListePrixChargeeVue traiter(ChargerListePrixCommande commande) {
        exigerLeFournisseurDuPerimetre(commande);
        Chargement chargement = valider(commande);
        return serialisation.sousVerrou(commande.locataire(), chargement.fournisseur(), () -> ajouter(commande, chargement));
    }

    /** Contrôle des lignes contre les prix en vigueur et ajout de la liste, sous le verrou du fournisseur. */
    private ListePrixChargeeVue ajouter(ChargerListePrixCommande commande, Chargement chargement) {
        ListePrix liste = ListePrix.charger(new ListePrix.Entete(new ListePrixId(ecriture.generateur().nouveau()), commande.locataire(),
                new ListePrix.Provenance(chargement.fournisseur(), chargement.date(), SourcePrix.FICHIER),
                new ListePrix.Chargement(commande.auteur(), ecriture.horloge().maintenant())), controler(commande.locataire(), chargement));
        ecriture.listes().ajouter(liste);
        return new ListePrixChargeeVue(liste.entete().id().valeur(), liste.etat().name(), liste.nombreLignes(), liste.enQuarantaine(),
                liste.enErreur());
    }

    /**
     * Tout le tenant charge pour tout fournisseur ; un fournisseur, pour lui seul (ADR 0139) ; un chef de site, jamais. Le refus précède
     * toute lecture du fichier.
     *
     * @throws TarificationHorsPortee sinon
     */
    private void exigerLeFournisseurDuPerimetre(ChargerListePrixCommande commande) {
        PerimetreTarification perimetre = portee.perimetre(PermissionTarification.CHARGER);
        boolean autorise = switch (perimetre) {
            case PerimetreTarification.ToutLeTenant tout -> true;
            case PerimetreTarification.DuFournisseur rattache ->
                    commande.saisie().fournisseurId().filter(rattache.fournisseur().valeur()::equals).isPresent();
            case PerimetreTarification.DesSites sites -> false;
        };
        if (!autorise) {
            throw new TarificationHorsPortee();
        }
    }

    /** Fournisseur, date et lignes du fichier ; toutes les erreurs sont rendues ensemble, par champ. */
    private Chargement valider(ChargerListePrixCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<UUID> fournisseur = commande.saisie().fournisseurId().filter(id -> estFournisseur(commande.locataire(), id));
        if (fournisseur.isEmpty()) {
            erreurs.ajouter("fournisseurId", FOURNISSEUR_INCONNU);
        }
        Optional<LocalDate> date = commande.saisie().enVigueurLe().filter(this::estDansLesBornes);
        if (date.isEmpty()) {
            erreurs.ajouter("enVigueurLe", DATE_HORS_BORNES);
        }
        Optional<List<LigneSaisie>> lignes = erreurs.champ(() -> sources.fichiers().lire(commande.saisie().contenu()));
        erreurs.verifier();
        return new Chargement(new FournisseurId(fournisseur.orElseThrow()), date.orElseThrow(), lignes.orElseThrow());
    }

    /** Lignes contrôlées contre les articles actifs du fournisseur, le prix en vigueur à la date et le seuil du tenant. */
    private List<LignePrix> controler(LocataireId locataire, Chargement chargement) {
        Map<String, ArticleRetenu> articles = sources.articles().actifsParCode(locataire, chargement.fournisseur(),
                chargement.lignes().stream().filter(ligne -> ligne.erreurLecture().isEmpty()).map(LigneSaisie::codeProduit)
                        .collect(Collectors.toSet()));
        Map<ArticleId, Montant> enVigueur = sources.prix().prix(locataire, articles.values().stream().map(ArticleRetenu::article)
                .collect(Collectors.toSet()), chargement.date());
        SeuilVariation seuil = ecriture.parametres().charger(locataire).orElseGet(() -> ParametresTarification.parDefaut(locataire))
                .seuil();
        return new ControleListePrix(articles, enVigueur, seuil).controler(chargement.lignes());
    }

    private boolean estFournisseur(LocataireId locataire, UUID id) {
        return sources.references().fournisseurs(locataire).stream().map(ReferenceVue::id).anyMatch(id::equals);
    }

    private boolean estDansLesBornes(LocalDate date) {
        return Math.abs(ChronoUnit.DAYS.between(ecriture.horloge().aujourdhui(), date)) <= ECART_MAXIMAL_JOURS;
    }

    private record Chargement(FournisseurId fournisseur, LocalDate date, List<LigneSaisie> lignes) {
    }
}
