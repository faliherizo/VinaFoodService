import { useEffect, useRef } from "react";
import { useTranslation } from "react-i18next";
import type { Catalogue } from "../../domaine/modele/Catalogue";
import { libelleSaisi } from "../../domaine/regle/libelleSaisi";

interface Proprietes {
  /** Version courante rechargée après une édition concurrente ; `null` tant qu'aucune ne l'a été (ou après un nouvel envoi). */
  readonly rappel: Catalogue | null;
}

/**
 * Rappel de la version courante d'un catalogue (EF-03). La région `status` existe dès l'ouverture, afin que le texte injecté
 * soit annoncé ; le rappel reçoit le focus à son apparition, le bouton qui l'avait disparaissant avec l'alerte (WCAG 2.4.3).
 */
export function RappelVersionCourante({ rappel }: Proprietes) {
  const { t } = useTranslation();
  const zone = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (rappel !== null) zone.current?.focus();
  }, [rappel]);
  return (
    <div role="status">
      {rappel !== null && (
        <div ref={zone} tabIndex={-1}>
          <p>{t("commun.conflit.recharge")}</p>
          <p>{t("referentiel.catalogues.modification.versionCourante", {
            francais: libelleSaisi(rappel.libelles, "fr-CA"),
            anglais: libelleSaisi(rappel.libelles, "en-CA") || t("referentiel.catalogues.modification.aucunLibelle"),
          })}</p>
        </div>
      )}
    </div>
  );
}
