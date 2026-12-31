package xoom.frame.core;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

/** The limits of AGENTS.md on modules, folders, import cycles and file size. */
class ArchitectureRules {
    private static final int MAX_LINES = 300;
    private static final String APP = "xoom.frame";
    private static final String CORE = "xoom.frame.core";
    private static final List<String> APP_FOLDERS = Arrays.asList("photos", "power", "charger", "ui");
    private static final List<String> CORE_MAY_USE = Arrays.asList("java", "javax", CORE);
    private static final List<String> APP_MAY_USE = Arrays.asList("java", "javax", "android", "org.json", APP);
    private static final List<String> MISSING_IN_ANDROID_4 = Arrays.asList("java.time", "java.util.stream");

    private final List<SourceFile> coreMain;
    private final List<SourceFile> appMain;
    private final List<SourceFile> all = new ArrayList<>();
    private final List<String> violations = new ArrayList<>();

    /** Each folder is a src/main or src/test, with its code in java/. One that doesn't exist has no code. */
    ArchitectureRules(File coreMain, File coreTest, File appMain, File appTest) throws IOException {
        this.coreMain = read(coreMain, "core/src/main/java/");
        this.appMain = read(appMain, "app/src/main/java/");
        all.addAll(this.coreMain);
        all.addAll(this.appMain);
        all.addAll(read(coreTest, "core/src/test/java/"));
        all.addAll(read(appTest, "app/src/test/java/"));

        for (SourceFile file : this.coreMain) {
            checkUses(file, "core", CORE_MAY_USE);
            if (!isIn(file.folderPackage, CORE)) {
                violations.add(file.name + " is outside " + CORE);
            }
            checkPackage(file);
        }
        for (SourceFile file : this.appMain) {
            checkUses(file, "app", APP_MAY_USE);
            checkAppFolder(file);
            checkPackage(file);
        }
        checkCycles();
        for (SourceFile file : all) {
            if (file.lines > MAX_LINES) {
                violations.add(file.name + " has " + file.lines + " lines, more than " + MAX_LINES);
            }
        }
    }

    List<String> violations() {
        return violations;
    }

    List<String> filesRead() {
        List<String> names = new ArrayList<>();
        for (SourceFile file : all) {
            names.add(file.name);
        }
        return names;
    }

    private void checkUses(SourceFile file, String module, List<String> allowed) {
        for (String use : file.uses) {
            if (isInAny(use, MISSING_IN_ANDROID_4)) {
                violations.add(file.name + " uses " + use + ", which Android 4.0.4 doesn't have");
            } else if (!isInAny(use, allowed)) {
                violations.add(file.name + " uses " + use + ", which " + module + " may not use");
            }
        }
    }

    private void checkAppFolder(SourceFile file) {
        String folder = appFolder(file.folderPackage);
        if (!file.folderPackage.equals(APP) && !APP_FOLDERS.contains(folder)) {
            violations.add(file.name + " is outside the root of app and its folders " + APP_FOLDERS);
            return;
        }
        for (String use : file.uses) {
            String used = appFolder(use);
            if (!folder.isEmpty() && !used.equals(folder) && APP_FOLDERS.contains(used)) {
                violations.add(file.name + " uses " + use + ", but " + folder + " may not import " + used);
            }
        }
    }

    // javac accepts a file whose package isn't its folder, and it would use that package without imports.
    private void checkPackage(SourceFile file) {
        if (!file.declaredPackage.equals(file.folderPackage)) {
            violations.add(file.name + " declares the package " + file.declaredPackage + ", not that of its folder");
        }
    }

    private void checkCycles() {
        TreeMap<String, SourceFile> classes = new TreeMap<>();
        for (List<SourceFile> files : Arrays.asList(coreMain, appMain)) {
            for (SourceFile file : files) {
                classes.put(file.folderPackage + "." + file.className, file);
            }
        }
        Set<SourceFile> done = new HashSet<>();
        for (SourceFile file : classes.values()) {
            follow(file, new ArrayList<SourceFile>(), done, classes);
        }
    }

    private void follow(SourceFile file, List<SourceFile> path, Set<SourceFile> done,
            TreeMap<String, SourceFile> classes) {
        int start = path.indexOf(file);
        if (start >= 0) {
            StringBuilder cycle = new StringBuilder("Import cycle: ");
            for (SourceFile step : path.subList(start, path.size())) {
                cycle.append(step.name).append(" -> ");
            }
            violations.add(cycle.append(file.name).toString());
            return;
        }
        if (done.contains(file)) {
            return;
        }
        path.add(file);
        for (SourceFile imported : importedBy(file, classes)) {
            follow(imported, path, done, classes);
        }
        path.remove(path.size() - 1);
        done.add(file);
    }

    private static Set<SourceFile> importedBy(SourceFile file, TreeMap<String, SourceFile> classes) {
        Set<SourceFile> imported = new LinkedHashSet<>();
        for (String use : file.uses) {
            String owner = withoutStar(use);
            // A nested class or a static member belongs to the file of its class.
            while (!classes.containsKey(owner) && owner.contains(".")) {
                owner = owner.substring(0, owner.lastIndexOf('.'));
            }
            if (classes.containsKey(owner)) {
                imported.add(classes.get(owner));
            } else if (use.endsWith(".*")) {
                // The star offers the whole package: only the classes that the file names count.
                for (SourceFile other : classes.values()) {
                    if (other.folderPackage.equals(withoutStar(use)) && file.mentions(other.className)) {
                        imported.add(other);
                    }
                }
            }
        }
        // A file that imports its own nested class is not a cycle.
        imported.remove(file);
        return imported;
    }

    /** "ui" for "xoom.frame.ui.Screen" and "xoom.frame.ui"; empty outside app and for its root. */
    private static String appFolder(String use) {
        String name = withoutStar(use);
        if (!isIn(name, APP) || name.equals(APP)) {
            return "";
        }
        String first = name.substring(APP.length() + 1).split("\\.")[0];
        return Character.isUpperCase(first.charAt(0)) ? "" : first;
    }

    private static boolean isInAny(String use, List<String> packages) {
        for (String candidate : packages) {
            if (isIn(withoutStar(use), candidate)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isIn(String name, String parent) {
        return name.equals(parent) || name.startsWith(parent + ".");
    }

    private static String withoutStar(String use) {
        return use.endsWith(".*") ? use.substring(0, use.length() - 2) : use;
    }

    private static List<SourceFile> read(File sourceSet, String prefix) throws IOException {
        List<SourceFile> files = new ArrayList<>();
        File java = new File(sourceSet, "java");
        if (java.exists()) {
            collect(java, "", prefix, files);
        }
        return files;
    }

    private static void collect(File folder, String path, String prefix, List<SourceFile> files) throws IOException {
        File[] children = folder.listFiles();
        if (children == null) {
            throw new IOException("Can't list " + folder);
        }
        Arrays.sort(children);
        for (File child : children) {
            if (child.isDirectory()) {
                collect(child, path + child.getName() + "/", prefix, files);
            } else if (child.getName().endsWith(".java")) {
                files.add(new SourceFile(child, prefix, path + child.getName()));
            }
        }
    }
}
