import { useEffect, useRef } from "react";
import { useTranslation } from "react-i18next";
import { useResoudreConflit } from "../../application/cas-utilisation/useSynchronisation";
import type { OperationLocale, PaquetSite } from "../../domaine/modele/Synchronisation";
import { formaterInstant, valeurLocale, valeurServeur } from "../../domaine/regle/synchronisation";

interface Proprietes {
  readonly operation: OperationLocale;
  readonly paquet: PaquetSite | null;
  readonly estPremiere: boolean;
}

/**
 * Carte d'un conflit (maquette 16) : ma valeur et celle du serveur (auteur, heure), puis deux choix de même taille, sans choix
 * par défaut ; la première carte reçoit le focus à l'ouverture de l'écran. Rien n'est écrasé sans choix (ADR 0102).
 */
export function CarteConflit({ operation, paquet, estPremiere }: Proprietes) {
  const { t, i18n } = useTranslation();
  const resolution = useResoudreConflit();
  const carte = useRef<HTMLElement>(null);
  useEffect(() => { if (estPremiere) carte.current?.focus(); }, [estPremiere]);
  const serveur = valeurServeur(operation, paquet);
  const locale = valeurLocale(operation);
  const conflit = operation.conflit;
  const titre = `conflit-${operation.id}`;
  return (
    <article ref={carte} tabIndex={-1} className="carte-conflit" aria-labelledby={titre}>
      <h3 id={titre}>{operation.designation}</h3>
      <dl className="valeurs-conflit">
        <dt>{t("synchronisation.conflit.maValeur")}</dt>
        <dd>{t("synchronisation.conflit.valeurA", { valeur: locale ?? t("synchronisation.conflit.aucuneValeur"),
          instant: formaterInstant(operation.saisieLe, i18n.language) })}</dd>
        <dt>{t("synchronisation.conflit.valeurServeur")}</dt>
        <dd>{serveur === null ? t("synchronisation.conflit.aucuneValeur") : String(serveur)}
          {conflit !== null && ` — ${t(conflit.auteur === null ? "synchronisation.conflit.modifieeLe" : "synchronisation.conflit.modifieeParLe",
            { auteur: conflit.auteur, instant: formaterInstant(conflit.modifieLe, i18n.language) })}`}</dd>
      </dl>
      <div className="actions choix-conflit">
        <button type="button" disabled={resolution.isPending}
          onClick={() => { resolution.mutate({ operationId: operation.id, choix: "mienne" }); }}>{t("synchronisation.conflit.garderMienne")}</button>
        <button type="button" disabled={resolution.isPending}
          onClick={() => { resolution.mutate({ operationId: operation.id, choix: "serveur" }); }}>{t("synchronisation.conflit.garderServeur")}</button>
      </div>
    </article>
  );
}
