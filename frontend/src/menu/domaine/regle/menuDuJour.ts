import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { MetsDuJour, PresenceAllergene } from "../modele/MenuDuJour";

/** Allergènes d'un mets selon leur présence, écrits dans la langue demandée et triés pour la lecture. */
export function allergenesEcrits(mets: MetsDuJour, presence: PresenceAllergene, langue: string): readonly string[] {
  return mets.allergenes.filter((allergene) => allergene.presence === presence)
    .map((allergene) => libelleTraduit(allergene.libelles, langue, allergene.id))
    .sort((premier, second) => premier.localeCompare(second, langue));
}

/** Date du jour en toutes lettres (« vendredi 18 décembre 2026 ») ; le jour ISO est lu tel quel, sans décalage de fuseau. */
export function dateLongue(jour: string, langue: string): string {
  return new Intl.DateTimeFormat(langue, { weekday: "long", day: "numeric", month: "long", year: "numeric", timeZone: "UTC" })
    .format(new Date(`${jour}T00:00:00Z`));
}
