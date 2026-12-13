package co.edu.unal.smelllens.rules;

import co.edu.unal.smelllens.Config;
import co.edu.unal.smelllens.parser.JavaParser;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.antlr.v4.runtime.ParserRuleContext;

/**
 * R8 · Convenciones de nombres de Java:
 * <ul>
 *   <li>clases, interfaces, enums, records y anotaciones en PascalCase;</li>
 *   <li>métodos, parámetros, variables locales y atributos en camelCase;</li>
 *   <li>constantes ({@code static final} de tipo primitivo o String) en UPPER_SNAKE_CASE.</li>
 * </ul>
 * Los métodos con {@code @Override} no se revisan (su nombre lo impone el supertipo).
 */
public final class NamingConventionRule extends Rule {

    static final Pattern PASCAL = Pattern.compile("[A-Z][A-Za-z0-9]*");
    static final Pattern CAMEL = Pattern.compile("[a-z][A-Za-z0-9]*");
    static final Pattern UPPER_SNAKE = Pattern.compile("[A-Z][A-Z0-9]*(_[A-Z0-9]+)*");

    private static final Set<String> SIMPLE_TYPES =
            Set.of("boolean", "char", "byte", "short", "int", "long", "float", "double", "String");

    public NamingConventionRule(Config config, String file) {
        super(config, file);
    }

    @Override
    public String id() {
        return "R8";
    }

    @Override
    public String name() {
        return "NamingConvention";
    }

    @Override
    public String severity() {
        return "info";
    }

    // ---- Tipos: PascalCase ----

    @Override
    public void enterClassDeclaration(JavaParser.ClassDeclarationContext ctx) {
        pascal(ctx.identifier(), "La clase");
    }

    @Override
    public void enterInterfaceDeclaration(JavaParser.InterfaceDeclarationContext ctx) {
        pascal(ctx.identifier(), "La interfaz");
    }

    @Override
    public void enterEnumDeclaration(JavaParser.EnumDeclarationContext ctx) {
        pascal(ctx.identifier(), "El enum");
    }

    @Override
    public void enterRecordDeclaration(JavaParser.RecordDeclarationContext ctx) {
        pascal(ctx.identifier(), "El record");
    }

    @Override
    public void enterAnnotationTypeDeclaration(JavaParser.AnnotationTypeDeclarationContext ctx) {
        pascal(ctx.identifier(), "La anotación");
    }

    // ---- Métodos y variables: camelCase ----

    @Override
    public void enterMethodDeclaration(JavaParser.MethodDeclarationContext ctx) {
        if (!isOverride(ctx)) {
            camel(ctx.identifier(), "El método");
        }
    }

    @Override
    public void enterInterfaceCommonBodyDeclaration(JavaParser.InterfaceCommonBodyDeclarationContext ctx) {
        camel(ctx.identifier(), "El método");
    }

    @Override
    public void enterFormalParameter(JavaParser.FormalParameterContext ctx) {
        camel(ctx.variableDeclaratorId().identifier(), "El parámetro");
    }

    @Override
    public void enterRecordComponent(JavaParser.RecordComponentContext ctx) {
        camel(ctx.identifier(), "El componente");
    }

    @Override
    public void enterCatchClause(JavaParser.CatchClauseContext ctx) {
        camel(ctx.identifier(), "La variable");
    }

    @Override
    public void enterEnhancedForControl(JavaParser.EnhancedForControlContext ctx) {
        camel(ctx.variableDeclaratorId().identifier(), "La variable");
    }

    @Override
    public void enterLocalVariableDeclaration(JavaParser.LocalVariableDeclarationContext ctx) {
        boolean isFinal = ctx.variableModifier().stream().anyMatch(m -> m.FINAL() != null);
        if (ctx.identifier() != null) { // var x = ...
            camel(ctx.identifier(), "La variable");
            return;
        }
        for (JavaParser.VariableDeclaratorContext d : ctx.variableDeclarators().variableDeclarator()) {
            JavaParser.IdentifierContext id = d.variableDeclaratorId().identifier();
            // Una variable local final puede escribirse como constante.
            if (isFinal && UPPER_SNAKE.matcher(id.getText()).matches()) {
                continue;
            }
            camel(id, "La variable");
        }
    }

    // ---- Atributos y constantes ----

    @Override
    public void enterFieldDeclaration(JavaParser.FieldDeclarationContext ctx) {
        boolean constant = MagicNumberRule.isStaticFinal(ctx);
        boolean simple = isSimpleType(ctx.typeType());
        for (JavaParser.VariableDeclaratorContext d : ctx.variableDeclarators().variableDeclarator()) {
            JavaParser.IdentifierContext id = d.variableDeclaratorId().identifier();
            if (constant) {
                constant(id, simple);
            } else {
                camel(id, "El atributo");
            }
        }
    }

    @Override
    public void enterConstDeclaration(JavaParser.ConstDeclarationContext ctx) {
        boolean simple = isSimpleType(ctx.typeType());
        for (JavaParser.ConstantDeclaratorContext d : ctx.constantDeclarator()) {
            constant(d.identifier(), simple);
        }
    }

    private void constant(JavaParser.IdentifierContext id, boolean simpleType) {
        String name = id.getText();
        if (name.equals("serialVersionUID") || UPPER_SNAKE.matcher(name).matches()) {
            return;
        }
        if (!simpleType && CAMEL.matcher(name).matches()) {
            return; // p. ej. private static final Logger logger
        }
        report(id.getStart(), String.format("La constante '%s' debería escribirse en UPPER_SNAKE_CASE (p. ej. %s)",
                name, toUpperSnake(name)));
    }

    // ---- Utilidades ----

    private void pascal(JavaParser.IdentifierContext id, String kind) {
        if (id != null && !PASCAL.matcher(id.getText()).matches()) {
            report(id.getStart(), String.format("%s '%s' debería escribirse en PascalCase", kind, id.getText()));
        }
    }

    private void camel(JavaParser.IdentifierContext id, String kind) {
        if (id != null && !CAMEL.matcher(id.getText()).matches()) {
            report(id.getStart(), String.format("%s '%s' debería escribirse en camelCase", kind, id.getText()));
        }
    }

    private static boolean isSimpleType(JavaParser.TypeTypeContext type) {
        return type != null && SIMPLE_TYPES.contains(type.getText());
    }

    private static boolean isOverride(JavaParser.MethodDeclarationContext ctx) {
        ParserRuleContext p = ctx.getParent();
        if (p instanceof JavaParser.GenericMethodDeclarationContext) {
            p = p.getParent();
        }
        if (p instanceof JavaParser.MemberDeclarationContext m
                && m.getParent() instanceof JavaParser.ClassBodyDeclarationContext decl) {
            List<JavaParser.ModifierContext> mods = decl.modifier();
            return mods.stream().anyMatch(mod -> mod.getText().equals("@Override"));
        }
        return false;
    }

    static String toUpperSnake(String name) {
        return name.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toUpperCase(java.util.Locale.ROOT);
    }
}
