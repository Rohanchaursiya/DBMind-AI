import { describe, expect, it } from "vitest";
import {
  connectionFormSchema,
  emptyMongo,
  newConnectionDefaults,
  toConnectionInput,
} from "./connection-form";

const validPostgres = {
  ...newConnectionDefaults(),
  name: "Production DB",
  tags: " core, eu ,, ",
  settings: {
    type: "POSTGRESQL" as const,
    host: "db",
    port: "5433",
    databaseName: "shop",
    username: "reader",
    password: "pw",
    tls: true,
  },
};

describe("connection form", () => {
  it("requires the secret only when adding", () => {
    const withoutSecret = { ...validPostgres, settings: { ...validPostgres.settings, password: "" } };

    expect(connectionFormSchema("create").safeParse(withoutSecret).success).toBe(false);
    expect(connectionFormSchema("edit").safeParse(withoutSecret).success).toBe(true);
  });

  it("builds the API body, splitting tags and coercing the port", () => {
    const values = connectionFormSchema("create").parse(validPostgres);

    expect(toConnectionInput(values)).toEqual({
      name: "Production DB",
      environment: "PRODUCTION",
      tags: ["core", "eu"],
      settings: {
        type: "POSTGRESQL",
        host: "db",
        port: 5433,
        databaseName: "shop",
        username: "reader",
        tls: true,
        password: "pw",
      },
    });
  });

  it("leaves an empty secret out so the server keeps the current one", () => {
    const values = connectionFormSchema("edit").parse({
      ...validPostgres,
      settings: { ...validPostgres.settings, password: "" },
    });

    expect(toConnectionInput(values).settings).not.toHaveProperty("password");
  });

  it("checks the shape of MongoDB connection strings", () => {
    const mongo = {
      ...validPostgres,
      settings: { ...emptyMongo(), connectionString: "https://x", databaseName: "events" },
    };

    expect(connectionFormSchema("create").safeParse(mongo).success).toBe(false);
  });
});
