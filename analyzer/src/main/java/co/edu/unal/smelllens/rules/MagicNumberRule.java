package co.edu.unal.smelllens.rules;

import co.edu.unal.smelllens.Config;
import co.edu.unal.smelllens.parser.JavaParser;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Locale;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.ParseTree;

/**
 * R6 · Números mágicos: literales numéricos que no son 0, 1 ni -1 y que no están en la
 * definición de una constante ({@code static final}, constantes de interfaz, argumentos de
 * constantes de enum) ni dentro de anotaciones.
 */
public final class MagicNumberRule extends Rule {

    public MagicNumberRule(Config config, String file) {
        super(config, file);
    }

    @Override
    public String id() {
        return "R6";
    }

    @Override
    public String name() {
        return "MagicNumber";
    }

    @Override
    public String severity() {
        return "info";
    }

    @Override
    public void enterIntegerLiteral(JavaParser.IntegerLiteralContext ctx) {
        check(ctx, isZeroOrOneInteger(ctx.getText()));
    }

    @Override
    public void enterFloatLiteral(JavaParser.FloatLiteralContext ctx) {
        check(ctx, isZeroOrOneFloat(ctx.getText()));
    }

    private void check(ParserRuleContext literal, boolean trivial) {
        if (trivial || isInConstantDefinition(literal)) {
            return;
        }
        Token anchor = literal.getStart();
        String text = literal.getText();
        Token minus = negationOf(literal);
        if (minus != null) {
            anchor = minus;
            text = "-" + text;
        }
        int length = literal.getStop().getStopIndex() - anchor.getStartIndex() + 1;
        report(anchor, anchor.getLine(), length,
                String.format("Número mágico %s: reemplázalo por una constante con nombre (static final)", text));
    }

    /** Si el literal va precedido de un '-' unario, devuelve ese token. */
    private static Token negationOf(ParserRuleContext literal) {
        ParseTree p = literal.getParent(); // literal
        if (p != null) {
            p = p.getParent(); // primary
        }
        if (p != null) {
            p = p.getParent(); // PrimaryExpression
        }
        if (p != null && p.getParent() instanceof JavaParser.UnaryOperatorExpressionContext u
                && u.prefix != null && u.prefix.getType() == JavaParser.SUB) {
            return u.prefix;
        }
        return null;
    }

    static boolean isInConstantDefinition(ParserRuleContext ctx) {
        for (ParserRuleContext p = ctx.getParent(); p != null; p = p.getParent()) {
            if (p instanceof JavaParser.BlockContext || p instanceof JavaParser.LambdaBodyContext) {
                return false; // código ejecutable: sí cuenta
            }
            if (p instanceof JavaParser.AnnotationContext
                    || p instanceof JavaParser.ConstDeclarationContext
                    || p instanceof JavaParser.EnumConstantContext
                    || p instanceof JavaParser.AnnotationConstantRestContext) {
                return true;
            }
            if (p instanceof JavaParser.FieldDeclarationContext field) {
                return isStaticFinal(field);
            }
        }
        return false;
    }

    static boolean isStaticFinal(JavaParser.FieldDeclarationContext field) {
        if (!(field.getParent() instanceof JavaParser.MemberDeclarationContext member)
                || !(member.getParent() instanceof JavaParser.ClassBodyDeclarationContext decl)) {
            return false;
        }
        boolean isStatic = false;
        boolean isFinal = false;
        for (JavaParser.ModifierContext m : decl.modifier()) {
            JavaParser.ClassOrInterfaceModifierContext c = m.classOrInterfaceModifier();
            if (c != null) {
                isStatic |= c.STATIC() != null;
                isFinal |= c.FINAL() != null;
            }
        }
        return isStatic && isFinal;
    }

    static boolean isZeroOrOneInteger(String raw) {
        String t = raw.replace("_", "").toLowerCase(Locale.ROOT);
        if (t.endsWith("l")) {
            t = t.substring(0, t.length() - 1);
        }
        try {
            BigInteger v;
            if (t.startsWith("0x")) {
                v = new BigInteger(t.substring(2), 16);
            } else if (t.startsWith("0b")) {
                v = new BigInteger(t.substring(2), 2);
            } else if (t.length() > 1 && t.startsWith("0")) {
                v = new BigInteger(t.substring(1), 8);
            } else {
                v = new BigInteger(t);
            }
            return v.equals(BigInteger.ZERO) || v.equals(BigInteger.ONE);
        } catch (NumberFormatException e) {
            return false;
        }
    }

    static boolean isZeroOrOneFloat(String raw) {
        String t = raw.replace("_", "").toLowerCase(Locale.ROOT);
        try {
            if (t.startsWith("0x")) {
                double d = Double.parseDouble(t);
                return d == 0.0 || d == 1.0;
            }
            if (t.endsWith("f") || t.endsWith("d")) {
                t = t.substring(0, t.length() - 1);
            }
            BigDecimal v = new BigDecimal(t);
            return v.compareTo(BigDecimal.ZERO) == 0 || v.compareTo(BigDecimal.ONE) == 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
