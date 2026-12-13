package co.edu.unal.smelllens.rules;

import co.edu.unal.smelllens.parser.JavaParser;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;

/**
 * Utilidades para tratar de forma uniforme los nodos "tipo método" de la gramática:
 * métodos, constructores, métodos de interfaz (default/static) y constructores compactos de records.
 */
final class Methods {

    private Methods() {
    }

    /** ¿Es un nodo que declara un método o constructor con cuerpo? */
    static boolean isMethodLike(ParserRuleContext ctx) {
        return ctx instanceof JavaParser.MethodDeclarationContext
                || ctx instanceof JavaParser.ConstructorDeclarationContext
                || ctx instanceof JavaParser.InterfaceCommonBodyDeclarationContext
                || ctx instanceof JavaParser.CompactConstructorDeclarationContext;
    }

    /** ¿Tiene cuerpo (no es abstracto ni nativo)? */
    static boolean hasBody(ParserRuleContext ctx) {
        if (ctx instanceof JavaParser.MethodDeclarationContext m) {
            return m.methodBody().block() != null;
        }
        if (ctx instanceof JavaParser.InterfaceCommonBodyDeclarationContext m) {
            return m.methodBody().block() != null;
        }
        return true;
    }

    /** Token del nombre del método o constructor. */
    static Token nameToken(ParserRuleContext ctx) {
        if (ctx instanceof JavaParser.MethodDeclarationContext m) {
            return m.identifier().getStart();
        }
        if (ctx instanceof JavaParser.ConstructorDeclarationContext m) {
            return m.identifier().getStart();
        }
        if (ctx instanceof JavaParser.InterfaceCommonBodyDeclarationContext m) {
            return m.identifier().getStart();
        }
        if (ctx instanceof JavaParser.CompactConstructorDeclarationContext m) {
            return m.identifier().getStart();
        }
        return ctx.getStart();
    }

    /** "El método" o "El constructor", para los mensajes. */
    static String kind(ParserRuleContext ctx) {
        return ctx instanceof JavaParser.ConstructorDeclarationContext
                || ctx instanceof JavaParser.CompactConstructorDeclarationContext
                ? "El constructor" : "El método";
    }

    /** Parámetros formales (null en constructores compactos). */
    static JavaParser.FormalParametersContext parameters(ParserRuleContext ctx) {
        if (ctx instanceof JavaParser.MethodDeclarationContext m) {
            return m.formalParameters();
        }
        if (ctx instanceof JavaParser.ConstructorDeclarationContext m) {
            return m.formalParameters();
        }
        if (ctx instanceof JavaParser.InterfaceCommonBodyDeclarationContext m) {
            return m.formalParameters();
        }
        return null;
    }

    /** Cuenta los parámetros formales (sin contar el receiver parameter {@code this}). */
    static int countParameters(JavaParser.FormalParametersContext fp) {
        if (fp == null) {
            return 0;
        }
        int n = fp.formalParameter() != null ? 1 : 0;
        for (JavaParser.FormalParameterListContext list : fp.formalParameterList()) {
            n += list.formalParameter().size();
        }
        return n;
    }
}
