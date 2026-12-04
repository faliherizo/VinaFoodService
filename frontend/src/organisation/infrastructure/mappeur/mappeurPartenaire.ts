import {
  ETATS_AFFECTATION, NATURES_PARTENAIRE, type Affectation, type EtatAffectation, type NaturePartenaire, type NouveauPartenaire, type NouvelleAffectation, type Partenaire,
} from "../../domaine/modele/Partenaire";
import type { AffectationDto } from "../dto/AffectationDto";
import type { PartenaireDto } from "../dto/PartenaireDto";

function estNature(valeur: string): valeur is NaturePartenaire {
  return (NATURES_PARTENAIRE as readonly string[]).includes(valeur);
}

/** Un numéro externe absent du JSON devient `null` ; une nature inconnue du client est un contrat rompu, signalé tel quel. */
export function versPartenaire(dto: PartenaireDto): Partenaire {
  if (!estNature(dto.nature)) throw new Error(`Nature de partenaire inconnue : ${dto.nature}`);
  return { id: dto.id, code: dto.code, nom: dto.nom, nature: dto.nature, numeroExterne: dto.numeroExterne ?? null };
}

function estEtat(valeur: string): valeur is EtatAffectation {
  return (ETATS_AFFECTATION as readonly string[]).includes(valeur);
}

/** Une fin absente du JSON devient `null` (affectation sans fin prévue) ; un état inconnu du client est un contrat rompu. */
export function versAffectation(dto: AffectationDto): Affectation {
  if (!estEtat(dto.etat)) throw new Error(`État d'affectation inconnu : ${dto.etat}`);
  return { id: dto.id, installationId: dto.installationId, debut: dto.debut, fin: dto.fin ?? null, etat: dto.etat,
    estOuverte: dto.estOuverte };
}

/** Un numéro externe vide n'est pas envoyé. */
export function versDemandePartenaire(nouveau: NouveauPartenaire): Record<string, string> {
  return {
    code: nouveau.code,
    nom: nouveau.nom,
    nature: nouveau.nature,
    ...(nouveau.numeroExterne.trim() === "" ? {} : { numeroExterne: nouveau.numeroExterne }),
  };
}

/** Un site, un début ou une fin vides ne sont pas envoyés : le serveur nomme le champ manquant. */
export function versDemandeAffectation(nouvelle: NouvelleAffectation): Record<string, string> {
  return {
    ...(nouvelle.installationId === "" ? {} : { installationId: nouvelle.installationId }),
    ...(nouvelle.debut === "" ? {} : { debut: nouvelle.debut }),
    ...(nouvelle.fin === "" ? {} : { fin: nouvelle.fin }),
  };
}
