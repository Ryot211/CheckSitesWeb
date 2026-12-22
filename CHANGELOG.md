# Changelog

Todos los cambios relevantes del proyecto se documentan en este archivo. El formato sigue [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y las versiones siguen [Versionado Semántico](https://semver.org/lang/es/).

## [1.1.0] - 2026-12-21

### Agregado

- Protección para 13 marcas, incluidos Banco Pichincha, Banco Guayaquil, Produbanco y Banco del Pacífico, con dominios oficiales verificados.
- Reglas de marca exentas en sufijos de registro restringido, como `.gob.ec` y `.edu.ec`.
- Palabras gancho reconocidas por su raíz: `segur` cubre seguro, segura y seguridad.
- Tests del recolector de la página con un DOM simulado.
- Integración continua en GitHub Actions: auditoría de dependencias, formato, ESLint, tests y build.
- Licencia MIT.

### Cambiado

- La suplantación de marca exige que la marca aparezca como palabra completa del dominio, así "amazonas" ya no se confunde con "amazon".
- El umbral de typosquatting depende del largo de la marca: 1 letra de diferencia hasta 6 letras y 2 para las más largas.

### Corregido

- `accounts.google.com` y otros dominios oficiales ya no se marcan por contener palabras gancho.
- Vulnerabilidades en las dependencias de desarrollo, entre ellas dos críticas en el servidor de Vite.

### Precisión

En una evaluación con 14 URLs reales y falsas, detecta 8 de 8 sitios falsos sin falsos positivos (la v1.0 detectaba 2 de 8).

## [1.0.0] - 2026-10-25

### Agregado

- Popup que analiza la URL y el contenido de la pestaña activa y muestra un puntaje de riesgo de 0 a 100 con el detalle de cada señal.
- 10 señales de la URL: sin HTTPS, hosting gratuito, TLD de riesgo, exceso de guiones, palabras gancho, punycode, dirección IP, destino oculto con `@`, typosquatting y suplantación de marca.
- 3 señales del contenido: campos de contraseña, campos de tarjeta y formularios que envían datos a otro dominio.
- Insignia de riesgo en el ícono, actualizada en segundo plano por un service worker.
- Análisis 100 % local con permisos mínimos (`activeTab`, `scripting` y `tabs`).
- Ícono propio y diseño del popup con paneles de vidrio.

[1.1.0]: https://github.com/Ryot211/CheckSitesWeb/releases/tag/v1.1.0
[1.0.0]: https://github.com/Ryot211/CheckSitesWeb/commits/acc24ec
