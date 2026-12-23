/** Rôle du tenant : un ensemble nommé de permissions définies par le logiciel (MT-07). */
export interface Role {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly permissions: readonly string[];
}

/** Utilisateur inscrit par le tenant, identifié par son sujet chez le fournisseur d'identité. */
export interface Utilisateur {
  readonly id: string;
  readonly sujet: string;
  readonly nomAffiche: string;
  readonly estActif: boolean;
}

/** Attribution d'un rôle ; `installationId` nul = tout le tenant. */
export interface Attribution {
  readonly id: string;
  readonly roleId: string;
  readonly codeRole: string;
  readonly installationId: string | null;
}

/** Organisation partenaire proposée au rattachement d'un utilisateur (VF-01c) ; la nature est celle que publie l'API. */
export interface OrganisationRattachable {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly nature: string;
}

/** Organisation pour laquelle un utilisateur travaille : le donneur d'ordre, désigné explicitement, ou un partenaire (ADR 0201). */
export type CibleRattachement = { readonly nature: "DONNEUR_ORDRE" } | { readonly nature: "ORGANISATION_PARTENAIRE"; readonly partenaireId: string };

/** Période d'appartenance datée par le serveur : début inclus, fin exclue ; sans fin, elle est en cours. */
export interface PeriodeRattachement {
  readonly cible: CibleRattachement;
  readonly debut: string;
  readonly fin: string | null;
}

/** Rattachement en vigueur aujourd'hui (null : aucun, donc aucun accès) et historique, la période la plus récente d'abord. */
export interface RattachementUtilisateur {
  readonly enVigueur: PeriodeRattachement | null;
  readonly periodes: readonly PeriodeRattachement[];
}

/** Installation proposée comme portée d'une attribution. */
export interface InstallationPortee {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

export interface PageUtilisateurs {
  readonly elements: readonly Utilisateur[];
  readonly page: number;
  readonly totalPages: number;
}

export interface NouveauRole {
  readonly code: string;
  readonly nom: string;
  readonly permissions: readonly string[];
}

export interface NouvelUtilisateur {
  readonly sujet: string;
  readonly nomAffiche: string;
}

/** `installationId` vide : tout le tenant. */
export interface NouvelleAttribution {
  readonly roleId: string;
  readonly installationId: string;
}

/** Identité du fournisseur de l'organisation rattachée à un compte (MT-12 a, ADR 0036). */
export interface IdentiteExterne {
  readonly id: string;
  readonly emetteur: string;
  readonly sujetExterne: string;
}

/** Invitation émise : son code n'est montré qu'une fois, à l'administrateur qui le transmet. */
export interface Invitation {
  readonly code: string;
  readonly expireLe: string;
}

/** Paramètres de session du tenant (ST-25, VM-02b) : une durée absolue nulle s'en remet à celle de la plateforme. */
export interface ParametresSession {
  readonly inactiviteMinutes: number;
  readonly dureeAbsolueMinutes: number | null;
}

/** Saisie des paramètres de session : un champ vide vaut null ; la durée absolue est toujours envoyée (ADR 0044). */
export interface SaisieParametresSession {
  readonly inactiviteMinutes: number | null;
  readonly dureeAbsolueMinutes: number | null;
}
