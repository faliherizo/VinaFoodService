package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

/** Types de plat du bottin (catalogue désigné par le tenant, ADR 0005), vus du coût. */
public interface TypesPlatCout {

    /** Vrai pour une valeur en vigueur du catalogue désigné pour les types de plat ; faux sinon, et sans désignation. */
    boolean estEnVigueur(LocataireId locataire, TypePlatId typePlat);
}
