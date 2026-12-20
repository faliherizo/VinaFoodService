package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ColonneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.GabaritRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.MouvementRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.ControleOuverture;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.LigneOuverture;

import java.time.Instant;
import java.util.List;

import static ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.ControleOuverture.COUT;
import static ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.ControleOuverture.DENREE;
import static ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.ControleOuverture.LIEU;
import static ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.ControleOuverture.NUMERO_LOT;
import static ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.ControleOuverture.PEREMPTION;
import static ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.ControleOuverture.QUANTITE;
import static ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.ControleOuverture.SITE;
import static ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.ControleOuverture.UNITE;

/**
 * Reprise de l'inventaire d'ouverture (VF-49, EF-59 ; ADR 0136) : une ligne par site, denrée et numéro de lot, clé naturelle
 * reprise dans l'origine du mouvement ({@code REPRISE}, identifiant dérivé de la clé). Chaque ligne valide devient une entrée
 * écrite par le point d'entrée publié de l'inventaire ({@link EnregistrerMouvementGestionnaire}, sous le verrou du site) : le coût
 * moyen part du coût repris (ADR 0124) et une ligne qui porte un numéro de lot ou une péremption crée son lot (ADR 0132). La
 * contrainte d'unicité de l'origine rend tout rejeu, et tout second dépôt du même fichier, sans effet.
 */
public class RepriseInventaireAdaptateur implements CibleReprise {

    static final String TYPE = "inventaire-ouverture";
    private static final int RANG = 4;
    private static final GabaritRepriseVue GABARIT = new GabaritRepriseVue(TYPE, RANG, List.of(
            new ColonneRepriseVue(SITE, "site", true), new ColonneRepriseVue(DENREE, "food_item", true),
            new ColonneRepriseVue(QUANTITE, "quantity", true), new ColonneRepriseVue(UNITE, "unit", true),
            new ColonneRepriseVue(COUT, "unit_cost", true), new ColonneRepriseVue(LIEU, "storage_location", false),
            new ColonneRepriseVue(NUMERO_LOT, "lot_number", false), new ColonneRepriseVue(PEREMPTION, "expiry_date", false)),
            SITE + "+" + DENREE + "+" + NUMERO_LOT);

    private final ControleOuverture.Sources sources;
    private final MouvementRepository mouvements;
    private final EnregistrerMouvementGestionnaire entrees;
    private final Horloge horloge;

    public RepriseInventaireAdaptateur(ControleOuverture.Sources sources, MouvementRepository mouvements,
                                       EnregistrerMouvementGestionnaire entrees, Horloge horloge) {
        this.sources = sources;
        this.mouvements = mouvements;
        this.entrees = entrees;
        this.horloge = horloge;
    }

    @Override
    public GabaritRepriseVue gabarit() {
        return GABARIT;
    }

    @Override
    public List<VerdictRepriseVue> valider(LocataireId locataire, List<LigneRepriseVue> lignes, boolean activer) {
        return new ControleOuverture(sources, mouvements, locataire).controler(lignes).stream().map(LigneOuverture::verdict).toList();
    }

    @Override
    public List<VerdictRepriseVue> appliquer(LocataireId locataire, List<LigneRepriseVue> lignes, boolean activer, Acteur auteur) {
        Instant le = horloge.maintenant();
        return new ControleOuverture(sources, mouvements, locataire).controler(lignes).stream()
                .map(ligne -> ecrire(locataire, ligne, auteur, le)).toList();
    }

    /** Écrit la ligne à appliquer ; une entrée qu'une application concurrente vient d'écrire est déjà présente. */
    private VerdictRepriseVue ecrire(LocataireId locataire, LigneOuverture ligne, Acteur auteur, Instant le) {
        VerdictRepriseVue verdict = ligne.verdict();
        if (verdict.statut() != VerdictRepriseVue.Statut.A_APPLIQUER) {
            return verdict;
        }
        boolean estEcrite = entrees.traiter(ligne.commande(locataire, auteur, le)).isPresent();
        return estEcrite ? VerdictRepriseVue.appliquee(verdict.numero(), verdict.cle())
                : VerdictRepriseVue.inchangee(verdict.numero(), verdict.cle());
    }
}
