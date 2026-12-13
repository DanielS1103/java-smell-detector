package co.edu.unal.smelllens.rules;

import co.edu.unal.smelllens.Config;
import co.edu.unal.smelllens.parser.JavaParser;
import java.util.ArrayList;
import java.util.List;
import org.antlr.v4.runtime.ParserRuleContext;

/**
 * R7 · Clase dios: una clase, enum o record con más de {@code maxMethods} métodos o más de
 * {@code maxFields} atributos declarados directamente en su cuerpo.
 */
public final class GodClassRule extends Rule {

    public GodClassRule(Config config, String file) {
        super(config, file);
    }

    @Override
    public String id() {
        return "R7";
    }

    @Override
    public String name() {
        return "GodClass";
    }

    @Override
    public String severity() {
        return "warning";
    }

    @Override
    public void enterClassDeclaration(JavaParser.ClassDeclarationContext ctx) {
        check(ctx, ctx.identifier(), "La clase", ctx.classBody().classBodyDeclaration());
    }

    @Override
    public void enterEnumDeclaration(JavaParser.EnumDeclarationContext ctx) {
        if (ctx.enumBodyDeclarations() != null) {
            check(ctx, ctx.identifier(), "El enum", ctx.enumBodyDeclarations().classBodyDeclaration());
        }
    }

    @Override
    public void enterRecordDeclaration(JavaParser.RecordDeclarationContext ctx) {
        check(ctx, ctx.identifier(), "El record", ctx.recordBody().classBodyDeclaration());
    }

    private void check(ParserRuleContext type, JavaParser.IdentifierContext name, String kind,
                       List<JavaParser.ClassBodyDeclarationContext> body) {
        int methods = 0;
        int fields = 0;
        for (JavaParser.ClassBodyDeclarationContext decl : body) {
            JavaParser.MemberDeclarationContext m = decl.memberDeclaration();
            if (m == null) {
                continue;
            }
            if (m.methodDeclaration() != null || m.genericMethodDeclaration() != null) {
                methods++;
            } else if (m.fieldDeclaration() != null) {
                fields += m.fieldDeclaration().variableDeclarators().variableDeclarator().size();
            }
        }
        int maxMethods = config.threshold("maxMethods");
        int maxFields = config.threshold("maxFields");
        List<String> reasons = new ArrayList<>();
        if (methods > maxMethods) {
            reasons.add(String.format("%d métodos (máx. %d)", methods, maxMethods));
        }
        if (fields > maxFields) {
            reasons.add(String.format("%d atributos (máx. %d)", fields, maxFields));
        }
        if (!reasons.isEmpty()) {
            report(name.getStart(), type.getStop().getLine(), tokenLength(name.getStart()),
                    String.format("%s '%s' tiene %s; divide sus responsabilidades",
                            kind, name.getText(), String.join(" y ", reasons)));
        }
    }
}
