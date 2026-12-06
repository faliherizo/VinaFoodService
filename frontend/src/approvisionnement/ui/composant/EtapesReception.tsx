import { useTranslation } from "react-i18next";
import { ETAPES_RECEPTION, type EtapeReception } from "../../domaine/modele/Reception";

interface Proprietes {
  readonly courante: EtapeReception;
  /** Avant le commencement, seule l'étape du bon est accessible. */
  readonly estCommencee: boolean;
  readonly onChoisir: (etape: EtapeReception) => void;
}

/** Parcours en quatre étapes (maquette 13) : liste ordonnée, l'étape courante annoncée par `aria-current="step"`. */
export function EtapesReception({ courante, estCommencee, onChoisir }: Proprietes) {
  const { t } = useTranslation();
  const rang = ETAPES_RECEPTION.indexOf(courante) + 1;
  return (
    <nav aria-label={t("approvisionnement.reception.etapes")} className="etapes-reception">
      <p className="etape-courante">{t("approvisionnement.reception.etapeCourante", { rang,
        etape: t(`approvisionnement.reception.etape.${courante}`) })}</p>
      <ol>
        {ETAPES_RECEPTION.map((etape) => (
          <li key={etape} aria-current={etape === courante ? "step" : undefined}>
            <button type="button" disabled={!estCommencee && etape !== "bon"} onClick={() => onChoisir(etape)}>
              {t(`approvisionnement.reception.etape.${etape}`)}</button>
          </li>))}
      </ol>
    </nav>
  );
}
