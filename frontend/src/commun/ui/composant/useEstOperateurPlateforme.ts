import { useSession } from "../../application/cas-utilisation/useSession";

/** Vrai pour un jeton de la console de la plateforme (ADR 0011) : la navigation se limite alors à la console (MT-01 bis). */
export function useEstOperateurPlateforme(): boolean {
  return useSession().portee() === "plateforme";
}
