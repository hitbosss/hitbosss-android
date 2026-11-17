---
name: add-string
description: Añade textos de usuario localizados (es + en) de la 4.0 en el fichero de su área y los usa sin hardcodear. Uso: /add-string clave
disable-model-invocation: true
---

Texto: $ARGUMENTS

Regla base: **cero texto de usuario hardcodeado**. Todo `Text(...)`, label, placeholder, `contentDescription`,
título de notificación o texto de compartir va por recurso, en **los dos** idiomas.

1. **¿Ya existe?** `grep -rn '>texto<' app/src/main/res/values/` y reutiliza si significa lo mismo (p. ej.
   `common_cancel`). No dupliques.
2. **Fichero del área** (A13): `app/src/main/res/values/strings_<área>.xml` (español) y
   `app/src/main/res/values-en/strings_<área>.xml` (inglés), misma clave, prefijo de área (`ranking_`, `upload_`,
   `profile_`, `metrics_`, `settings_`, `auth_`, `ds_`). **Excepción**: errores (`err_*`) y comunes (`common_*`) van en
   `values/strings.xml` y `values-en/strings.xml` (los lee `hitbosss-api/scripts/gen-error-reference.js`). Si el fichero no existe, créalo con la
   cabecera `<?xml version="1.0" encoding="utf-8"?><resources>…</resources>`.
3. **Español = literal del Figma** (de `text.md` del PDF, que da el texto real sin las mayúsculas del estilo). No
   lo «mejores» ni lo cambies.
4. **Inglés**: tradúcelo tú, natural y corto, con la terminología de la app (Hit, HitPoints, Powerlifting…). Si el
   texto existía en la 3.x (`values-en/strings.xml` o el `Localizable.xcstrings` de iOS), reutiliza ese inglés.
   Lista las claves nuevas en tu informe: van a «Inglés por revisar» de STATUS (puerta GA-COPY).
5. **Formato**: `%1$s`/`%1$d` idénticos en los dos; plurales con `<plurals>` (`{n} competidores`); escapar `'` → `\'`
   y `&` → `&amp;`; puntos suspensivos `…`.
6. **Uso**: `stringResource(R.string.<clave>)` / `pluralStringResource(...)` en Compose; `context.getString(...)`
   fuera de Compose (notificaciones, worker, ViewModel con `@ApplicationContext`). No llamar a `stringResource`
   dentro de `.map {}`: resuelve antes.
7. **Verifica**: `grep -nE 'Text\("[^"]' <fichero>` no da nada en la pantalla que tocas.
