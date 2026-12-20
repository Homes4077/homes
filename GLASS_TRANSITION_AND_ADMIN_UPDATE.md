# Homes UI and inbox update

## Signature glass-shatter navigation
- Added a shared transition module loaded by the application shell on every public page.
- Same-origin link navigation uses a brief fractured-glass shard break/reassembly effect.
- Direct URL loads and browser back/forward remain native; external links, downloads, hash links, modified clicks, and form submissions are not intercepted.
- The effect is disabled when `prefers-reduced-motion: reduce` is enabled.

## Administration and inbox
- Includes the role-gated administration page and its API/UI modules.
- Login destination is role-aware: ADMIN -> `/admin.html`, LANDLORD/AGENT -> `/my-listings.html`, HOUSE_HUNTER -> `/`.
- Inbox cards include the other participant's identity/contact/role and property context, with an optional WhatsApp click-to-chat link. The user must press Send in WhatsApp; automatic delivery is not enabled.

## Validation
- All frontend JavaScript files passed `node --check` under Node.js 22.16.0.
- Both input archives were ZIP-integrity checked before editing; the output archive is integrity checked after packaging.
- Maven package was attempted, but the wrapper could not download Maven 3.10.1 from Maven Central in this environment. A full Java build and live database/browser checks remain to be run on the Windows development machine.
