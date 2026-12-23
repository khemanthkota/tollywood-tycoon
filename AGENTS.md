# Cinema Empire development rules

These rules are mandatory for Cinema Empire development in this repository.

- Commit and push every completed feature to GitHub immediately.
- During long tasks, commit and push incremental checkpoints every 15–30 minutes where practical.
- Never leave substantial development work exclusively in the cloud workspace.
- Push all source changes before generating an APK.
- Include the corresponding GitHub commit SHA in every APK filename.
- Maintain `DEVELOPMENT_STATUS.md` with completed features, pending tasks, known bugs, and test results.
- Keep changes on dedicated development branches.
- Run automated validation and report any failures.
- Never merge into `main` or publish without the repository owner's explicit approval.
- When approaching usage limits, prioritize committing and pushing existing source over starting additional features.
- Complete and verify the pre-integration gates in `DEVELOPMENT_STATUS.md` before integrating Cinema Empire into the main app.
- Read `HANDOFF.md` before starting work. Update it before stopping, so the next person or AI tool does not repeat finished work.
