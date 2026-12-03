import { useState } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useCataloguesTenant, useFormulaires, usePublierFormulaire } from "../../application/cas-utilisation/useFormulaires";
import type { Formulaire } from "../../domaine/modele/Formulaire";
import { ModaleBrouillon, ModaleFormulaire } from "../modale/ModaleFormulaire";

function Ligne({ formulaire, onRediger }: { readonly formulaire: Formulaire; readonly onRediger: (formulaire: Formulaire) => void }) {
  const { t, i18n } = useTranslation();
  const publication = usePublierFormulaire();
  const derniere = formulaire.versions.at(-1);
  const estBrouillon = derniere !== undefined && (derniere.publiePar ?? null) === null;
  return (
    <tr>
      <th scope="row">{`${formulaire.code} — ${libelleTraduit(formulaire.libelles, i18n.language, formulaire.code)}`}</th>
      <td>{t(estBrouillon ? "configuration.formulaire.brouillon" : "configuration.formulaire.publiee", { version: derniere?.numero ?? 0 })}</td>
      <td>
        <div className="actions">
          <button type="button" onClick={() => { onRediger(formulaire); }}>{t("configuration.formulaire.rediger", { code: formulaire.code })}</button>
          {estBrouillon && <button type="button" onClick={() => { publication.mutate(formulaire.id); }}>
            {t("configuration.formulaire.publier", { code: formulaire.code })}</button>}
        </div>
        {publication.isError && <AlerteErreur erreur={publication.error} />}
      </td>
    </tr>
  );
}

function TableauFormulaires({ formulaires, onRediger }: { readonly formulaires: readonly Formulaire[]; readonly onRediger: (f: Formulaire) => void }) {
  const { t } = useTranslation();
  return (
    <table>
      <caption>{t("configuration.formulaire.liste")}</caption>
      <thead><tr><th scope="col">{t("configuration.formulaire.formulaire")}</th><th scope="col">{t("configuration.formulaire.etat")}</th>
        <th scope="col">{t("configuration.formulaire.actions")}</th></tr></thead>
      <tbody>{formulaires.map((formulaire) => <Ligne key={formulaire.id} formulaire={formulaire} onRediger={onRediger} />)}</tbody>
    </table>
  );
}

function ListeFormulaires({ onRediger }: { readonly onRediger: (formulaire: Formulaire) => void }) {
  const { t } = useTranslation();
  const formulaires = useFormulaires();
  if (formulaires.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (formulaires.isError) return <AlerteErreur erreur={formulaires.error} />;
  if (formulaires.data.length === 0) return <p>{t("configuration.formulaire.aucun")}</p>;
  return <TableauFormulaires formulaires={formulaires.data} onRediger={onRediger} />;
}

/** Formulaires d'événement du tenant (MT-06 b, UI-28) : définition, versions, publication par une autre personne. */
export function PageFormulaires() {
  const { t } = useTranslation();
  const catalogues = useCataloguesTenant().data ?? [];
  const [modale, setModale] = useState<Formulaire | "nouveau" | null>(null);
  return (
    <main>
      <h1>{t("configuration.formulaire.titre")}</h1>
      <p>{t("configuration.formulaire.explication")}</p>
      <div className="actions"><button type="button" onClick={() => { setModale("nouveau"); }}>{t("configuration.formulaire.nouveau")}</button></div>
      <ListeFormulaires onRediger={setModale} />
      {modale === "nouveau" && <ModaleFormulaire catalogues={catalogues} onFermer={() => { setModale(null); }} />}
      {modale !== null && modale !== "nouveau" && <ModaleBrouillon catalogues={catalogues} formulaire={modale} onFermer={() => { setModale(null); }} />}
    </main>
  );
}
