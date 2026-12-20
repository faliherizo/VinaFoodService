package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.AchatsPublies;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ValorisationInventairePubliee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * Lectures qu'un rapport exige sur un site en plus de celles des rapports et des coûts (VF-51, ENF-11) : un rapport ne révèle aucun
 * montant que l'écran du module source cacherait — les achats exigent la lecture de l'approvisionnement, la valeur d'inventaire et le
 * coût par convive celle de l'inventaire.
 */
public final class LecturesRapport {

    private static final Map<TypeRapport, Set<String>> SUPPLEMENTAIRES = new EnumMap<>(Map.of(
            TypeRapport.ACHATS, Set.of(AchatsPublies.PERMISSION_LECTURE),
            TypeRapport.VALEUR_INVENTAIRE, Set.of(ValorisationInventairePubliee.PERMISSION_LECTURE),
            TypeRapport.COUT_CONVIVE, Set.of(ValorisationInventairePubliee.PERMISSION_LECTURE)));

    private LecturesRapport() {
    }

    public static Set<String> supplementaires(TypeRapport rapport) {
        return SUPPLEMENTAIRES.getOrDefault(rapport, Set.of());
    }
}
