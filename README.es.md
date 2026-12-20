<div align="center">

[English](README.md) · **Español** · [日本語](README.ja.md)

<img src="docs/images/banner.png" alt="MochiSU: root basado en el kernel para Android. Mochi, Hoshi y Kitsune, las mascotas." width="100%">

### 🍡 Root basado en el kernel para Android, con cara amable 🍡

[![Licencia](https://img.shields.io/badge/Licencia-GPL%20v3-8ecae6?style=for-the-badge)](LICENSE)
[![Estado](https://img.shields.io/badge/Estado-verificado%20en%203%20teléfonos-b5ead7?style=for-the-badge)](#-estado-qué-está-y-qué-no-está-verificado)

</div>

---

## 🐾 Conoce a la familia

<table>
<tr>
<td align="center" width="33%">
<img src="docs/images/mochi.png" alt="Mochi, una gata color crema con un broche de sakura" width="180"><br>
<b>Mochi</b><br>
<sub>MochiSU, para <b>cualquier teléfono</b>.<br>Está contenta cuando el root funciona y dormida cuando aún no está instalado.</sub>
</td>
<td align="center" width="33%">
<img src="docs/images/hoshi.png" alt="Hoshi, una gata lavanda con un collar de estrella" width="180"><br>
<b>Hoshi</b> (星, "estrella")<br>
<sub>MochiSU Hoshi, para <b>teléfonos Samsung</b>.<br>La hermana lavanda de Mochi: el mismo código, más la capa Samsung.</sub>
</td>
<td align="center" width="33%">
<img src="docs/images/kitsune.png" alt="Kitsune, una zorra con cinta ninja" width="180"><br>
<b>Kitsune</b><br>
<sub>MochiSU Kitsune, la <b>edición SuSFS</b>.<br>Añade una tarjeta de estado de SuSFS a la pantalla de inicio.</sub>
</td>
</tr>
</table>

<p align="center"><sub>La hoja con todos los estados (<a href="docs/images/mascots.png">docs/images/mascots.png</a>) es <b>arte conceptual</b>. La app dibuja a las tres por su cuenta y hoy muestra cuatro ánimos: contenta, dormida, preocupada y enamorada. La chispa de "root concedido" y la cara de "confundida" solo existen en la hoja.</sub></p>

## 🧭 ¿Qué app necesito?

| | **MochiSU** | **MochiSU Hoshi** | **MochiSU Kitsune** |
|---|---|---|---|
| Para | cualquier teléfono Android | teléfonos Samsung | cualquier teléfono, cuando quieres SuSFS a la vista |
| Mascota | Mochi | Hoshi | Kitsune |
| ID de la app | `app.mochisu` | `app.mochisu.hoshi` | `app.mochisu.kitsune` |
| Workflow | [`build-mochisu.yml`](.github/workflows/build-mochisu.yml) | [`build-hoshi.yml`](.github/workflows/build-hoshi.yml) | [`build-kitsune.yml`](.github/workflows/build-kitsune.yml) |
| Rama | `main` | `hoshi` | `susfs` |

Las tres apps salen del **mismo código** y están firmadas con la **misma clave**, así que un kernel de MochiSU reconoce cualquiera. Hoshi añade el
perfil de compilación Samsung, la capa de compatibilidad Samsung (KDP / RKP / DEFEX, crédito: Ben2557) y su propio aspecto. Kitsune añade una tarjeta
de estado de SuSFS en la pantalla de inicio (SuSFS en sí se carga como módulo de guardia desde Ajustes, en todas las ediciones) y su propio aspecto.
Tener las ediciones separadas permite distinguir un problema que solo aparece en un Samsung de uno que aparece en todos.
Detalles: [docs/BRANCHES.md](docs/BRANCHES.md).

## 🖼️ Cómo se ve

> **Son maquetas, no capturas.** Redibujan el diseño real de la app con sus colores de paleta, su tipografía (Nunito) y sus textos en español, sobre datos inventados (apps con root y módulos falsos). No se capturaron de un teléfono ni de un emulador. Los contenedores se aproximan a partir de la paleta.

| | |
|---|---|
| **MochiSU** | [inicio en cuatro estados](docs/images/mockups/mochi_inicio.png) · [superusuario, módulos, ajustes](docs/images/mockups/mochi_pantallas.png) |
| **MochiSU Hoshi** | [inicio en cuatro estados](docs/images/mockups/hoshi_inicio.png) · [superusuario, módulos, ajustes](docs/images/mockups/hoshi_pantallas.png) |
| **MochiSU Kitsune** | [inicio en cuatro estados](docs/images/mockups/kitsune_inicio.png) · [superusuario, módulos, ajustes, SuSFS](docs/images/mockups/kitsune_pantallas.png) |

<p align="center"><img src="docs/images/mockups/mochi_inicio.png" alt="Maqueta de MochiSU: funcionando, no instalado, el kernel no responde y aviso" width="100%"></p>

## ✨ Qué ofrece

- 🔏 **Solo tu gestor recibe root.** El kernel confía en **una** clave de firma, fijada al compilar. El gestor original de KernelSU Next, o la compilación de cualquier otra persona, no puede apoderarse del root. La pantalla de inicio muestra si la app lleva esa clave.
- 🩺 **Un informe de diagnóstico que dice qué falla.** Un toque da un veredicto (¿funciona el enlace con el kernel?, ¿se encontró el kernel?, ¿se reconoce esta app?) más datos del teléfono, el kernel, el bootloader y la firma, para que un reporte se entienda sin adivinar.
- 🎨 **Hazla tuya.** Cinco paletas (**Sakura**, **Yoru**, **Sora**, **Matcha**, **Monet**), claro / oscuro / sistema / AMOLED, la tipografía redondeada Nunito y pétalos que caen. Hoshi empieza con la paleta nocturna.
- 🧩 **Todo lo de KernelSU Next.** Módulos y metamódulos, perfiles de root por app, WebUI, carga de SUSFS, registro de su, copia de seguridad y restauración.
- 📊 **Contadores que ruedan y un donut de módulos** en la pantalla de inicio (adaptados de FinaSU, mira [NOTICE.md](NOTICE.md)).
- 🌍 **English, Español y 日本語** en todas las pantallas, además de los idiomas heredados de KernelSU Next.

## 📥 Instalación

1. **Instala la app.** Descarga `MochiSU_*-release.apk` (cualquier teléfono) o `MochiSU_Hoshi_*-release.apk` (Samsung) desde la [página de Releases](https://github.com/Arkot-t/MochiSU/releases). No la `spoofed`, salvo que sepas que necesitas un nombre de paquete aleatorio.
2. **Averigua la versión de tu kernel** en *Ajustes → Acerca del teléfono → Información del software → Versión del kernel* (por ejemplo `5.15.x-android14` es el KMI `android14-5.15`).
3. **Instala la parte del kernel.** Elige la fila que corresponda a tu teléfono:

| Tu teléfono | Qué flashear | Cómo |
| --- | --- | --- |
| **GKI 5.10+** (la mayoría con Android 12+) | el LKM de tu KMI | En la app toca instalar, parchea tu `boot.img` (`init_boot.img` en Android 13+) y flashéalo. Hace falta el bootloader desbloqueado. |
| **Samsung con kernel GKI de fábrica** (series A / S) | normalmente un **kernel completo**, mira la nota de abajo | Ejecuta [`build-hoshi.yml`](.github/workflows/build-hoshi.yml) con el código fuente de tu kernel, reempaqueta tu propio `boot.img` y flashea el `.tar` con Odin (AP). Existe un LKM Samsung, pero es **experimental**. |
| **Samsung Exynos con kernel GKI** (visto en el Galaxy A14 5G, **preliminar**) | el LKM, parcheado en **las dos** imágenes: `init_boot.img` **y** `vendor_boot.img` | Instala la app **Hoshi**. En *Instalar → Seleccionar un archivo* parchea `init_boot.img`, luego parchea `vendor_boot.img` (la app parchea una imagen por ejecución) y flashea **las dos** imágenes parcheadas, que es lo que funcionó en ese teléfono. Nunca flashees un `vendor_boot` parcheado **sin** el `init_boot` parcheado. Mira la nota de Exynos de abajo. |
| **No GKI / antiguo** (4.4–5.4: Poco F1, OnePlus 6/8, kernels de LineageOS) | un kernel completo con el **driver legacy** | Ejecuta [`build-mochisu.yml`](.github/workflows/build-mochisu.yml) con tu repositorio de kernel, rama y defconfig. Compila el kernel, comprueba que los ganchos de root están de verdad dentro y te da un zip de AnyKernel3 para TWRP / OrangeFox, que antes copia tu partición boot. |
| **Samsung con kernel antiguo del fabricante** (4.14 / 4.19: S9, S10, S20, muchas serie A) | un kernel completo con las protecciones de Samsung desactivadas | Ejecuta [`build-hoshi.yml`](.github/workflows/build-hoshi.yml) y reempaqueta tu `boot.img` con `scripts/kernel-build/repack_boot.py`. |

Reinicia y abre la app: debe decir **Funcionando** y mostrar **Firma del gestor: Clave oficial de MochiSU ✓**. Guía completa: **[docs/KERNEL_BUILD.md](docs/KERNEL_BUILD.md)**.

> 💾 **Guarda una copia de tu imagen `boot` / `init_boot` original** y sabe cómo restaurarla (modo descarga de Odin, fastboot o recovery) *antes* de flashear nada. Un kernel equivocado puede dejar el teléfono en bucle de arranque, y un flasheo equivocado puede obligarte a borrar los datos.
>
> 📱 **Sobre Samsung y los módulos.** Las protecciones de Samsung (RKP / RDP) pueden impedir que un módulo se cargue en un kernel GKI de fábrica. En un Galaxy A06 (`android15-6.6.56`) cargar un módulo genérico terminó en bucle de arranque, y un usuario con el mismo modelo y kernel cuenta lo mismo en el [issue #3500 de KernelSU](https://github.com/tiann/KernelSU/issues/3500), donde el responsable dice que la única opción es compilar el código fuente del kernel con KernelSU integrado. Eso es lo que hizo MochiSU Hoshi: su kernel completo **arranca y da root en el A06** (mira la tabla de estado), y su módulo con variante Samsung también funciona cargado en RAM en un Galaxy A56. Samsung no es una causa perdida: solo pide trabajo extra, y para eso existe la edición Hoshi.
>
> 🔧 **Exynos: lo que funcionó en el Galaxy A14 5G (Exynos 1330).** El responsable consiguió root allí solo después de parchear **las dos** imágenes, `init_boot.img` y `vendor_boot.img`, con la app y flashear ambas; con solo una de las dos el teléfono arrancaba sin root. Es **un solo teléfono** y una conclusión del propio responsable, no una prueba controlada. Después se abrieron las imágenes originales de ese firmware (`A146MUBU8DYF4`): `/init` está solo en `init_boot` (los ramdisks de `vendor_boot` contienen archivos de firmware y los módulos del fabricante), así que `init_boot` es la imagen que hay que parchear, y un `vendor_boot` parcheado por sí solo no puede dar root (no cambia nada, o puede dejar el teléfono sin un init que arrancar y entrar en bucle de arranque). Por qué hacía falta además la segunda imagen **no se explica** con esa estructura; falta una prueba con solo `init_boot` parcheado ([detalles](docs/KERNEL_BUILD.md#samsung-exynos-what-worked-on-one-phone-and-what-its-stock-images-show)). Mientras tanto: parchea `init_boot`, flashea un `vendor_boot` parcheado solo **junto con él**, y guarda la copia original de **las dos** imágenes para poder devolver cada una.

## 🧪 Estado: qué está y qué no está verificado

Probado por el responsable, un dispositivo de cada tipo. "Verificado" significa que se vio funcionando en ese teléfono, no que se haya probado a gran escala. Las apps v0.2.0 de las tres ediciones se instalaron después en los teléfonos del responsable y funcionaron.

| Teléfono | Qué se probó | Resultado |
| --- | --- | --- |
| **Galaxy A06 4G** (`SM-A065M`, firmware `A065MUBUBCZD2`, `android15-6.6.56`) | Un **kernel completo** compilado en GitHub Actions con el código fuente que Samsung publica para ese modelo y la cadena de herramientas pública de AOSP (sin el paquete de herramientas propietario de Samsung), reempaquetado en el `boot.img` original y flasheado con Odin | Arranca a la primera, sin bucle de arranque ni errores de AVB/vbmeta. MochiSU Hoshi muestra **Funcionando** con `MochiSU release key ✓`, root real (`uid=0`), los módulos cargan y funcionan, y Wi-Fi, cámara y el resto del hardware se comportan con normalidad con los módulos originales del fabricante. Es persistente: es un kernel flasheado. |
| **Poco F1** (LineageOS 22.2, kernel 4.9) | Un **kernel completo** con el **driver legacy**, compilado en GitHub Actions y flasheado con una recovery personalizada | Arranca, MochiSU muestra **Funcionando** (`BUILT-IN (LEGACY)`), `adb shell su` da `uid=0` en el contexto `u:r:ksu:s0`. |
| **Galaxy A56** (`android15-6.6`) | El **módulo cargable con variante Samsung** (Hoshi) cargado en RAM, sin escribir nada en la partición de arranque | Funciona y los módulos se ejecutan; es temporal y desaparece al reiniciar. El módulo genérico (no Samsung) **reinició este teléfono**, así que en Samsung usa la compilación Hoshi. |
| **Galaxy A14 5G** (`SM-A146M`, Exynos 1330, Android 15 / One UI 7.0, firmware `A146MUBU8DYF4`, binario 8): **preliminar** | El **módulo cargable** (LKM, GKI 2) parcheado en la imagen de arranque con el propio parcheador de la app (**MochiSU Hoshi 0.2.1**, `35010-6`) y flasheado de la forma normal, es decir, escrito en el teléfono y no cargado en RAM | **MochiSU (Mochi)** 0.2.1: bucle de arranque. **Hoshi**, primer intento: arranca, sin root. **Hoshi**, segundo intento: arranca y la app muestra **Funcionando** ("el root está listo") con *LKM (GKI2)*, intercepción *Tracepoint* y *clave oficial de MochiSU ✓*; los contadores marcan 0 superusuarios y 0 módulos. Lo que el responsable encontró en este teléfono es que el root necesita **las dos** imágenes, `init_boot` y `vendor_boot`, parcheadas con la app y flasheadas, y que con solo una de ellas el teléfono arranca sin root; aquí no consta una prueba controlada (la misma compilación, una imagen frente a dos), así que **no está confirmado** que eso sea lo que separó los dos intentos con Hoshi. El kernel es `5.15.153-android13-3-31192385` (KMI `android13-5.15`), leído de los módulos del fabricante dentro del `vendor_boot` original, no del teléfono mismo; para ese KMI las dos apps incluyen el **mismo** módulo genérico, así que la diferencia entre Mochi y Hoshi en este teléfono no está en el módulo. El root para una app (`uid=0`), los módulos y la estabilidad **aún no se han comprobado**; se probarán en un dispositivo propio del responsable. |

| Aún sin verificar |
| --- |
| Qué hace SuSFS en cada teléfono (**MochiSU Kitsune**). La app se instaló y funcionó, pero el comportamiento de SuSFS depende del kernel y no se verificó. |
| Cualquier otro teléfono o ROM: otros modelos Samsung, otras marcas, otras versiones de kernel. |
| Si de verdad hace falta parchear **las dos**, `init_boot` y `vendor_boot`, en el Galaxy A14 5G (las imágenes originales muestran `/init` solo en `init_boot`, así que `init_boot` por sí sola debería bastar; esa prueba está pendiente), y si otros teléfonos Exynos se comportan igual. |
| Estabilidad durante días y semanas, impacto en batería y rendimiento. |
| Qué cambia de verdad la capa Samsung (KDP / RKP / DEFEX) en cada teléfono. Está compilada y los teléfonos arrancan, pero no se midió su efecto. |
| Ocultar el root a otras apps. **MochiSU no oculta el root**, y las apps detectoras lo siguen viendo. |
| Los scripts de compilación para Windows de la rama `server-build` (revisados a mano, nunca ejecutados en Windows). |
| Cómo se ve la interfaz en tu pantalla: las imágenes de arriba son maquetas, no capturas. |

## 💖 Créditos

MochiSU se apoya en estos proyectos y en las personas que los hacen. Qué se tomó exactamente, y qué se cambió, está en **[NOTICE.md](NOTICE.md)**.

| | Proyecto | Qué le debe MochiSU |
| :---: | --- | --- |
| 🧠 | **[KernelSU Next](https://github.com/KernelSU-Next/KernelSU-Next)** de [rifsxd](https://github.com/rifsxd), [fatalcoder524](https://github.com/fatalcoder524), [pershoot](https://github.com/pershoot), [maxsteeel](https://github.com/maxsteeel) y [todos los colaboradores](https://github.com/KernelSU-Next/KernelSU-Next/graphs/contributors) | Toda la base: driver del kernel, `ksud`, el sistema de módulos y el gestor. |
| 🌸 | **[BakaSU](https://github.com/Baka-SU/BakaSU)** del equipo [Baka-SU](https://github.com/Baka-SU) | La idea original de un fork con estilo anime (y el nombre de las primeras versiones de este proyecto). |
| 📱 | **[Ben2557 / android_kernel_samsung_sm8550_dm2q](https://github.com/Ben2557/android_kernel_samsung_sm8550_dm2q)** | La capa de compatibilidad Samsung KDP / RKP / DEFEX. Los archivos no traen autor, así que no conocemos a quien los escribió; si eres tú, dínoslo y te daremos el crédito. |
| 🎛️ | **[FinaSU](https://github.com/LyraVoid/FinaSU)** de LyraVoid | Los contadores que ruedan y el donut de módulos de la pantalla de inicio. |
| 🔎 | **SukiSU Nova**, **diabl0w/KernelSU** | Leídos como referencia (ocultación, compatibilidad Samsung en tiempo de ejecución); no se tomó código. |
| 🧱 | **[KernelSU](https://github.com/tiann/KernelSU)** de [tiann](https://github.com/tiann) | Donde todo empezó. |

El movimiento de la app sigue las [skills de diseño e ingeniería](https://github.com/emilkowalski/skills) de Emil Kowalski (curvas ease-out, movimiento solo con propósito).

---

<details>
<summary><b>🛠️ Para quien mantiene el proyecto: firma, compilación y workflows</b></summary>

### Antes de lanzar nada
Todos los workflows son **manuales** (`workflow_dispatch`) a propósito, y es posible que Actions esté limitado a una ejecución a la vez. Lee [docs/CI_MANUAL.md](docs/CI_MANUAL.md).

### Firma
1. `kernel/Kbuild` fija el tamaño del certificado y su SHA-256 (`KSU_NEXT_MANAGER_SIZE` / `KSU_NEXT_MANAGER_HASH`).
2. El kernel comprueba la firma v2 de cada APK candidato y da el rol de gestor solo a una coincidencia.
3. La app lee el mismo hash al compilar y lo muestra en la pantalla de inicio.

El certificado de la clave de lanzamiento mide **1278 bytes** (RSA-4096). Las variantes de KernelSU limitan el certificado a 1024 bytes en el kernel, así que MochiSU subió el límite a 8192 y una guarda de compilación (`scripts/kernel-build/check_signature_limits.py`) falla si el certificado fijado llegara a superarlo.

Secretos del workflow de lanzamiento, en **Settings → Secrets and variables → Actions**:

| Secreto | Valor |
| --- | --- |
| `KEYSTORE` | el archivo `.jks` en base64 |
| `KEYSTORE_PASSWORD` | contraseña del keystore |
| `KEY_ALIAS` | alias de la clave |
| `KEY_PASSWORD` | contraseña de la clave |

**Nunca subas el `.jks` ni sus contraseñas, ni siquiera a un repositorio privado, y guarda una copia: perder la clave significa que la app no se podrá actualizar nunca más.**

### Compilar las apps en local
```sh
cd manager
./gradlew assembleMochiRelease assembleHoshiRelease \
  -PKEYSTORE_FILE=/ruta/clave.jks -PKEYSTORE_PASSWORD=... -PKEY_ALIAS=... -PKEY_PASSWORD=...
```
El número de versión está en el archivo `VERSION` de la raíz; la app, `ksud` y el driver del kernel lo muestran, y el workflow de release comprueba que la etiqueta coincida. La app enlaza a `https://github.com/Arkot-t/MochiSU` como código fuente y su actualizador lee los releases de este repositorio. Para un fork usa `-PMOCHISU_REPO=owner/repo`; `-PBAKASU_UPDATE_REPO=` (vacío) desactiva el actualizador.

### Mascotas
El arte se genera con [`tools/make_mascots.py`](tools/make_mascots.py). Las versiones dentro de la app son código de Compose Canvas en `BakaMascot.kt` y dibujos vectoriales en `manager/app/src/hoshi/res/drawable`.

</details>

## 📜 Licencia

- Kernel: **GPL-2.0** ([kernel/LICENSE](kernel/LICENSE)). Gestor y espacio de usuario: **GPL-3.0** ([LICENSE](LICENSE)).
- Tipografía [Nunito](https://github.com/googlefonts/nunito): SIL Open Font License 1.1 ([docs/licenses/Nunito-OFL.txt](docs/licenses/Nunito-OFL.txt)).
- Mochi, Hoshi, Kitsune, los iconos, el banner y las paletas son arte original de este proyecto.

<p align="center"><sub>Hecho con 💗 y muchos nya~ · ฅ^•ﻌ•^ฅ</sub></p>
