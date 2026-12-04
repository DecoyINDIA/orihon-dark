# Reviewed catalogue display text

Catalogue identity and editorial translations are separate. `Fold` always retains
the canonical number, `No. NNN` ID, English name, family and hemisphere dates.
`FoldContent.displayName` is the presentation name; `FoldContent.note` is the
presentation field note. `noteSource` always retains the original English
editorial source URL. Artwork selection, ownership, calendar mapping and Shuffle
never use a translated name as an identifier.

The candidate artwork batch leaves the 366-entry Edition and 31-date Prelude
translation scopes intact. Fold 060 still needs its two studies, and the
separately exported Prelude candidates still need approval. Use the reviewed
production window to determine which names and notes must ship.
[Content production](CONTENT.md) · [Localization handoff](LOCALIZATION.md)

## Asset contract

Actual reviewed files belong in:

```text
content/production/catalogue_locales/hi.json
content/production/catalogue_locales/es.json
content/production/catalogue_locales/pt-BR.json
content/production/catalogue_locales/de.json
content/production/catalogue_locales/fr.json
content/production/catalogue_locales/ja.json
content/production/catalogue_locales/id.json
```

The install-time pack already stages `content/production` unchanged, so runtime
paths are `catalogue_locales/<locale>.json`. Production-art debug preflight uses
that same directory. Ordinary reference APKs keep their English content. No
runtime download, account or network lookup is added.

`content/localization/catalogue.schema.json` defines the format. The unapproved
templates in `content/localization/templates/` contain all 366 Edition 2028 rows
and the 31 proposed Prelude rows. Translation and review fields are empty. These
templates are not staged into either the production pack or reference assets.
They are preparation material, not native-review evidence.

Each file has `schema_version: 1`, its exact BCP-47 `locale`, and an `entries`
array. Each row contains:

| Field | Meaning |
|---|---|
| `edition` | `2028` for the main Edition; `2027` for the separately authored Prelude |
| `fold_no`, `fold_id`, `family` | Exact canonical identity; no translated identifiers |
| `source_name` | Exact canonical English fold name |
| `source_field_note` | Exact English note this translation was reviewed against |
| `field_note_source` | Exact original English source URL; translation does not create a new source |
| `name`, `field_note` | Translated display text, initially `null` |
| `status` | `missing`, `draft`, or `reviewed` |
| `native_reviewer` | Identified native reviewer, initially `null` |
| `reviewed_on` | Review date as `YYYY-MM-DD`, initially `null` |

Edition 2028 English baselines come from `content/catalogue.json`. Prelude English
notes and URLs come from `content/production/prelude-2027/manifest.json`, while its
number, ID, name and family must still match the canonical catalogue. A shared
fold number does not make the two editorial revisions interchangeable.

## Runtime acceptance and fallback

The loader applies a name and note together only when the row is `reviewed`, the
reviewer is nonblank, the review date is valid and not in the future, and both
translations are nonblank. The translated note must have fewer than 120 Unicode code
points. The English baseline must itself have a nonblank note and HTTPS source.
Every source identity field, the exact English note and the source URL must match
the installed baseline. Editing the English source invalidates an older review;
the translation must be reviewed again against the new source text.

Missing files, malformed files, unsupported schema versions, mismatched locale
tags and duplicate `(edition, fold_no)` rows fall back to English. Missing,
unreviewed or stale rows fall back individually. No inferred translation is
displayed, and a translated note cannot supply a new fact for a missing English
note.

JSON types are strict: schema version, Edition and fold number must be integer
values, and textual fields must be strings (or explicit `null` only where the
schema permits it). Fractional numbers and numeric strings are never coerced into
identities. A malformed row causes the whole document to fall back to English.

The loader reads Android's configuration locale list on access. It recognizes
the seven specified launch languages; Portuguese uses the specified Brazilian
variant, and Indonesian accepts the Android legacy language alias. An explicit
English preference wins over lower-priority locales. Unsupported language tags
are skipped, with English as the final fallback. Display maps are cached and
rebuilt when the configuration locales or local date change. Locale changes
therefore do not require reconstructing the application-wide repository, and a
wallpaper configuration refresh obtains the new display text.

## Review and release

Use `displayName` for visible UI and share captions, and retain `fold.name` for
canonical validation and asset provenance. A reviewer must check names and notes
against the actual screen and the same source URL. Updating a template is not an
approval. The release localization validator must require actual packaged locale
resources and valid reviewed catalogue rows for each shipped Edition/Prelude
window; a ledger flag alone cannot establish that content is translated.

The focused JVM test sources cover accepted display copy, missing/unreviewed
fallback, stale source/URL rejection, duplicate and wrong-locale rejection,
configuration-cache invalidation, and Prelude/Edition isolation. Synthetic test
reviewer labels and text are not production translations.
