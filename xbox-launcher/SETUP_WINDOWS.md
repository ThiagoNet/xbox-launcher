# Xbox Launcher - Guía de instalación y compilación en Windows

## Opción A: Compilar localmente (recomendado si tienes buenos conocimientos)

### 1. Instalar Java 17 (Eclipse Temurin)
```powershell
# Con winget (Windows 10/11)
winget install EclipseAdoptium.Temurin.17.JDK

# O con Chocolatey
choco install temurin17jdk

# O con Scoop
scoop install temurin17-jdk
```
Verifica: `java -version` → debe mostrar `17.x.x`

### 2. Instalar Android SDK (Command Line Tools)
```powershell
# Crear directorio
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
New-Item -ItemType Directory -Force $env:ANDROID_HOME | Out-Null

# Descargar command line tools
$url = "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip"
Invoke-WebRequest -Uri $url -OutFile "$env:TEMP\cmdtools.zip"
Expand-Archive -Path "$env:TEMP\cmdtools.zip" -DestinationPath "$env:ANDROID_HOME\cmdline-tools" -Force
Rename-Item "$env:ANDROID_HOME\cmdline-tools\cmdline-tools" "$env:ANDROID_HOME\cmdline-tools\latest" -Force

# Agregar al PATH
$env:PATH += ";$env:ANDROID_HOME\cmdline-tools\latest\bin;$env:ANDROID_HOME\platform-tools"

# Instalar platform-tools, platforms y build-tools
sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"
```

### 3. Compilar el launcher
```powershell
cd C:\platform-tools-latest-windows\platform-tools\xbox-launcher
.\build.ps1
```
El APK estará en `out\xbox-launcher.apk`

### 4. Instalar en tu TV TCL
```powershell
# Ya estás conectado: adb connect 192.168.100.7
adb install -r out\xbox-launcher.apk
```

### 5. Configurar como launcher predeterminado
En la TV: `Ajustes` → `Apps` → `Apps predeterminadas` → `App de inicio` → Selecciona **Xbox Launcher**

---

## Opción B: GitHub Actions (sin instalar nada localmente)

### 1. Crear repositorio en GitHub
1. Ve a https://github.com/new
2. Nombre: `xbox-launcher` (o el que quieras)
3. Público o Privado
4. **NO** inicialices con README/license/gitignore

### 2. Subir el código
```powershell
cd C:\platform-tools-latest-windows\platform-tools\xbox-launcher
git init
git add .
git commit -m "Initial Xbox Launcher"
git branch -M main
git remote add origin https://github.com/TU_USUARIO/xbox-launcher.git
git push -u origin main
```

### 3. Ejecutar el build
1. Ve a tu repo en GitHub → pestaña **Actions**
2. Selecciona **Build Xbox Launcher APK** → **Run workflow** → **Run workflow**
3. Espera ~3-5 minutos
4. En **Artifacts** (abajo a la derecha) descarga `xbox-launcher-apk.zip`
5. Descomprime y obtienes `xbox-launcher.apk`

### 4. Instalar en la TV
```powershell
adb install -r xbox-launcher.apk
```

---

## Opción C: Build directo en la nube (GitHub Codespaces)

1. En tu repo → **Code** → **Codespaces** → **Create codespace on main**
2. Espera a que cargue VS Code en el navegador
3. Terminal: `cd xbox-launcher && ./build.sh`
4. Descarga el APK del panel **Explorer** (archivo `out/xbox-launcher.apk`)

---

## Personalizar tus apps

Edita `apps.txt` antes de compilar:
```text
# Tus paquetes favoritos, uno por línea
com.netflix.ninja
com.disney.disneyplus
com.xbox.xboxapp
# etc.
```

O pásalos al instalar:
```powershell
adb shell am start -n com.xbox.launcher/.MainActivity --es apps "com.netflix.ninja,com.disney.disneyplus,com.xbox.xboxapp"
```

---

## Solución de problemas

| Problema | Solución |
|----------|----------|
| `java: not found` | Reinicia PowerShell tras instalar Java, o configura `JAVA_HOME` |
| `sdkmanager: not found` | Agrega `$env:ANDROID_HOME\cmdline-tools\latest\bin` al PATH |
| `aapt2: not found` | Ejecuta `sdkmanager "build-tools;34.0.0"` |
| `INSTALL_FAILED_ALREADY_EXISTS` | Usa `adb install -r` (reemplaza) |
| La TV no deja cambiar launcher | `Ajustes` → `Apps` → `Apps predeterminadas` → `App de inicio` |
| TCL: Home abre launcher antiguo | Mantén pulsado **Back** 2 seg → abre Google TV → ve a Ajustes y cámbialo |

---

## Estructura del proyecto
```
xbox-launcher/
├── AndroidManifest.xml
├── apps.txt                 # Tus apps por defecto
├── build.ps1                # Build script Windows
├── build.sh                 # Build script Linux/macOS/Git Bash
├── SETUP_WINDOWS.md         # Este archivo
├── .github/workflows/build.yml  # GitHub Actions
├── res/
│   ├── drawable/            # Iconos, banner, wallpapers
│   └── drawable-anydpi-v26/ # Adaptive icon
└── src/com/xbox/launcher/
    ├── MainActivity.java    # Launcher principal (estilo Xbox)
    ├── LineIcon.java        # Iconos vectoriales (verde Xbox)
    └── Strings.java         # Textos ES/EN/FR/DE/IT/PT
```

---

## Características del launcher

- 🎮 **Estilo Xbox Series X**: Fondo verde/negro, acentos `#107C10`
- 🏠 **Hero tile**: App destacada grande (16:9) arriba
- 📚 **Filas horizontales**: "Recientes", "Juegos", "Apps", "Entradas HDMI"
- ⌚ **Reloj + fecha** arriba izquierda
- 📶 **Red** (Wi-Fi/Ethernet) + accesos directos (Bluetooth, Sonido, Imagen) arriba derecha
- 🎮 **HDMI**: Renombra entradas (TV, PlayStation, Xbox, Switch, PC, etc.)
- 🖼️ **Wallpapers**: 8 degradados estilo Xbox (cambia en Ajustes → Wallpaper)
- 🌐 **Multi-idioma**: ES, EN, FR, DE, IT, PT (automático según TV)
- 🔧 **Gestión con mando**: Mantén OK para mover, reemplazar, quitar, desinstalar