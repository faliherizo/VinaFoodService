import { useTranslation } from "react-i18next";

interface Proprietes {
  readonly page: number;
  readonly totalPages: number;
  readonly onChanger: (page: number) => void;
}

/** Navigation entre pages d'un tableau (normes §5) : boutons natifs, position annoncée. */
export function Pagination({ page, totalPages, onChanger }: Proprietes) {
  const { t } = useTranslation();
  return (
    <nav aria-label={t("commun.pagination.libelle")} className="pagination">
      <button type="button" disabled={page <= 1} onClick={() => onChanger(page - 1)}>
        {t("commun.pagination.precedente")}
      </button>
      <span aria-live="polite">{t("commun.pagination.position", { page, total: Math.max(totalPages, 1) })}</span>
      <button type="button" disabled={page >= totalPages} onClick={() => onChanger(page + 1)}>
        {t("commun.pagination.suivante")}
      </button>
    </nav>
  );
}
