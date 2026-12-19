package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.DenreesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PertesStockPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DenreePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteStockPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueDepassement;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Perte supérieure au stock (EF-63, VF-39) : une perte d'une denrée, survenue dans les jours examinés, qui dépasse de plus de N % le
 * stock théorique de la denrée au site juste avant elle — la perte, ou une entrée oubliée, est à corriger. Facteurs : denrée, quantité
 * perdue, stock avant, écart et tolérance. La donnée visée est « site|jour|denrée », son repère le mouvement de la perte.
 */
public class DetecteurPerteSuperieureStock implements DetecteurAnomalies {

    /** Lecture de l'inventaire. */
    static final String LECTURE_INVENTAIRE = "inventaire.lire";

    private final PertesStockPilotage pertes;
    private final DenreesPilotage denrees;

    public DetecteurPerteSuperieureStock(PertesStockPilotage pertes, DenreesPilotage denrees) {
        this.pertes = Objects.requireNonNull(pertes, "pertes");
        this.denrees = Objects.requireNonNull(denrees, "denrees");
    }

    @Override
    public String code() {
        return "perte-superieure-stock";
    }

    @Override
    public TypeAnomalie type() {
        return TypeAnomalie.PERTE_SUPERIEURE_STOCK;
    }

    @Override
    public Set<String> permissions() {
        return Set.of(LECTURE_INVENTAIRE);
    }

    /** Perte d'un site et son écart au stock. */
    private record Excedentaire(UUID site, PerteStockPilotageVue perte, BigDecimal ecart) {
    }

    @Override
    public List<Anomalie> detecter(ContexteDetection contexte) {
        FenetreDetection fenetre = contexte.fenetre();
        Map<UUID, List<PerteStockPilotageVue>> lues = pertes.pertes(contexte.locataire(), new CriteresSaisiesPilotage(
                contexte.identifiants(), fenetre.debutDu(fenetre.depuis()), fenetre.maintenant().plusMillis(1)));
        int tolerance = contexte.reglage().seuil();
        List<Excedentaire> excedentaires = contexte.sites().stream().flatMap(site -> lues.getOrDefault(site.id(), List.of()).stream()
                .flatMap(perte -> PolitiqueDepassement.ecart(perte.stockAvant(), perte.perdue(), tolerance)
                        .map(ecart -> new Excedentaire(site.id(), perte, ecart)).stream())).toList();
        if (excedentaires.isEmpty()) {
            return List.of();
        }
        Map<UUID, DenreePilotageVue> noms = denrees.denrees(contexte.locataire(), excedentaires.stream()
                .map(excedentaire -> excedentaire.perte().denreeId()).collect(Collectors.toSet()));
        return excedentaires.stream().map(excedentaire -> anomalie(contexte, excedentaire, noms)).toList();
    }

    private Anomalie anomalie(ContexteDetection contexte, Excedentaire excedentaire, Map<UUID, DenreePilotageVue> noms) {
        PerteStockPilotageVue perte = excedentaire.perte();
        LocalDate jour = contexte.fenetre().jourDe(perte.survenueLe());
        String nom = Optional.ofNullable(noms.get(perte.denreeId())).map(DenreePilotageVue::nom).orElse(perte.denreeId().toString());
        FacteursAnomalie facteurs = new FacteursAnomalie().texte("DENREE", nom).nombre("PERDUE", perte.perdue())
                .nombre("STOCK_AVANT", perte.stockAvant()).nombre("ECART_POURCENTAGE", excedentaire.ecart())
                .entier("TOLERANCE_POURCENTAGE", contexte.reglage().seuil());
        String cle = String.join("|", excedentaire.site().toString(), jour.toString(), perte.denreeId().toString());
        return new Anomalie(new Anomalie.Constat(type(), PolitiqueGraviteAnomalies.incoherence(), perte.mouvementId().toString()),
                excedentaire.site(), new Anomalie.Objet(NatureObjetAnomalie.PERTE, cle, nom), jour, facteurs.liste(),
                NatureObjetAnomalie.PERTE.faussees());
    }
}
