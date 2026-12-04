import { useEffect, useRef } from "react";
import { useTranslation } from "react-i18next";
import { useRegions } from "../../application/cas-utilisation/useRegions";
import type { Installation, Region } from "../../domaine/modele/Installation";

interface Proprietes {
  /** Version courante rechargée après une modification concurrente ; `null` tant qu'aucune ne l'a été (ou après un envoi). */
  readonly rappel: Installation | null;
}

/**
 * Rappel de la version courante d'un site (ADR 0040). La région `status` existe dès l'ouverture, afin que le texte injecté soit
 * annoncé ; le rappel reçoit le focus à son apparition, le bouton qui l'avait disparaissant avec l'alerte (WCAG 2.4.3).
 */
export function RappelSiteCourant({ rappel }: Proprietes) {
  const { t } = useTranslation();
  const regions = useRegions().data ?? [];
  const zone = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (rappel !== null) zone.current?.focus();
  }, [rappel]);
  return (
    <div role="status">
      {rappel !== null && (
        <div ref={zone} tabIndex={-1}>
          <p>{t("commun.conflit.recharge")}</p>
          <p>{t("organisation.modification.versionCourante", { nom: rappel.nom, fuseau: rappel.fuseau,
            region: regionDe(rappel, regions) ?? t("organisation.modification.sansRegion"),
            capacite: rappel.capacite === null ? t("organisation.modification.sansCapacite")
              : t("organisation.implantation.capacite", { capacite: rappel.capacite }) })}</p>
        </div>
      )}
    </div>
  );
}

/** Code et nom de la région du site, s'il en a une connue de la liste. */
function regionDe(site: Installation, regions: readonly Region[]): string | undefined {
  const region = regions.find((candidate) => candidate.id === site.regionId);
  return region === undefined ? undefined : `${region.code} — ${region.nom}`;
}
