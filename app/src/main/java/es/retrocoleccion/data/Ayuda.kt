package es.retrocoleccion.data

/**
 * Textos de la ayuda de la app (pantalla «Ayuda» y guía de la primera vez), resumidos de docs/MANUAL_USUARIO.md.
 * Dependen de si hay fuente automática de precios: [fuente] es su nombre, o null (versión pública: valor de mercado
 * escrito a mano). Los nombres de botones y campos fijos van entre «» y deben coincidir con los textos reales de las
 * pantallas (lo comprueba PruebaAyuda); los que llevan el nombre de la fuente se escriben sin «».
 */
data class SeccionAyuda(val titulo: String, val parrafos: List<String>)

data class PaginaGuia(val titulo: String, val texto: String)

object Ayuda {

    fun guia(fuente: String?): List<PaginaGuia> = listOf(
        PaginaGuia(
            "Bienvenido a RetroColección",
            "Apunta cada copia física de tus juegos (y también consolas y periféricos) con sus fotos, su estado y lo que " +
                "pagaste, y sigue cuánto vale tu colección" +
                (if (fuente != null) " con los precios de segunda mano de $fuente.\n\n" else ".\n\n") +
                "Todo se guarda solo en tu móvil y el reconocimiento por fotos se hace en el propio teléfono.",
        ),
        PaginaGuia(
            "Añade tu primer juego",
            "En la pestaña Colección pulsa «Añadir juego» y después «Foto con recorte automático». Fotografía la " +
                "portada, la contraportada (con el código de barras) y el cartucho.\n\n" +
                if (fuente != null) "La app lee sola el código de barras y carga la ficha de $fuente. Si no la encuentra, " +
                    "escribe el título y pulsa Buscar en $fuente."
                else "La app lee sola el código de barras y, si lo encuentra en la base de datos de códigos, rellena el título.",
        ),
        PaginaGuia(
            "Estado, precios y valor",
            "Elige el «Estado de esta copia» (solo cartucho, completo o precintado) y escribe el «Precio de compra (€)». " +
                (if (fuente != null) "El precio $fuente lo pone la app según el estado.\n\n" +
                    "En Colección, «Calcular valor actual» te dice cuánto vale todo. Cada noche, hacia las 4:00, los " +
                    "precios se actualizan solos y te avisan si salta alguna alerta."
                else "Con «Consultar precio en…» abres la búsqueda del juego en PriceCharting, eBay, Wallapop, Vinted o " +
                    "RetroIndex y escribes lo que vale en «Valor de mercado (€)».\n\n" +
                    "En Colección, «Calcular valor actual» suma el valor de todo."),
        ),
        PaginaGuia(
            "Vender",
            "Abre un juego y pulsa «Preparar anuncio (Wallapop / Vinted)»: la app te da título, descripción y precio " +
                "para copiar, y envía las fotos.\n\n" +
                "Cuando lo vendas, pulsa «Marcar como vendido»: pasará a Vendidos con tu ganancia.",
        ),
        PaginaGuia(
            "Tus datos y la ayuda",
            "Si desinstalas la app se borra todo: haz a menudo una copia en Ajustes con «Hacer copia de seguridad (ZIP)» " +
                "y guárdala fuera del móvil.\n\n" +
                "Puedes volver a ver esta guía y toda la ayuda con el icono de interrogación de Colección o en Ajustes → " +
                "«Ver la ayuda».",
        ),
    )

    fun secciones(fuente: String?): List<SeccionAyuda> = listOfNotNull(
        SeccionAyuda(
            "Primeros pasos",
            listOfNotNull(
                "Abajo tienes cinco pestañas: Colección (tus juegos, consolas y periféricos), Deseos (lo que buscas), " +
                    "Vendidos, Estadísticas y Ajustes.",
                "En Colección eliges «Juegos», «Consolas» o «Periféricos» en el selector de arriba. Los iconos de la barra " +
                    "superior sirven para escanear un código de barras, buscar en tu colección y ver el historial de " +
                    "valoraciones.",
                "Para empezar: «Añadir juego» → fotos → " + (if (fuente != null) "ficha de $fuente" else "título") +
                    " → estado y precio de compra → «Guardar».",
                "Debajo del selector puedes ordenar (nombre, valor, ganancia, rareza, fecha o precio de compra) y filtrar " +
                    "por plataforma, estado, etiqueta o «A la venta»" + (if (fuente != null) " o «Sin ficha»." else "."),
            ),
        ),
        SeccionAyuda(
            "Añadir un juego: escáner y código de barras",
            listOfNotNull(
                "Pulsa «Añadir juego» y elige la plataforma.",
                "Con «Foto con recorte automático» la app recorta y endereza la foto. Después lee sola el código de " +
                    "barras: " + (if (fuente != null) "si ya lo conoce, carga su ficha; si es nuevo, " else "si es nuevo, ") +
                    "lo busca en una base de datos pública de códigos (solo se envía el número, unas 100 consultas " +
                    "gratis al día).",
                "«Reconocer el juego por las fotos» lee el texto de las fotos en el móvil, sin internet, y " +
                    (if (fuente != null) "te propone las fichas más parecidas." else "pone como título lo que parece el nombre.") +
                    " Funciona mejor si alguna foto muestra el título en letra normal.",
                if (fuente != null) "También puedes escribir el título y pulsar Buscar en $fuente, o pegar el enlace de la " +
                    "ficha y pulsar «Usar este enlace». ¿Te has equivocado? Cambiar ficha de $fuente o «Quitar enlace». " +
                    "Sin ficha también se puede guardar: contará por su precio de compra." else null,
                "El icono de código de barras de Colección escanea con la cámara: si ya tienes el juego lo abre; si no, " +
                    "empieza uno nuevo con el código puesto. Para otra copia del mismo juego, ábrelo y pulsa «Añadir otra " +
                    "copia de este juego».",
            ),
        ),
        SeccionAyuda(
            "Fotos",
            listOf(
                "Tienes «Foto con recorte automático», «Foto normal» y «Galería».",
                "Se recomiendan 3 fotos (portada, contraportada y cartucho), pero se puede guardar con menos.",
                "Toca una foto para «Girar o recortar» o «Quitar foto». En la ficha del juego, tócala para verla a pantalla " +
                    "completa y ampliarla.",
                "«Guardar las fotos en el móvil» las copia a la galería (Imágenes/RetroColeccion).",
            ),
        ),
        SeccionAyuda(
            "Estado de la copia y qué incluye",
            listOf(
                "En «Estado de esta copia» eliges Solo cartucho (sin caja), Completo (con caja e instrucciones) o " +
                    "Precintado (sin abrir)." + (if (fuente != null) " El precio $fuente que se usa es el de ese estado." else ""),
                "En «¿Qué incluye?» marcas caja, manual y cartucho. También puedes poner extras, región, edición, " +
                    "etiquetas y notas.",
                "La región es la versión de la caja. En las europeas te la dicen el triángulo de color de abajo del " +
                    "lomo (rosa: España, solo español; amarillo dorado: España y Portugal; granate: Europa " +
                    "multilingüe; azul: Italia; rojo o fucsia: Francia…) y el final del código de la caja (…-ESP, " +
                    "…-EAP, …-ITA). En la lista cada versión lleva su triángulo. Si no sabes cuál es, elige «PAL " +
                    "España» o «PAL Europa», sin versión: el anuncio no dirá ningún código.",
            ),
        ),
        SeccionAyuda(
            "Precios y valor de la colección",
            if (fuente != null) listOf(
                "Cada copia tiene tres precios: «Precio de compra (€)» y «Precio de venta (€)», que pones tú, y el precio " +
                    "$fuente, que pone la app y no se puede editar. Los marcados con ≈ son estimaciones.",
                "«Calcular valor actual» consulta ahora los precios. Cada copia cuenta su precio $fuente; si no tiene " +
                    "(sin ficha, sin precio para su estado, consolas y periféricos), cuenta lo que pagaste. Si una ficha no " +
                    "se puede leer, se usa su último precio guardado.",
                "Con «Actualizar precios cada noche» activado (Ajustes), hacia las 4:00 y con internet se actualizan los " +
                    "precios de la colección y de los deseos y se guarda el historial para las gráficas.",
                "En el campo de aviso pones un precio y te llega un aviso cuando el juego lo alcance. Los avisos necesitan " +
                    "que las notificaciones de la app estén permitidas.",
                "«Consultar precio en…» abre la búsqueda del juego en PriceCharting, eBay, Wallapop, Vinted y $fuente " +
                    "para comparar.",
            ) else listOf(
                "Cada copia tiene «Precio de compra (€)», «Precio de venta (€)» y «Valor de mercado (€)», los tres escritos " +
                    "por ti.",
                "«Consultar precio en…» abre en el navegador la búsqueda del juego (título, plataforma y estado) en " +
                    "PriceCharting, eBay (vendidos), Wallapop, Vinted y RetroIndex. La app no lee esas webs: tú miras el " +
                    "precio y lo escribes al editar el juego.",
                "«Calcular valor actual» suma el valor de mercado de cada copia; si no tiene, cuenta lo que pagaste " +
                    "(también en consolas y periféricos). Cada cálculo se guarda en el historial de valoraciones.",
            ),
        ),
        SeccionAyuda(
            "Consolas y periféricos",
            listOf(
                "Elige «Consolas» o «Periféricos» en Colección y pulsa el botón de añadir. Guarda modelo, color, número de " +
                    "serie y si va «Con su caja».",
                "En el valor de la colección cuentan por lo que pagaste.",
            ),
        ),
        SeccionAyuda(
            "Vender y preparar el anuncio",
            listOf(
                "«Preparar anuncio (Wallapop / Vinted)» genera título, descripción y precio, que puedes cambiar. Usa " +
                    "«Copiar todo el anuncio» y «Enviar fotos»; el botón de abrir Wallapop o Vinted abre su app para que " +
                    "pegues el texto. Ninguna de las dos permite publicar desde otras apps.",
                "«Lo tengo a la venta» y «Precio que pido en el anuncio (€)» marcan lo que tienes anunciado.",
                "Al venderlo, «Marcar como vendido» con el precio, la fecha y los gastos (envío, comisión…). Pasa a Vendidos " +
                    "con su ganancia. Desde un juego vendido puedes «Editar venta (precio y fecha)» o «Deshacer venta " +
                    "(vuelve a la colección)».",
                "«Borrar este juego» lo elimina con sus fotos; justo después puedes pulsar «Deshacer».",
            ),
        ),
        SeccionAyuda(
            "Lista de deseos",
            listOf(
                "En Deseos, «Añadir deseo», elige el estado y pon «Lo máximo que pagarías (€)»." +
                    (if (fuente != null) " Si el precio $fuente baja de ahí, te avisa." else " Con «Consultar precio en…» ves cuánto se pide."),
                "Cuando lo compres: «¡Lo he comprado! Pasarlo a la colección».",
            ),
        ),
        SeccionAyuda(
            "Importar compras",
            listOf(
                "En Ajustes → «Importar compras» → «Elegir el fichero» eliges el fichero compras_retrocoleccion.zip que " +
                    "prepara el ordenador con tus compras de Vinted y Wallapop.",
                "Cada línea es una copia con lo que pagaste. Tócala para revisarla" +
                    (if (fuente != null) " («Buscar ficha», «Cambiar ficha», «Quitar ficha»)" else "") +
                    ". Los posibles duplicados salen sin marcar y lo ya importado no vuelve a salir. Usa «Marcar todas» o " +
                    "«Ninguna» y pulsa importar.",
            ),
        ),
        SeccionAyuda(
            "Copias de seguridad y Excel",
            listOf(
                "«Hacer copia de seguridad (ZIP)» guarda juegos, fotos, carátulas, deseos e historial donde elijas. " +
                    "Guárdala fuera del móvil: si desinstalas la app se borra todo.",
                "«Restaurar una copia» sustituye TODOS los datos actuales por los de la copia (también sirve para cambiar " +
                    "de móvil).",
                "«Exportar a Excel (CSV)» crea un fichero que se abre en Excel en español.",
            ),
        ),
        SeccionAyuda(
            "Ajustes",
            listOfNotNull(
                if (fuente != null) "«Actualizar precios cada noche»: activa o desactiva la consulta nocturna; debajo ves " +
                    "la última y su resultado." else null,
                if (fuente != null) "«Borrar listas (se descargan de nuevo al buscar)»: úsalo si no encuentras un juego " +
                    "que $fuente ha añadido hace poco." else null,
                "Icono de la app: elige entre cuatro iconos.",
                "«Ver la ayuda» abre esta pantalla y «Ver la guía de inicio» repite la guía de la primera vez.",
            ),
        ),
        SeccionAyuda(
            "Preguntas frecuentes",
            listOfNotNull(
                "¿Mis fotos se envían a internet? No. " +
                    (if (fuente != null) "Solo se consultan las páginas públicas de $fuente y, " else "Solo se consulta, ") +
                    "con códigos de barras nuevos, el número del código.",
                if (fuente != null) "¿Por qué un juego no tiene precio $fuente? No tiene ficha enlazada o $fuente no tiene " +
                    "precio para su estado. Cuenta por su precio de compra." else null,
                "El escáner no se abre: el recorte automático y el lector de códigos necesitan los servicios de Google " +
                    "Play. Usa «Foto normal» o «Galería» y escribe el título a mano.",
                "¿Cómo actualizo la app? Instala la APK nueva encima de la que tienes, sin desinstalar, y haz antes una " +
                    "copia de seguridad.",
            ),
        ),
    )
}
