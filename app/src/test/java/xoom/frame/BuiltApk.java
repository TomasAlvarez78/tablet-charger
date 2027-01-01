package xoom.frame;

import static org.junit.Assert.assertNotNull;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipFile;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;

/** Reads the built APK for the tests. The build passes its path and that of its merged manifest. */
class BuiltApk {
    static final String ANDROID = "http://schemas.android.com/apk/res/android";
    private static final int DEX_STRINGS_OFFSET = 0x3c;
    private static final int DEX_TYPES_OFFSET = 0x44;
    static final int DEX_CLASS_COUNT_OFFSET = 0x60;
    private static final int DEX_CLASSES_OFFSET = 0x64;
    private static final int DEX_CLASS_SIZE = 32;

    private BuiltApk() {
    }

    /** The full name of a class that the manifest names, maybe without its package. */
    static String className(Document manifest, String name) {
        String appPackage = manifest.getDocumentElement().getAttribute("package");
        if (name.startsWith(".")) {
            return appPackage + name;
        }
        return name.contains(".") ? name : appPackage + "." + name;
    }

    /** The classes whose code is in classes.dex, the only one that Android 4.0.4 loads, without those it only mentions. */
    static Set<String> definedClasses() throws IOException {
        ByteBuffer dex = ByteBuffer.wrap(readCode()).order(ByteOrder.LITTLE_ENDIAN);
        Set<String> names = new HashSet<>();
        for (int i = 0; i < dex.getInt(DEX_CLASS_COUNT_OFFSET); i++) {
            int type = dex.getInt(dex.getInt(DEX_CLASSES_OFFSET) + i * DEX_CLASS_SIZE);
            int string = dex.getInt(dex.getInt(DEX_TYPES_OFFSET) + type * 4);
            int start = dex.getInt(dex.getInt(DEX_STRINGS_OFFSET) + string * 4);
            // The length comes first, in bytes with the high bit set except the last. The text ends in a zero.
            while (dex.get(start++) < 0) { }
            int end = start;
            while (dex.get(end) != 0) {
                end++;
            }
            String descriptor = new String(dex.array(), start, end - start, StandardCharsets.UTF_8);
            names.add(descriptor.substring(1, descriptor.length() - 1).replace('/', '.'));
        }
        return names;
    }

    private static byte[] readCode() throws IOException {
        try (ZipFile apk = open(); InputStream in = apk.getInputStream(apk.getEntry("classes.dex"))) {
            ByteArrayOutputStream code = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int read = in.read(buffer); read >= 0; read = in.read(buffer)) {
                code.write(buffer, 0, read);
            }
            return code.toByteArray();
        }
    }

    static ZipFile open() throws IOException {
        return new ZipFile(fileFrom("xoom.apk"));
    }

    static Document manifest() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        return factory.newDocumentBuilder().parse(fileFrom("xoom.manifest"));
    }

    private static File fileFrom(String property) {
        String path = System.getProperty(property);
        assertNotNull("The build did not pass " + property, path);
        return new File(path);
    }
}
