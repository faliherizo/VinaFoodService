package ca.vinaitsolution.vinafoodservice.integration.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.port.PasserelleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetImporteVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureImporteeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementImporteVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ChargementComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ChargementComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.BilanChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChargementComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Declenchement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneRejetee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TableCorrespondances;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Chargement de données comptables (VF-27, EF-56 ; ADR 0161), hors transaction : les lignes modifiées depuis le dernier chargement
 * réussi sont lues par la stratégie du connecteur (disjoncteur et santé tenus), leurs codes traduits par les correspondances du tenant,
 * puis remises une à une à la finance par le port publié {@link CibleComptable}, chacune dans sa transaction. Une ligne au code inconnu
 * ou refusée par la finance est mise en quarantaine avec son motif, sans arrêter les suivantes ; une ligne déjà importée est comptée
 * sans être réécrite. Le chargement est consigné au journal, réussi ou échoué.
 */
public class ImportComptable {

    public static final String REFERENCE_REQUISE = "integration.comptable.reference-requise";

    private final Sources sources;
    private final CibleComptable cible;
    private final SuiviComptable suivi;
    private final Journal journal;

    /** Stratégies offertes et correspondances du tenant. */
    public record Sources(PasserellesComptables passerelles, CorrespondanceRepository correspondances) {
    }

    /** Journal des chargements, identifiants et horloge. */
    public record Journal(ChargementComptableRepository chargements, GenerateurIdentifiant identifiants, Horloge horloge) {
    }

    /** Importation d'une ligne, une fois les correspondances connues : vrai si importée, faux si déjà présente. */
    @FunctionalInterface
    private interface Importation {
        boolean importer(TableCorrespondances table);
    }

    /** Ligne lue : référence du document comptable et son importation. */
    private record LigneAImporter(String reference, Importation importation) {
    }

    public ImportComptable(Sources sources, CibleComptable cible, SuiviComptable suivi, Journal journal) {
        this.sources = sources;
        this.cible = cible;
        this.suivi = suivi;
        this.journal = journal;
    }

    /** Lignes relues : celles modifiées depuis le dernier chargement réussi, ou tout l'échange (reprise de la quarantaine, ADR 0169). */
    public enum Lecture { DEPUIS_DERNIER_SUCCES, COMPLETE }

    public ChargementComptable charger(ConnecteurComptable connecteur, TypeChargement type, Declenchement declenchement) {
        return charger(connecteur, type, declenchement, Lecture.DEPUIS_DERNIER_SUCCES);
    }

    public ChargementComptable charger(ConnecteurComptable connecteur, TypeChargement type, Declenchement declenchement, Lecture lecture) {
        LocataireId locataire = connecteur.locataire();
        Instant debut = journal.horloge().maintenant();
        ChargementComptableId id = new ChargementComptableId(journal.identifiants().nouveau());
        boolean complet = lecture == Lecture.COMPLETE;
        Optional<Instant> depuis = complet ? Optional.empty() : journal.chargements().dernierSucces(locataire, type);
        ChargementComptable chargement;
        try {
            List<LigneAImporter> lignes = suivi.executer(connecteur, () -> lire(connecteur, type, depuis));
            BilanChargement bilan = importer(lignes, sources.correspondances().table(locataire));
            chargement = ChargementComptable.reussi(id, locataire, deroulement(type, declenchement, debut, complet), bilan);
        } catch (EchangeEchoue echec) {
            chargement = ChargementComptable.echoue(id, locataire, deroulement(type, declenchement, debut, complet), echec.code());
        }
        journal.chargements().consigner(chargement);
        return chargement;
    }

    private ChargementComptable.Deroulement deroulement(TypeChargement type, Declenchement declenchement, Instant debut, boolean complet) {
        Instant fin = journal.horloge().maintenant();
        return new ChargementComptable.Deroulement(type, declenchement, debut, fin.isBefore(debut) ? debut : fin, complet);
    }

    private static BilanChargement importer(List<LigneAImporter> lignes, TableCorrespondances table) {
        BilanChargement bilan = BilanChargement.VIDE;
        for (int rang = 1; rang <= lignes.size(); rang++) {
            LigneAImporter ligne = lignes.get(rang - 1);
            try {
                bilan = ligne.importation().importer(table) ? bilan.importee() : bilan.dejaPresente();
            } catch (ExceptionMetier refus) {
                bilan = bilan.rejetee(new LigneRejetee(rang, Optional.ofNullable(ligne.reference()), motif(refus)));
            }
        }
        return bilan;
    }

    /** Motif d'un refus : le code de la première erreur d'une validation (il dit quel champ corriger), sinon celui du refus. */
    static String motif(ExceptionMetier refus) {
        if (refus instanceof ValidationEchouee validation) {
            return validation.erreurs().getFirst().code();
        }
        return refus.code();
    }

    private List<LigneAImporter> lire(ConnecteurComptable connecteur, TypeChargement type, Optional<Instant> depuis) {
        PasserelleComptable passerelle = sources.passerelles().exiger(connecteur.parametres().protocole());
        LocataireId locataire = connecteur.locataire();
        return switch (type) {
            case BUDGETS -> passerelle.budgets(connecteur, depuis).stream().map(budget -> new LigneAImporter(budget.reference(),
                    table -> cible.importerBudget(locataire, budget(budget, table)))).toList();
            case FACTURES -> passerelle.factures(connecteur, depuis).stream().map(facture -> new LigneAImporter(facture.reference(),
                    table -> cible.importerFacture(locataire, facture(facture, table)))).toList();
            case PAIEMENTS -> passerelle.paiements(connecteur, depuis).stream().map(paiement -> new LigneAImporter(paiement.reference(),
                    table -> cible.importerPaiement(locataire, paiement(paiement, table)))).toList();
        };
    }

    static BudgetImporteVue budget(BudgetExterneVue budget, TableCorrespondances table) {
        return new BudgetImporteVue(budget.reference(), table.interne(TypeCorrespondance.CENTRE_COUTS, budget.centreCouts()),
                budget.exercice(), budget.montants(), budget.devise());
    }

    static FactureImporteeVue facture(FactureExterneVue facture, TableCorrespondances table) {
        UUID fournisseur = table.interne(TypeCorrespondance.FOURNISSEUR, facture.fournisseur());
        FactureExterneVue.PieceFactureExterne piece = facture.piece() == null
                ? new FactureExterneVue.PieceFactureExterne(null, null, null, null) : facture.piece();
        return new FactureImporteeVue(fournisseur, new FactureImporteeVue.PieceFactureImportee(piece.numero(), piece.date(),
                piece.commande(), piece.devise()), facture.articles().stream().map(article -> new FactureImporteeVue.ArticleFactureImporte(
                table.interne(TypeCorrespondance.ARTICLE, article.article()), article.quantite(), article.prix())).toList());
    }

    /** Le fait d'un paiement est tiré de la référence de son document : le rejouer désigne le même débours. */
    static PaiementImporteVue paiement(PaiementExterneVue paiement, TableCorrespondances table) {
        if (paiement.reference() == null || paiement.reference().isBlank()) {
            throw ValidationEchouee.surLeChamp("reference", REFERENCE_REQUISE);
        }
        UUID fournisseur = table.interne(TypeCorrespondance.FOURNISSEUR, paiement.fournisseur());
        UUID fait = UUID.nameUUIDFromBytes(("paiement-comptable:" + paiement.reference()).getBytes(StandardCharsets.UTF_8));
        return new PaiementImporteVue(fait, paiement.reference(), fournisseur, paiement.numeroFacture(), paiement.date(),
                paiement.montant());
    }
}
