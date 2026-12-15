# El Acechador (Fabric 1.20.1)

## Compilar
1. Instala JDK 17.
2. Descarga fabric-example-mod (rama 1.20) y copia a esta carpeta `gradlew`, `gradlew.bat` y `gradle/`.
3. En `gradle/wrapper/gradle-wrapper.properties`, usa Gradle 8.8.
4. Ejecuta `gradlew build` (Windows) o `./gradlew build`.
5. Copia el .jar de `build/libs/` (el que no termina en -sources) a `mods/`, junto con Fabric API y GeckoLib 4.4.x para Fabric 1.20.1. Necesitas Fabric Loader instalado.

## Poner tu modelo
Sustituye estos archivos (mismos nombres):
- assets/acechador/geo/entity/stalker.geo.json
- assets/acechador/textures/entity/stalker.png
- assets/acechador/animations/entity/stalker.animation.json (animaciones: idle, walk, run, attack)

Ajusta el tamaño de la hitbox en AcechadorMod.java (`sized`) y el encuadre del jumpscare en ClientEvents.java.

## Probar
En creativo, el huevo genera una figura quieta. Para probar la IA, usa supervivencia y baja
minCooldown y maxCooldown a 10 en config/acechador.properties (reinicia el juego).

## Sonidos
Usan sonidos de Minecraft. Para usar los tuyos, edita sounds.json y añade archivos .ogg.

## Arma
Funciona como espada: un golpe ahuyenta a la figura.
