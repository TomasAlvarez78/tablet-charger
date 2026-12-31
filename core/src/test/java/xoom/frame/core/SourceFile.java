package xoom.frame.core;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What the architecture rules need to know about a Java file, read from its text. */
class SourceFile {
    // Literals are matched too, so that a "//" inside a text doesn't start a comment.
    private static final Pattern COMMENT_OR_LITERAL = Pattern.compile(
            "(//[^\r\n]*|/\\*.*?\\*/)"
                    + "|\"[^\"\\\\\r\n]*+(?:\\\\.[^\"\\\\\r\n]*+)*+\""
                    + "|'[^'\\\\\r\n]*+(?:\\\\.[^'\\\\\r\n]*+)*+'",
            Pattern.DOTALL);
    private static final Pattern PACKAGE = Pattern.compile("\\bpackage\\s+([\\w$.]+)\\s*;");
    private static final Pattern IMPORT = Pattern.compile("\\bimport\\s+(?:static\\s+)?([\\w$.]+(?:\\.\\*)?)\\s*;");
    private static final Pattern FULL_NAME =
            Pattern.compile("(?<![\\w$.])([a-z_][a-z0-9_]*)(?:\\.[a-z_][a-z0-9_]*)*\\.([A-Z][\\w$]*)");
    // After any other word, a name all in capitals is a constant read through a variable: params.WRAP_CONTENT.
    private static final Pattern PACKAGE_ROOT = Pattern.compile("android|com|java|javax|net|org|xoom");

    /** The path that the messages show. */
    final String name;
    /** The package that its folder stands for. */
    final String folderPackage;
    final String declaredPackage;
    final String className;
    /** Imported and full names, as written: "java.util.List", "android.view.*". */
    final Set<String> uses = new LinkedHashSet<>();
    final int lines;
    /** The code without package, imports, comments or literals. */
    private final String body;

    /** @param path from the folder that holds the packages, with "/" */
    SourceFile(File file, String prefix, String path) throws IOException {
        name = prefix + path;
        int slash = path.lastIndexOf('/');
        folderPackage = slash < 0 ? "" : path.substring(0, slash).replace('/', '.');
        className = path.substring(slash + 1, path.length() - ".java".length());
        lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8).size();

        String code = codeOnly(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
        Matcher declared = PACKAGE.matcher(code);
        declaredPackage = declared.find() ? declared.group(1) : "";
        Matcher imports = IMPORT.matcher(code);
        while (imports.find()) {
            uses.add(imports.group(1));
        }
        body = IMPORT.matcher(PACKAGE.matcher(code).replaceAll(" ")).replaceAll(" ");
        Matcher names = FULL_NAME.matcher(body);
        while (names.find()) {
            boolean looksLikeAType = !names.group(2).equals(names.group(2).toUpperCase());
            if (looksLikeAType || PACKAGE_ROOT.matcher(names.group(1)).matches()) {
                uses.add(names.group());
            }
        }
    }

    boolean mentions(String word) {
        return Pattern.compile("(?<![\\w$])" + Pattern.quote(word) + "(?![\\w$])").matcher(body).find();
    }

    private static String codeOnly(String text) {
        Matcher matcher = COMMENT_OR_LITERAL.matcher(text);
        StringBuffer code = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(code, matcher.group(1) != null ? " " : "\"\"");
        }
        matcher.appendTail(code);
        // Java allows spaces and line breaks around the dots of a name.
        return code.toString().replaceAll("\\s*\\.\\s*", ".");
    }
}
