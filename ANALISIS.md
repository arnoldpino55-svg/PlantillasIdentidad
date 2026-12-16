# Análisis de los documentos — Plantillas de Identidad

## Fuentes revisadas (sin duplicados)
Se recibieron 4 archivos .md y 13 PDF; al comparar sus huellas (md5) quedan **8 documentos únicos**:

| Documento | Copias recibidas | Contenido |
|---|---|---|
| Recopilación OI-2 de prompts de plantillas con videos (secciones A–G) | 1 .md (= /workspace/oi2-prompts/Prompts_plantillas_videos_recopilacion.md) | Prompts de video para Grok Imagine, prompt maestro V1–V5, B01–B05, V01–V03 y negativo, historiales de las IAs |
| Recopilación OI-2 sin la sección G | 2 .md idénticos | Igual que la anterior hasta la sección F |
| Resultado final OI-3: prompts desde video + votación de 6 IAs | 1 .md (= /workspace/oi3-prompts/Prompts_plantillas_desde_video_final.md) | Top 3, los 5 prompts, prompt negativo, respuesta completa de cada IA y herramientas |
| PDF «Prompts Básicos de Plantillas» (8 p.) | 2 | B01–B05 |
| PDF «Prompts básicos para generar plantillas de personaje» (13 p.) | 2 | Guía y prompts básicos |
| PDF «Prompts de Hojas de Referencia» (5 p.) | 4 | 4 hojas de referencia |
| PDF «Prompts V01–V03 · Identidad Exacta» (5 p.) | 2 | V01 rostro, V02 cuerpo, V03 combinada y negativo |
| PDF sin título (3 p.) | 3 | Resumen corto |
| Además en el box: /workspace/pdf-plantillas/Mejores_prompts_plantillas_identidad.pdf (11 p.) y sus .txt | — | Versión final curada: guía, ranking por votos, 5 prompts mezclados, 3 de nitidez, negativo |

## Tipos de plantilla y diseños
- **V1 Hoja de rostro**: 4:3 (2304×1728), grilla 4×3 de 12 paneles, cabeza y hombros (la cabeza llena 80–85 %), lente 85 mm. Paneles: frente neutral, frente sonrisa suave, ¾ izq., ¾ der., perfil izq., perfil der., mentón arriba, mentón abajo, cabeza inclinada, ¾ izq. sonriendo, ¾ der. sonriendo, sonrisa abierta.
- **Giro de cuerpo completo 9:16** (1080×1920): 2 columnas × 3 filas, 6 paneles: frente, ¾ izq., perfil izq., espalda, ¾ der., perfil der. Cabeza a pies, misma línea de suelo, 50 mm.
- **V2 Hoja de cuerpo 4×3** (12): 8 ángulos de giro + postura relajada, brazos cruzados, caminando, mirando atrás.
- **V3 Combinada 4×3** (12): 8 de cuerpo completo + 4 primeros planos.
- **V4 Giro 360°**: 4×2, 8 paneles cada 45°.
- **V5 / Hoja de expresiones 4×3** (12): neutral, sonrisa suave, sonrisa con dientes, riendo, sorpresa, pensativo, serio, triste, curioso, seguro, relajado con ojos cerrados, hablando.
- **Editorial 16:9** (3840×2160): 3 bandas de 4 paneles: cuerpo completo, medio cuerpo, primeros planos + detalle de ropa.
- **Giro de cabeza 9:16**: 6 paneles con separadores gris claro.
- Siempre: fondo blanco puro #FFFFFF, separadores blancos finos, luz suave pareja, **sin texto, etiquetas, números ni marcas de agua**.

## Selección de referencias
- 4–6 fotos o fotogramas nítidos: 2 de cara, 2 de cuerpo completo y, si hay, 1 de perfil y 1 de espalda; sin desenfoque, sin texto encima, ojos abiertos.
- No subir el video entero al generador; sacar fotogramas (ChatGPT sugiere 8–15 capturas y separar rostro de cuerpo/ropa).
- Adjuntarlas como imágenes separadas, no como una grilla ya armada (DeepSeek: una grilla como referencia baja la fidelidad).

## Orden de trabajo
1. Hoja de rostro → aprobarla. 2. Cuerpo / giro 9:16 y 360°. 3. Combinada y expresiones. 4. Editorial 16:9 al final (es donde más se pierde la identidad). Una hoja por vez; si sale otra cara, regenerar antes de seguir y adjuntar la hoja aprobada en las siguientes.

## Herramientas
Gemini (Nano Banana Pro / Nano Banana 2) y ChatGPT Images para crear las hojas; Runway Gen-4 References y Adobe Firefly como alternativas; Topaz Photo AI o Gigapixel para ampliar. Gemini y ChatGPT no tienen campo negativo: los prompts traen una línea «AVOID: …».

## Ajustes
Denoise / strength / creatividad bajo (0,15–0,35); ampliar en pasos de 2x; no pedir «16K», usar la resolución del prompt; revisar los ángulos reconstruidos (espalda). Ninguna herramienta garantiza identidad 100 %.

## Prompts (texto literal, en inglés)
- Ranking por votos (5 IAs, 5→1 punto): #1 Hoja de rostro (22), #2 Giro de cuerpo 9:16 (16), #3 Prompt maestro V1–V5 (15), #4 Expresiones (14), #5 Editorial 16:9 (8). Complementos: V02, V03, giro de cabeza 9:16.
- 5 prompts mezclados para afinar rostro / físico / ropa; 3 mejores de nitidez sin cambiar la cara (ChatGPT, Claude con negativo, el del historial de Arnold); prompt negativo compartido y negativo V01–V03; recopilación B01–B05 y V01.

## Lo que se dejó fuera
- Prompts de la recopilación con contenido sugerente o sin ropa (por ejemplo «sin polera» y algunos de la sección C/G): no se incluyen.
- Prompts para generar videos (sección A) y las respuestas completas de cada IA: no son plantillas; se resumieron en la guía.

## Cómo lo aplica la app
- Personas y fuentes con lista de ángulos sugeridos y puntaje de nitidez (varianza del Laplaciano), extracción de fotogramas automática o manual.
- 8 formatos de plantilla con los paneles de los documentos, fondo blanco, separadores finos, etiquetas apagadas por defecto y exportación PNG en alta resolución.
- Biblioteca con los 24 prompts en el orden de los documentos, copiar / compartir con imagen, y abrir Gemini, ChatGPT o Grok de forma opcional.
- Guía con el flujo, herramientas, ajustes y qué hacer si se desvía la identidad.
- Sin internet: sin permiso INTERNET, sin claves y sin servicios pagados.
