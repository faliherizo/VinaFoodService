import { useTranslation } from "react-i18next";
import { dessinCodeQr } from "../../domaine/regle/codeQr";

interface Proprietes {
  readonly matrice: readonly string[];
}

/** Côté affiché, en pixels CSS : au moins 200 px, pour qu'une caméra le lise sans zoom. */
const COTE_AFFICHE = 232;

/**
 * Code QR de l'enrôlement (VM-06, CA-10), dessiné en SVG net, zone de silence comprise. Modules foncés sur fond clair quel que soit le
 * thème : les lecteurs de code QR l'exigent. Il ne vient jamais seul : la clé lisible l'accompagne (WCAG 1.1.1).
 */
export function CodeQr({ matrice }: Proprietes) {
  const { t } = useTranslation();
  const { cote, trace } = dessinCodeQr(matrice);
  return (
    <svg role="img" aria-label={t("compte.secondFacteur.qr")} viewBox={`0 0 ${String(cote)} ${String(cote)}`} width={COTE_AFFICHE}
      height={COTE_AFFICHE} shapeRendering="crispEdges" className="code-qr">
      <rect width={cote} height={cote} fill="#ffffff" />
      <path d={trace} fill="#000000" />
    </svg>
  );
}
