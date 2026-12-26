package io.github.vvalotto.softwarelimpio.codeguard.engines;

import static io.github.vvalotto.softwarelimpio.core.Severity.ERROR;
import static io.github.vvalotto.softwarelimpio.core.Severity.WARNING;

import io.github.vvalotto.softwarelimpio.core.Severity;

import java.util.List;

/**
 * Regla de PMD que CodeGuard usa y cómo se informa.
 *
 * @param check verificación a la que pertenece
 * @param category archivo de PMD que la contiene
 * @param name nombre en PMD
 * @param severity gravedad con que se informa
 * @param message texto del hallazgo; {@code %s} es el elemento que señala PMD
 */
record PmdRule(String check, String category, String name, Severity severity, String message) {

    static final String SECURITY = "security";
    static final String IMPORTS = "imports";
    static final String DEAD_CODE = "dead_code";
    static final String GENERAL = "general_rules";

    private static final String BEST_PRACTICES = "bestpractices";
    private static final String DESIGN = "design";
    private static final String ERROR_PRONE = "errorprone";

    /** Reglas que no dependen de la configuración. */
    static final List<PmdRule> FIXED =
            List.of(
                    new PmdRule(
                            SECURITY,
                            "security",
                            "HardCodedCryptoKey",
                            ERROR,
                            "La clave de cifrado está escrita en el código. Conviene leerla de un"
                                    + " almacén de secretos."),
                    new PmdRule(
                            SECURITY,
                            "security",
                            "InsecureCryptoIv",
                            ERROR,
                            "El vector de inicialización es fijo. Debe ser aleatorio en cada"
                                    + " cifrado."),
                    new PmdRule(
                            IMPORTS,
                            "codestyle",
                            "UnnecessaryImport",
                            WARNING,
                            "El import '%s' sobra."),
                    new PmdRule(
                            DEAD_CODE,
                            BEST_PRACTICES,
                            "UnusedPrivateMethod",
                            WARNING,
                            "Nadie llama al método privado '%s'."),
                    new PmdRule(
                            DEAD_CODE,
                            BEST_PRACTICES,
                            "UnusedPrivateField",
                            WARNING,
                            "Nadie usa el atributo privado '%s'."),
                    new PmdRule(
                            DEAD_CODE,
                            BEST_PRACTICES,
                            "UnusedLocalVariable",
                            WARNING,
                            "Nadie usa la variable local '%s'."),
                    new PmdRule(
                            GENERAL,
                            ERROR_PRONE,
                            "EmptyCatchBlock",
                            WARNING,
                            "El bloque catch está vacío y el error se pierde. Conviene tratarlo o"
                                    + " explicar en un comentario por qué se ignora."),
                    new PmdRule(
                            GENERAL,
                            ERROR_PRONE,
                            "UseEqualsToCompareStrings",
                            ERROR,
                            "Los textos se comparan con equals, no con == ni !=."),
                    new PmdRule(
                            GENERAL,
                            ERROR_PRONE,
                            "ComparisonWithNaN",
                            ERROR,
                            "Comparar con NaN siempre da el mismo resultado. Corresponde isNaN."),
                    new PmdRule(
                            GENERAL,
                            ERROR_PRONE,
                            "EqualsNull",
                            ERROR,
                            "equals(null) no sirve para detectar nulos. Corresponde == null."),
                    new PmdRule(
                            GENERAL,
                            ERROR_PRONE,
                            "BrokenNullCheck",
                            ERROR,
                            "La comprobación de nulo está mal armada y puede lanzar"
                                    + " NullPointerException."),
                    new PmdRule(
                            GENERAL,
                            ERROR_PRONE,
                            "OverrideBothEqualsAndHashcode",
                            ERROR,
                            "equals y hashCode se redefinen juntos; falta uno de los dos."),
                    new PmdRule(
                            GENERAL,
                            ERROR_PRONE,
                            "SuspiciousEqualsMethodName",
                            ERROR,
                            "Este equals no redefine el de Object: el parámetro debe ser Object."),
                    new PmdRule(
                            GENERAL,
                            ERROR_PRONE,
                            "ReturnFromFinallyBlock",
                            ERROR,
                            "Un return dentro de finally descarta la excepción en curso."),
                    new PmdRule(
                            GENERAL,
                            ERROR_PRONE,
                            "DoNotThrowExceptionInFinally",
                            WARNING,
                            "Lanzar una excepción en finally tapa la original."),
                    new PmdRule(
                            GENERAL,
                            ERROR_PRONE,
                            "ImplicitSwitchFallThrough",
                            WARNING,
                            "Este case continúa en el siguiente. Falta un break o un comentario que"
                                    + " lo aclare."),
                    new PmdRule(
                            GENERAL,
                            ERROR_PRONE,
                            "IdenticalConditionalBranches",
                            WARNING,
                            "Las dos ramas de la condición hacen lo mismo."),
                    new PmdRule(
                            GENERAL,
                            ERROR_PRONE,
                            "UnconditionalIfStatement",
                            WARNING,
                            "La condición del if es una constante."),
                    new PmdRule(
                            GENERAL,
                            ERROR_PRONE,
                            "JumbledIncrementer",
                            ERROR,
                            "El for interno modifica la variable del externo."),
                    new PmdRule(
                            GENERAL,
                            ERROR_PRONE,
                            "AvoidDecimalLiteralsInBigDecimalConstructor",
                            ERROR,
                            "BigDecimal pierde precisión si se crea desde un número decimal."
                                    + " Conviene pasarlo como texto."),
                    new PmdRule(
                            GENERAL,
                            BEST_PRACTICES,
                            "PreserveStackTrace",
                            WARNING,
                            "La excepción nueva no incluye la original como causa."),
                    new PmdRule(
                            GENERAL,
                            BEST_PRACTICES,
                            "AvoidPrintStackTrace",
                            WARNING,
                            "printStackTrace escribe en la consola y no llega al registro de"
                                    + " eventos."),
                    new PmdRule(
                            GENERAL,
                            BEST_PRACTICES,
                            "MissingOverride",
                            WARNING,
                            "Falta @Override en el método '%s'."),
                    new PmdRule(
                            GENERAL,
                            BEST_PRACTICES,
                            "AvoidReassigningParameters",
                            WARNING,
                            "El parámetro '%s' cambia de valor dentro del método."),
                    new PmdRule(
                            GENERAL,
                            DESIGN,
                            "SimplifyBooleanReturns",
                            WARNING,
                            "El if que devuelve true o false se puede reemplazar por su"
                                    + " condición."));
}
