package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrixFacturesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PrixFacturePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiquePrixConvenu;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Prix facturé hors du prix convenu (EF-63, VF-60, ADR 0187) : les lignes des factures datées dans les jours examinés, rapprochées par
 * la finance d'une réception attestée et du prix convenu au contrat en vigueur le jour de la livraison, lues en une fois pour tous les
 * sites ; une ligne est une anomalie quand elle sort des deux tolérances du tenant (pourcentage, puis montant de la ligne), la tolérance
 * du contrat élargissant celle en pourcentage. La donnée visée est la ligne (« facture|denrée »), nommée par sa désignation ; le jour est
 * celui de la facture. Facteurs : facture, fournisseur, commande, denrée, contrat, livraison, prix convenu et facturé, quantité, écarts et
 * tolérances.
 */
public class DetecteurPrixFacturesHorsConvenu implements DetecteurAnomalies {

    /** Lecture du contrôle des prix facturés. */
    static final String LECTURE_FINANCE = "finance.controle.lire";

    private final PrixFacturesPilotage factures;

    public DetecteurPrixFacturesHorsConvenu(PrixFacturesPilotage factures) {
        this.factures = Objects.requireNonNull(factures, "factures");
    }

    @Override
    public String code() {
        return "prix-factures-hors-convenu";
    }

    @Override
    public TypeAnomalie type() {
        return TypeAnomalie.PRIX_FACTURE_HORS_CONVENU;
    }

    @Override
    public Set<String> permissions() {
        return Set.of(LECTURE_FINANCE);
    }

    @Override
    public List<Anomalie> detecter(ContexteDetection contexte) {
        Map<UUID, List<PrixFacturePilotageVue>> lues = factures.lignes(contexte.locataire(), new CriteresJoursSites(
                contexte.identifiants(), contexte.fenetre().depuis(), contexte.fenetre().aujourdhui()));
        return contexte.sites().stream().flatMap(site -> lues.getOrDefault(site.id(), List.of()).stream()
                .flatMap(ligne -> anomalie(site.id(), ligne, contexte).stream())).toList();
    }

    private Optional<Anomalie> anomalie(UUID site, PrixFacturePilotageVue ligne, ContexteDetection contexte) {
        BigDecimal pourcentage = PolitiquePrixConvenu.toleranceAppliquee(contexte.reglage().seuil(), ligne.prix().toleranceAccord());
        PolitiquePrixConvenu.Tolerance tolerance = new PolitiquePrixConvenu.Tolerance(pourcentage,
                BigDecimal.valueOf(contexte.reglage().fenetre()));
        return PolitiquePrixConvenu.horsConvenu(ligne.prix().convenu(), ligne.prix().facture(), ligne.quantite(), tolerance)
                .map(ecart -> new Anomalie(new Anomalie.Constat(type(), PolitiqueGraviteAnomalies.prixFacture(ecart.pourcentage(),
                        pourcentage), "facture"), site, new Anomalie.Objet(NatureObjetAnomalie.FACTURE, ligne.cle(), ligne.designation()),
                        ligne.facture().date(), facteurs(ligne, ecart, tolerance), NatureObjetAnomalie.FACTURE.faussees()));
    }

    private static List<Alerte.Facteur> facteurs(PrixFacturePilotageVue ligne, PolitiquePrixConvenu.Ecart ecart,
                                                 PolitiquePrixConvenu.Tolerance tolerance) {
        PrixFacturePilotageVue.Facture facture = ligne.facture();
        return new FacteursAnomalie().texte("FACTURE", facture.numero()).texte("FOURNISSEUR", facture.fournisseurNom())
                .texte("COMMANDE", facture.commandeNumero()).texte("DENREE", ligne.designation()).texte("ACCORD", ligne.prix().accord())
                .texte("LIVREE_LE", facture.livreeLe().toString()).nombre("PRIX_CONVENU", ligne.prix().convenu())
                .nombre("PRIX_FACTURE", ligne.prix().facture()).nombre("QUANTITE_FACTUREE", ligne.quantite())
                .nombre("ECART_POURCENTAGE", ecart.pourcentage()).nombre("ECART_MONTANT", ecart.montant())
                .nombre("TOLERANCE_POURCENTAGE", tolerance.pourcentage()).nombre("TOLERANCE_MONTANT", tolerance.montant()).liste();
    }
}
