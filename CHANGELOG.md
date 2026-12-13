# Changelog

## Sin publicar / Unreleased

- Se añade el actualizador encadenado para Community Scripts (`scripts/update-cronmaster-with-native.sh`), el wrapper `scripts/update_cronmaster` y `scripts/probe-native.cjs`, con autodesacople desde la UI mediante `systemd-run`.
- Los mensajes de los scripts se muestran en inglés por defecto y en español según `CM_LANG`, `LC_ALL`, `LC_MESSAGES` o `LANG`. Incluye `preparar-gradle.sh`.
- Documentación bilingüe de actualización y del cronjob opcional; bloques de shell de los documentos `_EN` traducidos.
- Se elimina `README_EN.md`, un duplicado desactualizado de `README.md`.
- No se ha validado una compilación ni un despliegue reales del actualizador.

- Added the chained updater for Community Scripts (`scripts/update-cronmaster-with-native.sh`), the `scripts/update_cronmaster` wrapper and `scripts/probe-native.cjs`, with self-detaching from the UI through `systemd-run`.
- Script messages are English by default and Spanish according to `CM_LANG`, `LC_ALL`, `LC_MESSAGES` or `LANG`. Includes `preparar-gradle.sh`.
- Bilingual update documentation and optional cronjob guide; shell blocks in the `_EN` documents translated.
- Removed `README_EN.md`, an outdated duplicate of `README.md`.
- No real build or deployment of the updater has been validated.

## 1.0.0 — 2026-10-26

- Cambio de versión de la app de 0.2.0 a 1.0.0.
- Incremento de versionCode de 2 a 3.
- Actualización de la versión visible en README; sin cambios funcionales adicionales en este commit.

## Base 0.2.0

Importación del cliente Kotlin/Compose del generador aportado: sesión cifrada, restauración, iconos, health y terminal. Adaptador del servidor con corrección de CronDate mediante toDate(). Documentación de ambas modalidades y actualización, y workflow de tests/APK.

La versión Android no es la versión de Cronmaster. Este registro no implica que exista un tag, release ni APK compilado correctamente.
