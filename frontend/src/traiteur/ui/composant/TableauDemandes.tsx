import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useDemandesSite } from "../../application/cas-utilisation/useTraiteur";
import type { DemandeAExaminer, EtatDemande, Reference } from "../../domaine/modele/Traiteur";
import { libelleReference, momentLisible } from "../../domaine/regle/traiteur";

interface Proprietes {
  readonly siteId: string;
  readonly etats: readonly EtatDemande[];
  readonly page: number;
  readonly typesTraiteur: readonly Reference[];
  readonly demandeChoisie: string;
  readonly onPage: (page: number) => void;
  readonly onChoisir: (demande: DemandeAExaminer) => void;
}

function LigneDemande({ demande, typesTraiteur, estChoisie, onChoisir }: { readonly demande: DemandeAExaminer;
  readonly typesTraiteur: readonly Reference[]; readonly estChoisie: boolean; readonly onChoisir: (demande: DemandeAExaminer) => void }) {
  const { t, i18n } = useTranslation();
  const type = libelleReference(typesTraiteur, demande.typeTraiteurId, i18n.language);
  return (
    <tr aria-current={estChoisie ? "true" : undefined}>
      <td data-libelle={t("traiteur.examen.colonne.demande")}>
        {type}<br />{demande.demandeur ?? t("traiteur.examen.demandeurInconnu")}
      </td>
      <td data-libelle={t("traiteur.examen.colonne.date")}>{momentLisible(demande.date, demande.heure, i18n.language)}</td>
      <td data-libelle={t("traiteur.examen.colonne.personnes")}>{demande.personnes}</td>
      <td data-libelle={t("traiteur.examen.colonne.etat")}>{t(`traiteur.etat.${demande.etat}`)}</td>
      <td data-libelle={t("traiteur.examen.colonne.action")}>
        <button type="button" onClick={() => { onChoisir(demande); }}>
          {t("traiteur.examen.examiner", { type, personnes: demande.personnes })}
        </button>
      </td>
    </tr>
  );
}

/** Demandes du site dans l'onglet : demande et demandeur, date, personnes, état écrit ; « Examiner » ouvre le détail. */
export function TableauDemandes({ siteId, etats, page, typesTraiteur, demandeChoisie, onPage, onChoisir }: Proprietes) {
  const { t } = useTranslation();
  const demandes = useDemandesSite(siteId, etats, page);
  if (demandes.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (demandes.isError) return <AlerteErreur erreur={demandes.error} />;
  if (demandes.data.elements.length === 0) return <p>{t("traiteur.examen.aucune")}</p>;
  return (
    <>
      <table className="tableau-demandes">
        <caption>{t("traiteur.examen.legende")}</caption>
        <thead>
          <tr>
            <th scope="col">{t("traiteur.examen.colonne.demande")}</th>
            <th scope="col">{t("traiteur.examen.colonne.date")}</th>
            <th scope="col">{t("traiteur.examen.colonne.personnes")}</th>
            <th scope="col">{t("traiteur.examen.colonne.etat")}</th>
            <th scope="col">{t("traiteur.examen.colonne.action")}</th>
          </tr>
        </thead>
        <tbody>
          {demandes.data.elements.map((demande) => (
            <LigneDemande key={demande.id} demande={demande} typesTraiteur={typesTraiteur} estChoisie={demande.id === demandeChoisie}
              onChoisir={onChoisir} />
          ))}
        </tbody>
      </table>
      <Pagination page={demandes.data.page} totalPages={demandes.data.totalPages} onChanger={onPage} />
    </>
  );
}
