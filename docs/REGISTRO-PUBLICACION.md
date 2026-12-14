# Registro de publicación — Sistema_EN

## Objetivo

Documentar los comandos y los requisitos necesarios para ejecutar un release del proyecto **Sistema_EN**, desde el clonado del repositorio hasta la publicación en npm (vía `jdeploy publish`) y la sincronización de recursos en jdeploy.com (vía `jdeploy upload-resources`).

## Comandos de release

```bash
git tag -a v1.2.6 -m "Botones de detalles, borrado diferido y mejoras de cotizaciones"
git push origin v1.2.6
cd Sistema_en && jdeploy publish
# Si el icono no se sincronizó (fallo de propagación de npm):
jdeploy upload-resources
```

---

## Requisitos previos

### Para `git tag -a v1.2.6 -m "..."`

- Git instalado.
- Estar en la rama correcta: `main`.
- Los cambios ya commiteados (el tag se crea sobre el commit actual).

### Para `git push origin v1.2.6`

- Repositorio remoto configurado:
  `origin → https://github.com/ares-linux/Sistema_EN.git`
- Credenciales de GitHub válidas (SSH o Personal Access Token).

### Para `jdeploy publish`

- **Node.js + npm** instalados.
- **Java 17** (`javaVersion: 17` en el `package.json`).
- **jDeploy CLI** instalado globalmente:
  ```bash
  sudo npm install -g jdeploy
  ```
- **JAR compilado** en `dist/Sistema_en.jar` (build con Ant o desde NetBeans).
- **`credentials.json`** ubicado en `Sistema_en/` (raíz del proyecto, NO en `dist/`).
- **Autenticación npm** válida para publicar en `registry.npmjs.org`:
  - Passkey / security key (WebAuthn), o
  - Token granular con *bypass 2FA* (temporal), o
  - Trusted Publishing (OIDC) desde GitHub Actions.
  - Nota: npm ya no permite configurar 2FA con apps TOTP; usa passkey/security key.
- **`package.json` sin cambios después del build**: el `icon.png` debe coincidir con el hash registrado en `jdeploy/publish/package.json`.

### Para `jdeploy upload-resources`

- No requiere credenciales de npm ni OTP.
- Requiere `icon.png`, `jdeploy/publish/package.json` y que la versión ya exista en npm.
- Sirve para reintentar solo la sincronización del icono/versión con jdeploy.com.

---

## Flujo completo desde clonar el repositorio

```bash
# 1. Clonar
git clone https://github.com/ares-linux/Sistema_EN.git
cd Sistema_EN/Sistema_en

# 2. Compilar (genera dist/Sistema_en.jar)
ant -f Sistema_en/build.xml -Dlibs.CopyLibs.classpath=<ruta>/org-netbeans-modules-java-j2seproject-copylibstask.jar jar

# 3. Verificar credentials.json en Sistema_en/ (no en dist/)

# 4. Actualizar versión en package.json

# 5. Commit + tag + push
git add .
git commit -m "..."
git tag -a vX.Y.Z -m "..."
git push origin vX.Y.Z

# 6. Publicar
sudo npm install -g jdeploy
cd Sistema_en && jdeploy publish

# 7. Si el icono no se sincronizó con jdeploy.com:
jdeploy upload-resources

# 8. Validar (opcional, sin publicar)
jdeploy package
```

> npm ahora escanea el paquete antes de publicarlo. Es normal ver
> `Your package is being processed...` y un `202 Accepted`; la versión
> tarda unos minutos (típicamente ~5) en aparecer en `npm view`.
> Si `jdeploy publish` falla al subir el icono porque "la versión no se
> encontró en npm", espera a que npm propague y ejecuta `jdeploy upload-resources`.

---

## Puntos clave del release

- El workflow de GitHub (`.github/workflows/release.yml`) solo compila y valida el build (`ant` + `jdeploy package`); **no publica** en npm.
- La publicación en npm se hace **manualmente** con `jdeploy publish`.
- No se debe re-publicar una versión que ya exista en npm (error 403: *"You cannot publish over the previously published versions"*).
- `credentials.json` debe estar en `Sistema_en/` (lo toma el `package.json` con `files → dir: "."`), y **no** debe incluirse en el bundle los archivos generados por usuario (`base_de_datos.properties`, `tokens/`).
- El icono se referencia con `"icon": "icon.png"` (raíz del paquete) y el JAR con `"jar": "dist/Sistema_en.jar"`.
- npm puede responder `202 Accepted` y tardar en propagar la versión; no reintentar `jdeploy publish` (daría 403).
- `jdeploy upload-resources` sincroniza solo el icono/versión con jdeploy.com, sin volver a publicar en npm.

---

## Estado del release actual (v1.2.6)

- Tag creado y pusheado: `v1.2.6`.
- Paquete publicado en npm: `sistema-en@1.2.6` (`latest`).
- Versiones 1.2.3–1.2.5 no se publicaron; se pasó directamente a 1.2.6.
- Bundle generado correctamente (incluye `jdeploy-bundle/credentials.json` y `icon.png`).
- Icono y versión sincronizados en jdeploy.com con `jdeploy upload-resources`.
- Workflow “Verificar build (tags)” completado en verde.

---

## Próximos pasos sugeridos

- Verificar la actualización real de una instalación 1.2.2 → 1.2.6 (splash y “Acerca de”).
- Ejecutar `npm pkg fix` si el `package.json` tiene errores normalizados por npm.
- Configurar **Trusted Publishing (OIDC)** para que el tag publique automáticamente sin OTP.
- Mantener el flujo: tag → push → workflow valida → `jdeploy publish` → `jdeploy upload-resources` si hace falta.
