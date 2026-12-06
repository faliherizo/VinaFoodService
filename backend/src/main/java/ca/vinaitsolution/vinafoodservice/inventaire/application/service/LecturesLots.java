package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LieuxInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LieuInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/** Lectures des lots et du registre de congélation, lieux de stockage des sites et horloge (jour des échéances). */
public record LecturesLots(LotsLecture lots, CongelationsLecture congelations, LieuxInventaire lieux, Horloge horloge) {

    public LecturesLots {
        Objects.requireNonNull(lots, "lots");
        Objects.requireNonNull(congelations, "congelations");
        Objects.requireNonNull(lieux, "lieux");
        Objects.requireNonNull(horloge, "horloge");
    }

    /** Nom de chaque lieu de stockage du site, par identifiant. */
    public Map<UUID, String> nomsDesLieux(LocataireId locataire, SiteId site) {
        return lieux.lieux(locataire, site).stream().collect(Collectors.toMap(LieuInventaireVue::id, LieuInventaireVue::nom));
    }
}
