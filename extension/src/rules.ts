/** Explicación de cada regla, para el tooltip (hover) del editor. */
export interface RuleInfo {
    id: string;
    title: string;
    why: string;
    fix: string;
    example?: string;
}

export const RULE_INFO: Record<string, RuleInfo> = {
    LongMethod: {
        id: 'R1',
        title: 'Método largo',
        why: 'Un método largo hace muchas cosas a la vez: cuesta entenderlo, probarlo y reutilizarlo.',
        fix: 'Extrae los bloques que tienen un propósito claro a métodos privados con nombres descriptivos (refactorización *Extract Method*).',
    },
    TooManyParameters: {
        id: 'R2',
        title: 'Demasiados parámetros',
        why: 'Con muchos parámetros es fácil pasarlos en el orden equivocado, y cada llamada se vuelve difícil de leer.',
        fix: 'Agrupa los parámetros relacionados en un objeto (*Introduce Parameter Object*) o usa un builder.',
        example: 'crear(Cliente cliente, List<Item> items)',
    },
    DeepNesting: {
        id: 'R3',
        title: 'Anidamiento profundo',
        why: 'Cada nivel de anidamiento obliga a tener en mente una condición más para entender el código.',
        fix: 'Usa cláusulas de guarda con retornos tempranos (`if (x == null) return;`) o extrae el bloque interno a un método.',
    },
    CyclomaticComplexity: {
        id: 'R4',
        title: 'Complejidad ciclomática',
        why: 'Cada decisión (if, for, while, case, catch, &&, ||, ?:) abre un camino nuevo; con muchos caminos el método es difícil de probar por completo.',
        fix: 'Divide el método, simplifica las condiciones o reemplaza cadenas de if/switch por polimorfismo o un mapa.',
    },
    EmptyCatch: {
        id: 'R5',
        title: 'catch vacío',
        why: 'Un catch vacío oculta el error: el programa sigue como si nada hubiera pasado y el fallo aparece después, lejos de su causa.',
        fix: 'Registra la excepción, recupérate de forma explícita o vuelve a lanzarla.',
        example: 'catch (IOException e) {\n    logger.warning("No se pudo leer: " + e.getMessage());\n}',
    },
    MagicNumber: {
        id: 'R6',
        title: 'Número mágico',
        why: 'Un número suelto no dice qué significa y, si se repite, hay que cambiarlo en varios lugares.',
        fix: 'Declara una constante con un nombre que explique el valor.',
        example: 'private static final double IVA = 0.19;',
    },
    GodClass: {
        id: 'R7',
        title: 'Clase dios',
        why: 'Una clase con demasiados métodos o atributos concentra muchas responsabilidades y todo el sistema termina dependiendo de ella.',
        fix: 'Separa las responsabilidades en clases más pequeñas y cohesivas (*Extract Class*).',
    },
    NamingConvention: {
        id: 'R8',
        title: 'Convención de nombres',
        why: 'Las convenciones de Java hacen que el código sea predecible para cualquiera que lo lea.',
        fix: 'Clases en `PascalCase`, métodos y variables en `camelCase`, constantes en `UPPER_SNAKE_CASE`.',
    },
    DebugOutput: {
        id: 'R9',
        title: 'Salida de depuración',
        why: '`System.out` y `printStackTrace()` no se pueden configurar ni apagar y ensucian la consola en producción.',
        fix: 'Usa un logger (java.util.logging, SLF4J) o elimina la salida antes de entregar.',
        example: 'private static final Logger LOG = Logger.getLogger(Inventario.class.getName());',
    },
    SwitchWithoutDefault: {
        id: 'R10',
        title: 'switch sin default',
        why: 'Sin rama default, un valor no previsto pasa en silencio.',
        fix: 'Agrega un `default` que maneje o reporte el caso inesperado.',
        example: 'default:\n    throw new IllegalArgumentException("Ciudad desconocida: " + ciudad);',
    },
    ParseError: {
        id: '—',
        title: 'Error de sintaxis',
        why: 'Con errores de sintaxis el árbol queda incompleto y las demás reglas pueden no detectar todo.',
        fix: 'Corrige el error indicado y guarda el archivo.',
    },
};
