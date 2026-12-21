import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { CANAL_AVIS, PilotageMemoire, type DonneesPilotage } from "../../../test/PilotageMemoire";
import { rendreRoute } from "../../../test/rendu";

const AVEC_ADRESSE = { ...CANAL_AVIS, adresse: "chef@exemple-fictif.example" };

function rendre(donnees: DonneesPilotage = {}, langue?: string) {
  const pilotage = new PilotageMemoire({ canalAvis: AVEC_ADRESSE, ...donnees });
  return { ...rendreRoute("/alertes", { pilotage, ...(langue === undefined ? {} : { langue }) }), pilotage };
}

async function section() {
  return screen.findByRole("region", { name: "Avis par courriel" });
}

describe("PageAlertes — canal courriel de mes avis (VF-59)", () => {
  it("propose le consentement explicite, case décochée, finalité liée à la case, sans violation", async () => {
    // Act
    const { container } = rendre();

    // Assert
    const canal = await section();
    expect(await within(canal).findByText("Adresse de votre compte : chef@exemple-fictif.example")).toBeInTheDocument();
    expect(within(canal).getByText(/^Au plus 4 courriels par période de 24 heures/u)).toBeInTheDocument();
    const consentement = within(canal).getByRole("checkbox", { name: /Je consens à recevoir ce résumé/u });
    expect(consentement).not.toBeChecked();
    expect(consentement).toHaveAccessibleDescription(/^Finalité : vous aviser/u);
    expect(within(canal).getByLabelText("Langue du courriel")).toHaveValue("fr-CA");
    expect(await violations(container)).toEqual([]);
  });

  it("refuse d'activer sans consentement coché, et le dit sous la case", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage, container } = rendre();
    const canal = await section();

    // Act
    await utilisateur.click(await within(canal).findByRole("button", { name: "Recevoir mes avis par courriel" }));

    // Assert
    const consentement = within(canal).getByRole("checkbox", { name: /Je consens/u });
    expect(consentement).toHaveAttribute("aria-invalid", "true");
    expect(consentement).toHaveAccessibleDescription(/Cochez la case de consentement pour recevoir vos avis par courriel\.$/u);
    expect(pilotage.choixCanal).toEqual([]);
    expect(await violations(container)).toEqual([]);
  });

  it("active le courriel dans la langue choisie puis retire le consentement d'un geste", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { pilotage, container } = rendre();
    const canal = await section();
    await utilisateur.click(await within(canal).findByRole("checkbox", { name: /Je consens/u }));
    await utilisateur.selectOptions(within(canal).getByLabelText("Langue du courriel"), "en-CA");

    // Act
    await utilisateur.click(within(canal).getByRole("button", { name: "Recevoir mes avis par courriel" }));

    // Assert
    expect(await within(canal).findByText("Consentement enregistré : vous recevrez le résumé par courriel.")).toBeInTheDocument();
    expect(await within(canal).findByText(/^Vous recevez un résumé par courriel en anglais/u)).toBeInTheDocument();
    expect(pilotage.choixCanal).toEqual([{ courriel: true, consentement: true, langue: "en-CA" }]);
    expect(await violations(container)).toEqual([]);
    await utilisateur.click(within(canal).getByRole("button", { name: "Retirer mon consentement" }));
    expect(await within(canal).findByText("Consentement retiré : vous ne recevrez plus de courriel.")).toBeInTheDocument();
    expect(await within(canal).findByText(/^Dernier retrait de votre consentement/u)).toBeInTheDocument();
    expect(pilotage.choixCanal.at(-1)).toEqual({ courriel: false, consentement: false, langue: "en-CA" });
  });

  it("dit qu'un compte sans adresse garde ses avis dans l'application", async () => {
    // Act
    rendre({ canalAvis: CANAL_AVIS });

    // Assert
    const canal = await section();
    expect(await within(canal).findByText(/^Votre compte n'a pas d'adresse courriel/u)).toBeInTheDocument();
    expect(within(canal).queryByRole("checkbox")).toBeNull();
  });

  it("annonce le refus de l'API", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre({ refusCanal: new ErreurApi(422, "pilotage.avis.courriel.adresse-inconnue") });
    const canal = await section();
    await utilisateur.click(await within(canal).findByRole("checkbox", { name: /Je consens/u }));

    // Act
    await utilisateur.click(within(canal).getByRole("button", { name: "Recevoir mes avis par courriel" }));

    // Assert
    expect(await within(canal).findByRole("alert")).toHaveTextContent(/n'a pas d'adresse courriel connue/u);
  });

  it("propose l'anglais par défaut à une interface anglaise", async () => {
    // Act
    rendre({}, "en-CA");

    // Assert
    const canal = await screen.findByRole("region", { name: "Notices by email" });
    expect(await within(canal).findByLabelText("Email language")).toHaveValue("en-CA");
  });
});
