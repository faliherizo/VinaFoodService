package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.InventairePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EtatInventairePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.MesureIndicateur;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Denrées à surveiller (EF-33) : au stock théorique négatif, ou dont l'écart au dernier compte dépasse le seuil du tenant — les
 * mêmes que la synthèse de l'inventaire. Facteurs : les deux décomptes.
 */
public record SourceDenreesASurveiller(InventairePilotage inventaire) implements SourceIndicateur {

    public static final String STOCKS_NEGATIFS = "STOCKS_NEGATIFS";
    public static final String ECARTS_HORS_SEUIL = "ECARTS_HORS_SEUIL";

    public SourceDenreesASurveiller {
        Objects.requireNonNull(inventaire, "inventaire");
    }

    @Override
    public MesureIndicateur mesurer(DemandeMesure demande) {
        List<EtatInventairePilotageVue> etats = inventaire.etats(demande.locataire(), demande.sites());
        long negatifs = etats.stream().mapToLong(etat -> etat.surveillance().nombreNegatifs()).sum();
        long horsSeuil = etats.stream().mapToLong(etat -> etat.surveillance().nombreHorsSeuil()).sum();
        return MesureIndicateur.somme(etats.stream().collect(Collectors.toMap(EtatInventairePilotageVue::siteId,
                        etat -> BigDecimal.valueOf(etat.surveillance().nombreNegatifs() + etat.surveillance().nombreHorsSeuil()),
                        BigDecimal::add)),
                List.of(new MesureIndicateur.Facteur(STOCKS_NEGATIFS, BigDecimal.valueOf(negatifs)),
                        new MesureIndicateur.Facteur(ECARTS_HORS_SEUIL, BigDecimal.valueOf(horsSeuil))));
    }
}
