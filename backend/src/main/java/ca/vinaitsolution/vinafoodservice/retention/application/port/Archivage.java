package ca.vinaitsolution.vinafoodservice.retention.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.Instant;

/**
 * Archivage et disposition bornés d'une catégorie du tenant (ADR 0031) : seules les fonctions de base dédiées copient, retirent et
 * détruisent ; le rôle applicatif n'a aucun DELETE.
 */
public interface Archivage {

    /** Lignes terminées antérieures à {@code avant} copiées dans l'archive puis retirées, au plus {@code limite} ; rend leur nombre. */
    int archiver(LocataireId locataire, String categorie, Instant avant, int limite);

    /** Archives de la catégorie archivées avant {@code avant} détruites, au plus {@code limite} ; rend leur nombre. */
    int disposer(LocataireId locataire, String categorie, Instant avant, int limite);
}
