# Copilot instructions

## Frontend

The frontend is a React 19 and Vite 8 single-page application in `frontend/`.
For relevant frontend work, use the matching workspace skill from `.agents/skills/`:

- `react-vite-best-practices` for Vite configuration, build, assets, environment settings, and code splitting.
- `vercel-react-best-practices` for React performance and rendering work; apply only its client-side guidance, not Next.js- or server-specific rules.
- `vercel-composition-patterns` for component API, composition, and state-ownership changes.
- `webapp-testing` for browser-based testing and UI verification.

Load only the skill or skills relevant to the task. Their `SKILL.md` files and referenced resources are the source of detailed guidance; do not copy their contents into these instructions.

Preserve the existing React + Vite architecture and frontend/backend contract. Do not change API endpoints or database behavior as part of frontend work unless explicitly requested.

VS Code's workspace setting `chat.agentSkillsLocations` must include `{ ".agents/skills": true }` for Copilot in VS Code to discover these skills without moving or copying them. The setting is present in this workspace's ignored `.vscode/settings.json`; configure it in the local workspace settings on other checkouts. Other Copilot clients do not inherit this VS Code setting.
