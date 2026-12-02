# BEN 10 ULTIMATE OMNITRIX — Forge 1.16.5

**Minecraft Java 1.16.5 · Forge 36.2.42 · Java 8**

## Controles
- **X**: siguiente alienígena desbloqueado.
- **B**: volver a la forma humana.
- **G**: habilidad de la forma actual.
- **Clic derecho con el Omnitrix**: transformar.
- **Agachado + clic derecho con el Omnitrix**: volver a humano.

## Colección y progresión

El Omnitrix contiene **78 formas y variantes** organizadas por continuidad:
- **10 iniciales** desde el comienzo.
- **22 clásicas** al nivel 10.
- **36** al nivel 20: se agregan las formas de Alien Force.
- **47** al nivel 30: se agregan las formas base de Ultimate Alien.
- **63** al nivel 40: se agregan las formas principales de Omniverse.
- **78** al nivel 50: se agregan formas Ultimate y las cuatro formas principales del reboot.

Las variantes de Albedo (Ultimate Arctiguana, Ultimate Rath y Ultimate Gravattack) se mantienen separadas como formas especiales. Consultá [docs/MODEL_REFERENCE_GUIDE.md](docs/MODEL_REFERENCE_GUIDE.md) para el catálogo y las referencias visuales.

## Modelos 3D del jugador

El renderer reemplaza el cuerpo humano por una silueta de modelo Minecraft formada por cubos articulables. Las 78 entradas tienen paletas y proporciones adaptadas, con piezas anatómicas según la especie. La primera decena clásica recibió una pasada extra de detalle: placas, visores, crestas, garras, alas, branquias, circuitos y marcas de color para aproximar sus siluetas de la serie en bloques de Minecraft. Las alas, colas y antenas principales tienen movimiento básico y el Omnitrix produce un pulso visual al transformar.

**Estado visual:** son modelos low-poly basados en cubos de Minecraft, con siluetas y detalles de color por alien. No son una copia perfecta ni usan imágenes extraídas de la serie: son adaptaciones voxel para el motor de Minecraft. Aún faltan texturas pixel-art exclusivas por alien, animaciones completas, variantes de continuidad y pruebas visuales dentro del juego.

## Figuras de inventario

El mod conserva además diez figuras OBJ decorativas para el inventario creativo: Heatblast, Four Arms, Diamondhead, XLR8, Wildmutt, Grey Matter, Stinkfly, Ripjaws, Upgrade y Ghostfreak. Son objetos coleccionables distintos del modelo que se muestra al transformarse.

## Compilar

Configuración actual: Java 8, ForgeGradle 5.1.x, Gradle 7.4.2 y mappings oficiales de Minecraft 1.16.5.

Comando: `gradle --no-daemon clean build`

El artefacto de GitHub Actions se publica como `BEN10_ULTIMATE_OMNITRIX-1.0.0.jar` únicamente cuando el build termina correctamente.
