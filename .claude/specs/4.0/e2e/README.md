# Guiones de extremo a extremo

Un fichero por fase (`F0.md` … `F10.md`), escrito por el orquestador al cerrar la fase (skill `/a4-dev` §2) con lo
que pide el «Cierre» de `tasks/F<n>.md`. Formato:

```
# e2e F<n>
Preparación: API local (`02-api-client.md` §6), emulador, `.claude/tools/gw :app:installDebug`,
`.claude/tools/emu.py launch --clear` (deja la app en español), `.claude/tools/dev-login.sh`.
| Paso | Comando (`.claude/tools/emu.py …`) | Esperado |
|---|---|---|
Al final: `emu.py crash` (últimos 900 s) sin nada.
```

Reglas (`00-decisions.md` §3.2 y §3.3): nada contra PRE/PRO; el `PUT` de la subida no sale del móvil (S3 falso con
`DEV_HOOKS`, A25); contra el API local (que usa el bucket real) no se suben ni cambian fotos, no se borran HITs
publicados, no se cancelan pendientes ni se borra la cuenta; no se tocan Google/Apple ni se envía «Crear cuenta».
Los guiones se acumulan: el de F10 los recorre todos.
