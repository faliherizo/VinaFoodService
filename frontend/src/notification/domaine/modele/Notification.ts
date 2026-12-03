/** Destinataires désignés par type de notification (adresses triées) et types proposés par la plateforme (MT-08 a). */
export interface Destinataires {
  readonly destinataires: Readonly<Record<string, readonly string[]>>;
  readonly types: readonly string[];
}

export type StatutNotification = "EN_ATTENTE" | "ENVOYEE" | "ECHEC";

/** Notification de la boîte d'envoi : type et destinataire seulement, jamais une donnée de l'événement. */
export interface NotificationEnvoi {
  readonly id: string;
  readonly type: string;
  readonly destinataire: string;
  readonly statut: StatutNotification;
  readonly tentatives: number;
  readonly motif: string | null;
  readonly preparee: string;
}

export interface PageNotifications {
  readonly elements: readonly NotificationEnvoi[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

/** Adresses saisies une par ligne (ou séparées par des virgules) : espaces retirés, lignes vides ignorées. */
export function adressesSaisies(texte: string): string[] {
  return texte.split(/[\n,;]/).map((adresse) => adresse.trim()).filter((adresse) => adresse !== "");
}
