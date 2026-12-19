package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresJoursSites;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.BilansMetsPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BilanMetsPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueDepassement;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Servi supérieur au produit (EF-63, VF-39) : un mets d'un repas des jours examinés dont les portions servies, mises en surplus et
 * perdues dépassent ses portions produites de plus de N % — une des saisies du bilan est fausse. Facteurs : mets, produites, servies,
 * surplus, perdues, écart et tolérance.
 */
public class DetecteurServiSuperieurProduit implements DetecteurAnomalies {

    private final BilansMetsPilotage bilans;

    public DetecteurServiSuperieurProduit(BilansMetsPilotage bilans) {
        this.bilans = Objects.requireNonNull(bilans, "bilans");
    }

    @Override
    public String code() {
        return "servi-superieur-produit";
    }

    @Override
    public TypeAnomalie type() {
        return TypeAnomalie.SERVI_SUPERIEUR_PRODUIT;
    }

    @Override
    public Set<String> permissions() {
        return Set.of(LECTURE_PRODUCTION);
    }

    @Override
    public List<Anomalie> detecter(ContexteDetection contexte) {
        Map<UUID, List<BilanMetsPilotageVue>> lus = bilans.bilans(contexte.locataire(), new CriteresJoursSites(contexte.identifiants(),
                contexte.fenetre().depuis(), contexte.fenetre().aujourdhui()));
        int tolerance = contexte.reglage().seuil();
        return contexte.sites().stream().flatMap(site -> lus.getOrDefault(site.id(), List.of()).stream()
                .flatMap(bilan -> PolitiqueDepassement.ecart(bilan.produites(), bilan.sorties().total(), tolerance)
                        .map(ecart -> anomalie(contexte, site.id(), bilan, ecart)).stream())).toList();
    }

    private Anomalie anomalie(ContexteDetection contexte, UUID site, BilanMetsPilotageVue bilan, BigDecimal ecart) {
        int tolerance = contexte.reglage().seuil();
        FacteursAnomalie facteurs = new FacteursAnomalie().texte("METS", bilan.mets().nom()).nombre("PRODUITES", bilan.produites())
                .nombre("SERVIES", bilan.sorties().servies()).nombre("SURPLUS", bilan.sorties().surplus())
                .nombre("PERDUES", bilan.sorties().perdues()).nombre("ECART_POURCENTAGE", ecart)
                .entier("TOLERANCE_POURCENTAGE", tolerance);
        String cle = ObjetsSaisis.cleRepas(site, bilan.jour(), bilan.typeRepasId());
        return new Anomalie(new Anomalie.Constat(type(), PolitiqueGraviteAnomalies.incoherence(),
                bilan.mets().recetteId().toString()), site, ObjetsSaisis.objet(NatureObjetAnomalie.PRODUCTION, cle,
                contexte.references().libelles()), bilan.jour(), facteurs.liste(), NatureObjetAnomalie.PRODUCTION.faussees());
    }
}
