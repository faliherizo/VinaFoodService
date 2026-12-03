import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import type { NotificationEnvoi } from "../../domaine/modele/Notification";
import { violations } from "../../../test/accessibilite";
import { NotificationMemoire } from "../../../test/NotificationMemoire";
import { rendreRoute } from "../../../test/rendu";

const envoi = (rang: number): NotificationEnvoi => ({ id: `n-${String(rang)}`, type: rang === 21 ? "MESSAGE_EN_EXCEPTION" : "ALERTE_PORTEUR",
  destinataire: `vinafood${String(rang)}@exemple.ca`, statut: rang === 21 ? "ECHEC" : "ENVOYEE", tentatives: 1,
  motif: rang === 21 ? "canal-non-configure" : null, preparee: "2026-11-12T14:00:00Z" });

function memoire(): NotificationMemoire {
  const notifications = new NotificationMemoire();
  notifications.designes = { ALERTE_PORTEUR: ["garde@exemple.ca", "vinafood@exemple.ca"] };
  notifications.notifications = Array.from({ length: 21 }, (_valeur, indice) => envoi(21 - indice));
  return notifications;
}

describe("PageNotifications", () => {
  it("affiche les destinataires par type et la boîte d'envoi paginée", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/notifications", { notification: memoire() });
    const boite = await screen.findByRole("table", { name: "Notifications, de la plus récente à la plus ancienne" }, { timeout: 5000 });

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(within(boite).queryByRole("cell", { name: "Canal courriel non configuré" })).not.toBeInTheDocument();
    expect(await screen.findByRole("cell", { name: "vinafood1@exemple.ca" })).toBeInTheDocument();
    expect(screen.getByLabelText("Nouvelle alerte clinique")).toHaveValue("garde@exemple.ca\nvinafood@exemple.ca");
    expect(screen.getByLabelText("Message d'interface en exception")).toHaveValue("");
    expect(await violations(container)).toEqual([]);
  });

  it("montre le statut et le motif d'un échec", async () => {
    // Act
    rendreRoute("/administration/notifications", { notification: memoire() });

    // Assert
    const ligne = await screen.findByRole("row", { name: /vinafood21@exemple\.ca/ }, { timeout: 5000 });
    expect(within(ligne).getByRole("cell", { name: "Échec" })).toBeInTheDocument();
    expect(within(ligne).getByRole("cell", { name: "Canal courriel non configuré" })).toBeInTheDocument();
    expect(within(ligne).getByRole("cell", { name: "Message d'interface en exception" })).toBeInTheDocument();
    expect(screen.getByRole("row", { name: /vinafood20@exemple\.ca/ })).toHaveTextContent("—");
  });

  it("enregistre les adresses saisies une par ligne ou séparées par des virgules", async () => {
    // Arrange
    const notifications = memoire();
    const utilisateur = userEvent.setup();
    rendreRoute("/administration/notifications", { notification: notifications });
    const champ = await screen.findByLabelText("Message d'interface en exception", {}, { timeout: 5000 });
    await utilisateur.type(champ, " hl7@exemple.ca ,pilote@exemple.ca{enter}{enter}");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les destinataires" }));

    // Assert
    expect(await screen.findByText("Destinataires enregistrés.")).toBeInTheDocument();
    expect(notifications.designes).toEqual({ ALERTE_PORTEUR: ["garde@exemple.ca", "vinafood@exemple.ca"],
      MESSAGE_EN_EXCEPTION: ["hl7@exemple.ca", "pilote@exemple.ca"] });
  });

  it("signale sous le champ une adresse invalide", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendreRoute("/administration/notifications", { notification: memoire() });
    await utilisateur.type(await screen.findByLabelText("Nouvelle alerte clinique", {}, { timeout: 5000 }), "{enter}pas-une-adresse");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer les destinataires" }));

    // Assert
    expect(await screen.findByText("Saisissez des adresses courriel valides, une par ligne (ex. nom@domaine.ca).")).toBeInTheDocument();
    expect(screen.getByLabelText("Nouvelle alerte clinique")).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByLabelText("Message d'interface en exception")).toHaveAttribute("aria-invalid", "false");
    expect(await violations(container)).toEqual([]);
  });

  it("annonce une boîte d'envoi vide", async () => {
    // Act
    rendreRoute("/administration/notifications", { notification: new NotificationMemoire() });

    // Assert
    expect(await screen.findByText("Aucune notification préparée.", {}, { timeout: 5000 })).toBeInTheDocument();
  });

  it("annonce un refus de lecture", async () => {
    // Arrange
    const notifications = new NotificationMemoire();
    notifications.estRefuse = true;

    // Act
    rendreRoute("/administration/notifications", { notification: notifications });

    // Assert
    expect(await screen.findAllByText("Vous n'avez pas la permission pour cette action.", {}, { timeout: 5000 })).toHaveLength(2);
  });
});
