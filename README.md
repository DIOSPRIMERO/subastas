# Subastas

[![CI](../../actions/workflows/ci.yml/badge.svg)](../../actions/workflows/ci.yml)

Aplicación de escritorio en Java para subastar objetos de colección: ofertas, cierre, adjudicación, entrega y calificaciones entre las dos partes.

![Detalle de una subasta](docs/subastas.png)

## Qué hace

| Rol | Puede |
|---|---|
| Moderador | Administrar cuentas y categorías, y moderar cualquier subasta. Solo hay uno. |
| Vendedor | Registrar sus objetos y subastarlos. |
| Coleccionista | Lo mismo que el vendedor, y además ofertar. Puede ser elegido para moderar subastas ajenas. |

Una subasta pasa por estas etapas:

1. **Activa.** Recibe ofertas; cada una debe superar a la anterior. Al vencer se cierra sola.
2. **Cerrada**, o **desierta** si nadie ofertó. Quien modera la adjudica a la oferta más alta.
3. **Adjudicada.** El ganador la acepta y queda la orden de compra.
4. **Aceptada.** El ganador confirma que recibió los objetos, que pasan a su colección.
5. **Entregada.** El creador y el ganador se califican, y de ahí sale su puntuación.

## Cómo correrlo

Requisitos: JDK 17 o superior y Maven.

```bash
mvn javafx:run
```

La primera vez crea una base local (H2) en la carpeta `datos`, con datos de demostración. No hay que instalar un servidor.

| Cuenta | Rol |
|---|---|
| `admin` | Moderador |
| `vendedor` | Vendedor |
| `ana`, `diego` | Coleccionistas |
| `sofia` | Coleccionista que modera subastas |

La clave de todas es `Subastas2026!`.

### Con SQL Server

Cree una base vacía, copie `db.properties.example` como `db.properties` y ponga sus datos. Al abrir, la aplicación crea las tablas y pide registrar al moderador.

## Estructura

```
src/main/java/cr/ac/cenfotec/subastas/
  dominio/    clases del problema: usuarios, objetos, subastas y ofertas
  datos/      conexión y consultas (JDBC)
  control/    reglas de la plataforma
  interfaz/   pantallas (JavaFX)
src/main/resources/
  esquema.sql   tablas
  estilos.css   apariencia
```

`Usuario` es abstracta. De ella salen `Moderador` y `Participante`, y de esta, `Vendedor` y `Coleccionista`. La interfaz solo habla con los controladores, y son ellos los que revisan los permisos.

Las claves se guardan con BCrypt y todas las consultas usan parámetros.

## Pruebas

```bash
mvn test
```

Prueban las reglas contra una base en memoria: permisos por rol, ofertas, vencimiento y el recorrido completo hasta la calificación.

## Autor

Steven Méndez Jiménez. Empezó como proyecto final de Programación Orientada a Objetos, Universidad Cenfotec, 2026.
