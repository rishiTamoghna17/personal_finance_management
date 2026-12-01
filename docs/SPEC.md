# Master specification

This file is the source of truth. Change it only when the owner says "change the spec", and log the change in DECISIONS.md.

## Goal
Automatically track every bank account, credit card and loan, show net worth, support goals (EMIs, emergency fund, investments), and advise the owner so net worth grows.

## Owner and setup
- Backend developer: Python, Django, Celery, PostgreSQL, Redis, Docker.
- All accounts and assets are in India, in INR. Timezone Asia/Kolkata.
- Banks: HDFC, SBI, ICICI, HSBC, AXIS (confirm the number and type of accounts at each).
- Credit cards: AXIS, ICICI.
- Loan: bike loan for a Meteor 350. Record it as planned until it is disbursed.
- Investments: [to be confirmed].
- Hosting: Oracle Cloud Always Free, or a home machine.
- LLM: deferred until M4. Provider must be pluggable (Gemini or Groq free tier, or local Ollama on a home machine).

## Data sources (the only ones allowed)
Bank and card SMS, email alerts, password-protected statement PDFs, CSV exports, CAMS/KFintech and NSDL/CDSL consolidated account statements (CAS), the CIBIL or Experian report PDF, and credit-card figures the owner manually transcribes from their own MobiKwik app.
Handle Indian formats: UPI references and VPAs, IMPS, NEFT, NACH, card last-4, lakh/crore grouping.

MobiKwik is an owner-entered reference source only: no MobiKwik credentials, account linking, API integration, scraping, or automated fetch. The owner may record the card's current outstanding, statement/remaining due, minimum due, due date, available limit, and total limit as shown in MobiKwik. Store each value with its card identity (masked last four where available), source, and owner-supplied as-of date/time; show it as a dated snapshot that may become stale. These snapshots are informational and do not create, edit, or reconcile Firefly transactions, account balances, or net worth. My Finance remains read-only for payments, transfers, and mandates; never submit a payment through MobiKwik or another bill-payment provider.

## Repos
| Use | Repo | How |
| --- | --- | --- |
| Ledger, budgets, piggy-bank goals, rules, reports, REST API | https://github.com/firefly-iii/firefly-iii | Run as-is in Docker |
| CSV statement import | https://github.com/firefly-iii/data-importer | Stable release only |
| LLM categorisation | https://github.com/ejagombar/FireflyIII-AI-Categorizer | Internal Docker network only; it has no built-in authentication |
| Indian SMS formats, SMS-plus-email dedup ideas | https://github.com/pritam-ravani/pckt | Reference only (GPL-3.0) |
| Bank SMS profile design | https://github.com/harshsingh-io/indian-bank-sms-parser | Reference only |

## Architecture
- Docker Compose: Firefly III, PostgreSQL, Redis, bridge, Celery worker, reverse proxy with HTTPS.
- PostgreSQL holds two separate databases with separate credentials: one for Firefly, one for the bridge.
- bridge: a Django REST service with a versioned, token-authenticated API (/api/v1/...).
  - POST /ingest/sms and /ingest/email. Order is fixed: OTP filter in memory, discard matches, then store the raw message, parse with per-bank profiles, reconcile, post to Firefly.
  - Celery tasks: Gmail alert polling, statement PDF unlock and reconciliation, CAS and credit-report parsing, monthly net worth snapshot.
  - LLM fallback only for messages the profiles cannot parse. Mask account numbers and names before sending.
- Bank and card parsing lives in per-bank profile files, not one large parser.
- Advisor: built into the bridge as a versioned, token-authenticated API (chat, weekly digest, alerts), used by the Phase 2 app's chat screen. Weekly digest (spend vs last month, top categories, upcoming EMIs and card due dates, goal progress, net worth change), alerts, and chat answered through function calls over ledger summaries, never raw data. No Telegram. Until the app exists, a temporary local test chat page (127.0.0.1 only) is used to try it.
- Feedback learning for unparsed messages: the owner can label a reviewed SMS/email as transaction alert, promotion, card bill payment, failed payment, refund/reversal, due reminder or other. Store the label against the existing encrypted raw message; do not create a plaintext duplicate. `POST /api/v1/review/<id>/feedback` accepts a label for an unknown-sender or unparsed review and permits correction of an existing label. The response records the label; transaction-like labels leave or return the item to open review, without reprocessing or posting it. Explicit non-transaction labels may close it with a recorded owner-classification reason. Labels and a small set of same-sender examples may guide only later local Ollama fallback classification; examples are masked for names, account/card digits, VPAs, references, dates and amounts before prompt use. Existing bank profiles remain first. Feedback never authorizes ledger posting or supplies transaction facts. OTP filtering remains before storage and this flow. Owner-labeled category decisions remain in the existing Firefly category/rule flow. No model-weight training or paid training service is included.

## Data rules
- Integer paise in the bridge, decimal strings to Firefly, never floats.
- Reconciliation: match by UPI, IMPS or NEFT reference first, then account + amount + time window, then a fallback fingerprint. Ambiguous matches go to manual review.
- Transfers between own accounts and card bill payments are not expenses.
- A parsed card-payment message whose card account is missing or unresolved gets an owner-facing account-selection action. Offer only eligible Firefly card accounts, validate the selected account server-side, and pass the original parsed message through normal reconciliation. Never infer the source bank/wallet; if the funding-side transaction is unavailable, keep the entry pending/unpaired for review rather than post a deposit or invent a transfer.
- Distinct bank notices for one card payment may attach to one ledger entry only when existing reconciliation evidence agrees (same selected account, amount, direction and time window, with no conflicting references). Preserve both source messages. Different references remain distinct; ambiguous cases stay in review. If a source-account side arrives after the settle window, pair it with an awaiting-partner card payment and resume normal posting; do not leave a stale unpaired item open. Reprocessing the same message must remain idempotent.
- Every transaction links to its raw source message. Keep an ingestion audit trail.
- Balances are marked confirmed, calculated or stale.
- Net worth = assets minus liabilities. No invented valuations.

## Security rules
- No OTP, PIN, CVV or password is stored, logged or put in a Celery argument.
- Do not log full bank messages or account numbers.
- Secrets only in .env. Statement passwords encrypted with a key kept outside the database. Decrypted PDFs deleted after processing.
- HTTPS, token authentication, rate limits and request-size limits on the bridge.
- Backups stored outside the VM.

## Phase 1 milestones (backend)
- M1. Docker Compose stack up, Firefly configured for INR, bridge with health and accounts endpoints, accounts, cards and loan created.
- M2. SMS ingestion: OTP filter, bank profiles, reconciliation, tests with anonymised samples.
- M3. Gmail alert polling and statement PDF reconciliation.
- M4. AI categoriser wired in, plus the LLM fallback parser.
- M5. Goals, EMI schedule, net worth snapshots, CAS and credit-report import.
- M6. Advisor API: chat, weekly digest and alerts (for the Phase 2 app), plus a temporary local test chat page.
- M7. Deployment guide, backups, HTTPS.
Until Phase 2, SMS arrives from an Android SMS-forwarder app posting to /ingest/sms.

## Phase 2 (Android APK)
- Sideloaded personal Kotlin Android APK using Jetpack Compose, not a Play Store app.
- Reads bank SMS on the device, drops OTPs on the device, sends the rest to the bridge. Queues offline and retries.
- Screens: dashboard, transactions, goals, net worth, chat (the advisor). Digest and alerts arrive as phone notifications. Biometric lock.
- The app's recent transaction screen uses an authenticated, read-only `GET /api/v1/transactions?start=YYYY-MM-DD&end=YYYY-MM-DD&page=1&limit=50` bridge route backed by Firefly's transaction list. Return one structured row per Firefly transaction split: group and split IDs, date and original transaction timestamp (`occurred_at`), transaction type, description, payee, category, source/destination account names, INR currency, and positive integer `amount_paise`; transaction type carries direction. Show the time in the app's local timezone when the timestamp includes an offset. Paginate, cap `limit` at 50, and omit non-INR rows. Never return SMS/email body text. This route must not expose transaction writes, transfers or payment actions.
- Kotlin is the owner's approved framework (2026-11-20).
- The review screen can submit the feedback labels above and show whether the item remains open. Labels are corrections for classification, not approval to create a Firefly transaction.
- Each open message-review item may send one private, generic phone notification with an opaque review ID; tapping opens and highlights that exact message card. Keep message text, sender, account/card suffixes, payee and amounts out of message-review lock-screen notifications.
- For unparsed known-sender messages, local fallback may extract checked transaction fields and prefill the review form. Show those fields as a proposal, allow correction, and require the owner's explicit “Review and save” action before the existing duplicate/reconciliation flow can create or attach a ledger entry. Never ask the owner to retype fields already verified from the message. Missing or failed checks remain editable manual review; no model-only posting.
- Keep transaction-detail fields collapsed when no checked proposal is ready. Show an explicit manual-entry action only after a transaction-like message label/hint; non-transaction labels need only type review unless the owner corrects that label.
- Keep the original SMS/email body collapsed behind “Show original bank message” so the review card's purpose and actions are visible first. The message-type picker must open adjacent to its button and explain that a label trains future classification only; it does not save a transaction.

## Tests required
- Category push notification taps open Review and land on the matching question using an opaque review ID. After owner-approved spec change (2026-11-21), notification text may show payer/payee and amount; it must not include message bodies, account/card numbers, balances or other transaction data.
- Categorization prompts include posted uncategorized withdrawals and deposits after the settle delay; exclude transfers and valuation entries. Counterparty suggestions and persistent Firefly rules are scoped by direction (destination/payee for withdrawals, source/payer for deposits).
- Unit tests for every bank profile, using anonymised samples.
- Duplicate ingestion across SMS, email, CSV and PDF.
- Transfers, refunds, reversals and card bill payments.
- Rounding and money conversion.
