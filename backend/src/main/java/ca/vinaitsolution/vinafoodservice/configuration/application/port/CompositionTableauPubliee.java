package ca.vinaitsolution.vinafoodservice.configuration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;

/**
 * Port publié aux autres modules (VF-25, tableaux de bord du pilotage) : les noms des indicateurs que le tenant retient, dans
 * l'ordre choisi (au plus 12) ; sans composition enregistrée, tous les indicateurs du logiciel dans leur ordre par défaut. Aucune
 * permission n'est appliquée : le lecteur filtre selon la portée de l'utilisateur.
 */
public interface CompositionTableauPubliee {

    @ReferentielBorne
    List<String> retenus(LocataireId locataire);
}
