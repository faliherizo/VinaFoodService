import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import type { ListePrix, References } from "../../domaine/modele/Tarification";
import { etatAffiche, nomFournisseur } from "../../domaine/regle/formatage";

interface Proprietes {
  readonly listes: readonly ListePrix[];
  readonly references: References;
}

/** Listes de prix de la page : période, source, lignes et état écrits en texte ; « Examiner » pour une liste à examiner. */
export function TableauListes({ listes, references }: Proprietes) {
  const { t } = useTranslation();
  const colonnes = {
    fournisseur: t("tarification.listes.colonne.fournisseur"), periode: t("tarification.listes.colonne.periode"),
    source: t("tarification.listes.colonne.source"), lignes: t("tarification.listes.colonne.lignes"),
    etat: t("tarification.listes.colonne.etat"), actions: t("tarification.listes.colonne.actions"),
  };
  return (
    <table className="tableau-empile">
      <thead>
        <tr>
          {Object.values(colonnes).map((libelle) => <th key={libelle} scope="col">{libelle}</th>)}
        </tr>
      </thead>
      <tbody>
        {listes.map((liste) => {
          const etat = etatAffiche(liste);
          return (
            <tr key={liste.id}>
              <td data-libelle={colonnes.fournisseur}>{nomFournisseur(references, liste.fournisseurId)}</td>
              <td data-libelle={colonnes.periode}>{liste.finVigueur === null ? t("tarification.listes.des", { debut: liste.enVigueurLe })
                : t("tarification.listes.periode", { debut: liste.enVigueurLe, fin: liste.finVigueur })}</td>
              <td data-libelle={colonnes.source}>{t(`tarification.source.${liste.source}`)}</td>
              <td data-libelle={colonnes.lignes}>{liste.nombreLignes}</td>
              <td data-libelle={colonnes.etat}>{t(`tarification.etatListe.${etat}`, { quarantaine: liste.enQuarantaine,
                erreurs: liste.enErreur })}</td>
              <td data-libelle={colonnes.actions}>
                <Link to={`/approvisionnement/prix/listes/${encodeURIComponent(liste.id)}`}>
                  {t(etat === "EN_EXAMEN" || etat === "REJETEE" ? "tarification.listes.examiner" : "tarification.listes.consulter")}
                </Link>
              </td>
            </tr>
          );
        })}
      </tbody>
    </table>
  );
}
