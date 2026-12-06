package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.List;

/** Rapport entier d'un lot, pour l'export : son numéro, son type et chacune de ses lignes (au plus 5 000), dans l'ordre du fichier. */
public record RapportLotVue(int numero, String type, List<LigneLotVue> lignes) {

    public RapportLotVue {
        lignes = List.copyOf(lignes);
    }
}
