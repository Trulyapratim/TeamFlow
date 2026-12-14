# TeamFlow React workspace

Run `npm ci` and `npm run dev` from this directory. Open the URL Vite prints.
Use `npm test` for demo data tests and `npm run build` for a production build.

## Try the local workflow

1. Sign in as Administrator (admin@example.com, password demo).
2. In Allocations, choose Maya Chen and Customer Portal. Review and confirm.
3. Check Assignments, then sign out and choose Employee (maya@example.com, password demo).
4. Customer Portal now appears under My projects. Reload the page to reset everything.

Use fictional passwords only. Sign-in is a UI simulation. It provides no security.
All records and temporary passwords live only in memory. There is no HTTP client,
backend proxy, session cookie handling, or persistent storage.

## Where to start your integration

- src/main.jsx contains routing, forms, directories, assignments and role views.
- src/demo.js holds sample data and operations. Directory and allocation screens
  await local functions. Sign-in, accounts and profile views currently read local
  state synchronously. When connecting them, add loading and error states.
- src/styles.css and src/tokens.css define the visual system.
- Refer to ../docs/project/BACKEND_MILESTONES.md when you are ready to connect Spring.

The admin Dashboard shows current staffing. Completed projects remain in assignment
history but do not count toward open places or current employee coverage. Use the
administrator menu to view the profile, change the demo password or sign out.
Dashboard and profile components live in src/Overview.jsx.
