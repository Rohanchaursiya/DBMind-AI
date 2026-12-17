import { z } from "zod";
import type { Connection, ConnectionInput } from "../api/connections";
import { ENVIRONMENTS } from "./labels";

// Mirrors ConnectionInput in the API contract. The secret is required when adding a connection;
// when editing, leaving it empty keeps the stored one.

const postgres = z.object({
  type: z.literal("POSTGRESQL"),
  host: z.string().trim().min(1, "Enter the host.").max(255),
  port: z.coerce
    .number<string | number>()
    .int("Enter a whole number.")
    .min(1)
    .max(65535, "Use a port up to 65535."),
  databaseName: z.string().trim().min(1, "Enter the database name.").max(63),
  username: z.string().trim().min(1, "Enter the username.").max(63),
  password: z.string().max(1024),
  tls: z.boolean(),
});

const mongo = z.object({
  type: z.literal("MONGODB"),
  connectionString: z
    .string()
    .trim()
    .max(4096)
    .refine((value) => value === "" || /^mongodb(\+srv)?:\/\/.+/.test(value), {
      error: "Use a mongodb:// or mongodb+srv:// connection string.",
    }),
  databaseName: z.string().trim().min(1, "Enter the database to inspect.").max(63),
});

export function connectionFormSchema(mode: "create" | "edit") {
  return z
    .object({
      name: z.string().trim().min(1, "Enter a name.").max(100, "Use at most 100 characters."),
      environment: z.enum(ENVIRONMENTS),
      tags: z.string().max(400),
      settings: z.discriminatedUnion("type", [postgres, mongo]),
    })
    .superRefine((values, context) => {
      if (mode !== "create") return;
      const { settings } = values;
      if (settings.type === "POSTGRESQL" && settings.password === "") {
        context.addIssue({ code: "custom", path: ["settings", "password"], message: "Enter the password." });
      }
      if (settings.type === "MONGODB" && settings.connectionString === "") {
        context.addIssue({
          code: "custom",
          path: ["settings", "connectionString"],
          message: "Enter the connection string.",
        });
      }
    });
}

export type ConnectionFormInput = z.input<ReturnType<typeof connectionFormSchema>>;
export type ConnectionFormValues = z.output<ReturnType<typeof connectionFormSchema>>;

export const emptyPostgres = (): ConnectionFormInput["settings"] => ({
  type: "POSTGRESQL",
  host: "",
  port: 5432,
  databaseName: "",
  username: "",
  password: "",
  tls: true,
});

export const emptyMongo = (): ConnectionFormInput["settings"] => ({
  type: "MONGODB",
  connectionString: "",
  databaseName: "",
});

export const newConnectionDefaults = (): ConnectionFormInput => ({
  name: "",
  environment: "PRODUCTION",
  tags: "",
  settings: emptyPostgres(),
});

/** Form values for editing: secrets are never sent to the browser, so they start empty. */
export function editDefaults(connection: Connection): ConnectionFormInput {
  const settings: ConnectionFormInput["settings"] =
    connection.type === "POSTGRESQL"
      ? {
          type: "POSTGRESQL",
          host: connection.endpoint.hosts?.replace(/:\d+$/, "") ?? "",
          port: Number(/:(\d+)$/.exec(connection.endpoint.hosts ?? "")?.[1] ?? 5432),
          databaseName: connection.endpoint.databaseName,
          username: connection.endpoint.username ?? "",
          password: "",
          tls: connection.endpoint.tls,
        }
      : { type: "MONGODB", connectionString: "", databaseName: connection.endpoint.databaseName };
  return {
    name: connection.name,
    environment: connection.environment,
    tags: connection.tags.join(", "),
    settings,
  };
}

/** Form values to the API body; empty secrets are left out so the server keeps the stored one. */
export function toConnectionInput(values: ConnectionFormValues): ConnectionInput {
  const tags = values.tags
    .split(",")
    .map((tag) => tag.trim())
    .filter(Boolean);
  const { settings } = values;
  return {
    name: values.name,
    environment: values.environment,
    tags,
    settings:
      settings.type === "POSTGRESQL"
        ? {
            type: "POSTGRESQL",
            host: settings.host,
            port: settings.port,
            databaseName: settings.databaseName,
            username: settings.username,
            tls: settings.tls,
            ...(settings.password ? { password: settings.password } : {}),
          }
        : {
            type: "MONGODB",
            databaseName: settings.databaseName,
            ...(settings.connectionString ? { connectionString: settings.connectionString } : {}),
          },
  };
}
