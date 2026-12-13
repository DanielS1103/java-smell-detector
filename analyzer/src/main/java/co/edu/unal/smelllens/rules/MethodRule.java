package co.edu.unal.smelllens.rules;

import co.edu.unal.smelllens.Config;
import co.edu.unal.smelllens.parser.JavaParser;
import org.antlr.v4.runtime.ParserRuleContext;

/**
 * Base para reglas que trabajan por método: recibe en {@link #enterMethod} y {@link #exitMethod}
 * todos los métodos y constructores con cuerpo, sin importar en qué tipo de declaración aparecen.
 */
public abstract class MethodRule extends Rule {

    protected MethodRule(Config config, String file) {
        super(config, file);
    }

    protected void enterMethod(ParserRuleContext method) {
    }

    protected void exitMethod(ParserRuleContext method) {
    }

    private void enter(ParserRuleContext ctx) {
        if (Methods.hasBody(ctx)) {
            enterMethod(ctx);
        }
    }

    private void exit(ParserRuleContext ctx) {
        if (Methods.hasBody(ctx)) {
            exitMethod(ctx);
        }
    }

    @Override
    public final void enterMethodDeclaration(JavaParser.MethodDeclarationContext ctx) {
        enter(ctx);
    }

    @Override
    public final void exitMethodDeclaration(JavaParser.MethodDeclarationContext ctx) {
        exit(ctx);
    }

    @Override
    public final void enterConstructorDeclaration(JavaParser.ConstructorDeclarationContext ctx) {
        enter(ctx);
    }

    @Override
    public final void exitConstructorDeclaration(JavaParser.ConstructorDeclarationContext ctx) {
        exit(ctx);
    }

    @Override
    public final void enterInterfaceCommonBodyDeclaration(JavaParser.InterfaceCommonBodyDeclarationContext ctx) {
        enter(ctx);
    }

    @Override
    public final void exitInterfaceCommonBodyDeclaration(JavaParser.InterfaceCommonBodyDeclarationContext ctx) {
        exit(ctx);
    }

    @Override
    public final void enterCompactConstructorDeclaration(JavaParser.CompactConstructorDeclarationContext ctx) {
        enter(ctx);
    }

    @Override
    public final void exitCompactConstructorDeclaration(JavaParser.CompactConstructorDeclarationContext ctx) {
        exit(ctx);
    }
}
