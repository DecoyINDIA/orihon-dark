# Localization handoff

The build currently presents English UI and catalogue text. All user-visible app,
runtime, reminder and share-card strings use Android resources. Each of the
seven additional launch languages has a 191-entry ledger. Each has 185 drafts,
six strings awaiting translation and zero native-reviewed entries. The APK
currently includes English: `locales_config.xml` currently declares English only.

The mandated launch languages are English, Hindi, Spanish, Brazilian Portuguese,
German, French, Japanese and Indonesian. Resource migration and draft completion
do not establish language quality. Native review, visual review and RTL device
exercises remain incomplete.

The Inline clock is now first in the clock layout chooser. The source proposal
was refreshed for that change. The independent checkout passed the eight
localization tests, and the release validator still rejected the unreviewed
launch locale material. [Independent verification](evidence/cutout-independent-verification.md)

## Prepared materials

- `tools/i18n/ui_resource_proposal.json` records source snapshots and the English
  resource inventory, including strings outside the Compose UI directory.
  Static labels and interpolated sentences have been migrated to resource
  lookups; dynamic text uses positional arguments or plurals.
- `tools/i18n/dynamic_resources.json` owns the manually authored UI strings and
  plurals for Edition years, slider values, welcome, setup and family
  labels and opened-page counts.
- The English resources under `app/src/main/res/values/` cover screens,
  notifications, wallpaper capabilities and all share-card
  labels and captions. Brand and font identifiers are marked non-translatable
  where appropriate. Internal exception messages, paths and format identifiers
  are not product translations.
- `tools/i18n/drafts/{locale}.json` contains a translation ledger for each of the
  seven additional locales. Each has 191 entries including individual plural
  forms. Updated copy awaits translation where the English source changed.
  Reviewer and review-date fields remain null and `publishable` remains false.
- `tools/i18n/seed_drafts.json` stores the small draft glossary. It is a starting
  point for an editor, not a language-quality endorsement.
- `tools/i18n/english_review.json` records the required English UI and catalogue
  review evidence, including hashes of the reviewed English resources and actual
  production-window catalogue text. English native review is also pending;
  generated hashes do not establish approval.

No draft language file is included in Android's locale resource directories.
Do not add languages to a device language picker merely because a draft exists.
The extractor alone does not change Kotlin. The migration used `apply_static.py`
and explicit positional/plural changes; runtime and sharing code now also uses
Android resource lookups. Catalogue names and notes use the separate reviewed
loader described below.

## Refresh the proposal

```sh
python tools/i18n/extract_ui.py --write-base
python tools/i18n/apply_static.py
python tools/i18n/validate.py
python -m unittest discover -s tools/i18n -p 'test_*.py'
```

The extractor skips comments, distinguishes nested interpolation from a plain
string, preserves Unicode, escapes Android apostrophes and XML, and never modifies
Kotlin files. Re-running it preserves previous translations whose source text is
unchanged. It also keeps generated resource keys already referenced by the UI.
Do not treat its text classification as an Android compiler or a semantic AST.
Review the proposal before applying replacements. `apply_static.py` is a dry run
unless `--apply` is given. It validates every source hash and literal span before
editing any file, supports only a single top-level composable per file, and
rejects stale source snapshots instead of guessing at positions.

The migrated screens capture `LocalContext.current.resources` at composable
entry and use `uiResources.getString(...)` in rendering and callbacks. This keeps
resource lookups valid inside click handlers and coroutines. `stringResource`
is also suitable within a composable expression, but not inside a plain callback.
Use `context.getString(...)` for non-Compose platform classes.
Give dynamic text explicit positional arguments, such as `%1$d`, and use plurals
for counts where required. Keep manually authored dynamic resources or plurals
in `dynamic_resources.json`; the generator includes them without inferring their
argument semantics. The ledger validator rejects changed positional placeholders.

## Native review and packaging

An editor reviews each translation against the quiet, factual brand voice, tests
the actual screen and records `status: reviewed`, `native_reviewer` and
`reviewed_on`. A translation must not be marked reviewed because a model produced
it. Preserve Orihon and font names; translate the surrounding UI. Review
"Year Book", "fold", "Edition" and "The Year" as product terminology, not a series
of unrelated dictionary substitutions.

After review, create Android locale resource directories (for example,
`values-hi`, `values-es`, `values-b+pt+BR`, `values-de`, `values-fr`, `values-ja` and
`values-b+id`). Generate an Android locale configuration only for languages that
are actually packaged and reviewed. Always retain English as the fallback.

## Catalogue names and field notes

The reviewed catalogue loader is implemented. Canonical identity remains in
`Fold`: the number, catalogue ID, English name, family and hemisphere dates do not
change with language. Visible copy uses `FoldContent.displayName` and `note`.
The original primary-source URL remains attached to the translated note.

Preparation templates and the schema live under `content/localization/`. They
cover all 366 Edition 2028 identities and the 31 proposed Prelude identities;
their translation and approval fields remain empty. These files are not shipped
as translated content. Actual reviewed files belong at
`content/production/catalogue_locales/<locale>.json`, with runtime asset paths
`catalogue_locales/<locale>.json` in the install-time pack.

A translated name and note are accepted together only with complete native-review
evidence and an exact match to the installed English identity, note and source
URL. A note must contain **fewer than 120 Unicode code points**. A translation
cannot supply a fact where the English baseline has no sourced note. Missing,
malformed, unreviewed or stale translations retain the English display text.
The loader refreshes its cached maps when configured locales or the local date
change, and keeps Prelude and Edition editorial revisions separate.

See [Reviewed catalogue display text](CATALOGUE_LOCALIZATION.md) for the complete
schema, acceptance rules, locale selection and source-revision contract. Native
editors must still review every shipped name and note against its source and
actual screen. Template generation is not that review.

## Release validation

```sh
python tools/i18n/validate.py --release
```

The release gate checks the actual package inputs and review evidence:

- Packaged locale XML must contain the required strings and plurals and match the
  reviewed ledger text, including positional arguments and preserved newlines.
- The manifest must reference the locale configuration, and declared languages
  must match the required, reviewed resources that are actually packaged.
- English UI review must match the current resource hashes recorded in
  `tools/i18n/english_review.json`. English catalogue review must match the actual
  production-window catalogue hashes, so changing the reviewed text invalidates
  older evidence.
- Each shipped Edition or Prelude fold must have the required reviewed catalogue
  translations. Rows must satisfy strict types, canonical identity, exact English
  note/source matching, review evidence and the under-120 note limit. A top-level
  ledger flag cannot substitute for those rows.

The gate currently fails because native reviews, reviewed catalogue text and
additional packaged languages are still absent. The draft ledgers are
complete preparation material. Passing the non-release validator confirms
structural consistency, not native quality, visual acceptance or release approval.

## Device review

Check all four main screens, welcome, setup, permissions, errors and sharing.
Test at 200% font size, narrow portrait, landscape, and RTL pseudo-locales. Names
must wrap without hiding actions. Clock numerals should follow the selected locale
unless Latin numerals are requested. Check 12-hour period labels and date lengths.
Verify that TalkBack reads the fold name and sourced field note once, in the
correct order. Re-capture store screenshots separately for each advertised
language after the UI and artwork pass their release gates.
