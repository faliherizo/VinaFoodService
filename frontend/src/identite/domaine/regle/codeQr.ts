/** Zone de silence exigée autour d'un code QR (ISO/IEC 18004) : quatre modules clairs de chaque côté. */
export const MARGE_CODE_QR = 4;

/** Code QR prêt à dessiner : côté en modules (marge comprise) et tracé SVG des modules foncés. */
export interface DessinCodeQr {
  readonly cote: number;
  readonly trace: string;
}

/**
 * Tracé du code QR reçu de l'API (une rangée par chaîne, « 1 » pour un module foncé), décalé de la zone de silence : chaque module
 * foncé est un carré d'un module, en coordonnées entières pour un rendu net (`shape-rendering="crispEdges"`).
 */
export function dessinCodeQr(matrice: readonly string[]): DessinCodeQr {
  const trace = matrice.flatMap((rangee, y) => Array.from({ length: rangee.length }, (_, x) => x)
    .filter((x) => rangee.charAt(x) === "1")
    .map((x) => `M${String(x + MARGE_CODE_QR)} ${String(y + MARGE_CODE_QR)}h1v1h-1z`)).join("");
  return { cote: matrice.length + 2 * MARGE_CODE_QR, trace };
}
