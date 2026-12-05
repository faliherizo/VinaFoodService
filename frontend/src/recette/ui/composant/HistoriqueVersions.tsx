import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import type { JalonsVersion, Recette } from "../../domaine/modele/Recette";
import { dateDeLInstant } from "../../domaine/regle/versions";

interface Proprietes {
  readonly recette: Recette;
  /** Version affichée : son lien porte `aria-current`. */
  readonly numero: number;
}

/** Jalons écrits d'une version : créée, puis activée et remplacée s'il y a lieu. */
function useJalons(): (version: JalonsVersion) => string {
  const { t } = useTranslation();
  return (version) => [
    t(`recette.etatVersion.${version.etat}`),
    t("recette.historique.creee", { date: dateDeLInstant(version.creeeLe) }),
    ...(version.activeeLe === null ? [] : [t("recette.historique.activee", { date: dateDeLInstant(version.activeeLe) })]),
    ...(version.remplaceeLe === null ? [] : [t("recette.historique.remplacee", { date: dateDeLInstant(version.remplaceeLe) })]),
  ].join(" · ");
}

/** Historique des versions (CA-12, CA-17) : chaque version s'ouvre en lecture ; la plus récente d'abord. */
export function HistoriqueVersions({ recette, numero }: Proprietes) {
  const { t } = useTranslation();
  const jalons = useJalons();
  const adresse = (version: number) => `/planification/recettes/${encodeURIComponent(recette.id)}?version=${String(version)}`;
  return (
    <section aria-labelledby="titre-historique" className="historique-recette">
      <h2 id="titre-historique">{t("recette.historique.titre")}</h2>
      <ul className="liste-recette historique-versions">
        {[...recette.versions].reverse().map((version) => (
          <li key={version.numero}>
            <Link to={adresse(version.numero)} aria-current={version.numero === numero ? "true" : undefined}>
              {t("recette.historique.version", { numero: version.numero })}
            </Link>
            <span className="detail-ligne">{jalons(version)}</span>
          </li>
        ))}
      </ul>
    </section>
  );
}
