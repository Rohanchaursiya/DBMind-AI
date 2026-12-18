export type StepId = "connect" | "test" | "discover" | "explore";

export type SetupState = {
  hasConnection: boolean;
  connected: boolean;
  discovered: boolean;
  explored: boolean;
};

export type Step = { id: StepId; title: string; description: string; done: boolean };

/** The setup steps, in order, from what the workspace already has. */
export function setupSteps(state: SetupState): Step[] {
  return [
    {
      id: "connect",
      title: "Connect a database",
      description: "PostgreSQL or MongoDB, with a read-only account.",
      done: state.hasConnection,
    },
    {
      id: "test",
      title: "Test the connection",
      description: "Check access and see what DBMind can read.",
      done: state.connected,
    },
    {
      id: "discover",
      title: "Discover its structure",
      description: "Runs automatically after connecting; takes seconds.",
      done: state.discovered,
    },
    {
      id: "explore",
      title: "Explore the schema",
      description: "The ER diagram, relationships and change history.",
      done: state.explored,
    },
  ];
}
