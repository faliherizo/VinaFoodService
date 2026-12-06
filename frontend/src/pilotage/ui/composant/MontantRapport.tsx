import { signe } from "../../domaine/regle/rapports";
import type { FormatsRapport } from "./useFormatsRapport";

interface ProprietesMontant {
  readonly valeur: number | null;
  readonly formats: FormatsRapport;
  /** Un coût manque : le montant est un minimum, écrit « ≥ » à l'écran et « au moins » dans le nom accessible. */
  readonly estMinimum?: boolean;
}

/** Montant en dollars canadiens ; une valeur absente s'écrit « non disponible », jamais 0 $. */
export function MontantRapport({ valeur, formats, estMinimum = false }: ProprietesMontant) {
  if (valeur === null) {
    return (
      <>
        <span aria-hidden="true">—</span>
        <span className="visuellement-masque">{formats.t("pilotage.nonDisponible")}</span>
      </>
    );
  }
  if (!estMinimum) return <>{formats.montant(valeur)}</>;
  return (
    <>
      <span aria-hidden="true">≥ </span>
      <span className="visuellement-masque">{formats.t("pilotage.auMoins")} </span>
      {formats.montant(valeur)}
    </>
  );
}

interface ProprietesSigne {
  readonly valeur: number | null;
  readonly formats: FormatsRapport;
}

/** Montant signé : « +0,28 $ » à l'écran, « plus 0,28 $ » pour les technologies d'assistance (maquette 21). */
export function MontantSigne({ valeur, formats }: ProprietesSigne) {
  if (valeur === null) return <MontantRapport valeur={null} formats={formats} />;
  return (
    <>
      <span aria-hidden="true">{formats.montantSigne(valeur)}</span>
      <span className="visuellement-masque">{formats.t(`pilotage.signe.${signe(valeur)}`, { montant: formats.montant(Math.abs(valeur)) })}</span>
    </>
  );
}
